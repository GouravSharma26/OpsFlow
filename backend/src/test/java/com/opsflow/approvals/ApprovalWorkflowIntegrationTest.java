package com.opsflow.approvals;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.opsflow.approvals.domain.WorkflowDefinition;
import com.opsflow.approvals.domain.WorkflowStage;
import com.opsflow.approvals.infrastructure.WorkflowDefinitionRepository;
import com.opsflow.approvals.infrastructure.WorkflowStageRepository;
import com.opsflow.common.security.JwtService;
import com.opsflow.identity.domain.User;
import com.opsflow.identity.domain.UserRole;
import com.opsflow.identity.infrastructure.UserRepository;
import com.opsflow.notifications.infrastructure.OutboxEventRepository;
import com.opsflow.organisation.domain.Department;
import com.opsflow.organisation.domain.RequestCategory;
import com.opsflow.organisation.infrastructure.DepartmentRepository;
import com.opsflow.organisation.infrastructure.RequestCategoryRepository;
import com.opsflow.support.PostgresIntegrationTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ApprovalWorkflowIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RequestCategoryRepository categoryRepository;

    @Autowired
    private WorkflowDefinitionRepository workflowDefinitionRepository;

    @Autowired
    private WorkflowStageRepository workflowStageRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private Clock clock;

    private User requester;
    private User manager;
    private User admin;
    private RequestCategory approvalCategory;
    private WorkflowDefinition workflowDef;

    @BeforeEach
    void setUp() {
        Instant now = clock.instant();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String hash = passwordEncoder.encode("TestPass!2026");

        Department dept = departmentRepository.saveAndFlush(new Department(
                UUID.randomUUID(), "DEP_" + suffix, "Engineering", null, true, now));

        requester = userRepository.saveAndFlush(new User(
                UUID.randomUUID(), "req-" + suffix + "@opsflow.local", hash, "Req", UserRole.REQUESTER, dept.getId(), true, now));
        manager = userRepository.saveAndFlush(new User(
                UUID.randomUUID(), "mgr-" + suffix + "@opsflow.local", hash, "Mgr", UserRole.MANAGER, dept.getId(), true, now));
        admin = userRepository.saveAndFlush(new User(
                UUID.randomUUID(), "adm-" + suffix + "@opsflow.local", hash, "Adm", UserRole.ADMIN, null, true, now));

        dept.updateDetails("Engineering", manager.getId(), true, now);
        departmentRepository.saveAndFlush(dept);

        approvalCategory = categoryRepository.saveAndFlush(new RequestCategory(
                UUID.randomUUID(), "EQP_" + suffix, "Equipment", "Hardware", true, true, now));

        workflowDef = workflowDefinitionRepository.saveAndFlush(new WorkflowDefinition(
                UUID.randomUUID(), "Equipment Flow " + suffix, approvalCategory.getId(), 1, true, admin.getId(), now));
        workflowStageRepository.saveAndFlush(new WorkflowStage(
                UUID.randomUUID(), workflowDef.getId(), 1, "MANAGER", null, true));
        workflowStageRepository.saveAndFlush(new WorkflowStage(
                UUID.randomUUID(), workflowDef.getId(), 2, null, admin.getId(), true));
    }

    @Test
    void sequentialTwoStageApprovalWithSnapshotIsolationAndOutbox() throws Exception {
        String reqToken = "Bearer " + jwtService.issueAccessToken(requester);
        String mgrToken = "Bearer " + jwtService.issueAccessToken(manager);
        String admToken = "Bearer " + jwtService.issueAccessToken(admin);

        MvcResult createRes = mockMvc.perform(post("/api/v1/requests")
                        .header("Authorization", reqToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "New MacBook Pro",
                                  "description": "Primary laptop failed diagnostics.",
                                  "categoryId": "%s",
                                  "priority": "HIGH",
                                  "submit": true
                                }
                                """.formatted(approvalCategory.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_APPROVAL"))
                .andReturn();

        String requestId = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("id").asText();

        // Deactivate template after submission: in-flight chain must remain unaffected
        workflowDef.deactivate();
        workflowDefinitionRepository.saveAndFlush(workflowDef);

        MvcResult approvalsRes = mockMvc.perform(get("/api/v1/requests/" + requestId + "/approvals")
                        .header("Authorization", reqToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andReturn();

        JsonNode approvals = objectMapper.readTree(approvalsRes.getResponse().getContentAsString());
        String stage1Id = approvals.get(0).get("id").asText();
        String stage2Id = approvals.get(1).get("id").asText();

        // Stage 2 approver (admin) cannot decide before stage 1
        mockMvc.perform(post("/api/v1/requests/" + requestId + "/approvals/" + stage2Id + "/decision")
                        .header("Authorization", admToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVE\",\"comment\":\"Early\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("APPROVAL_STEP_NOT_ACTIVE"));

        // Wrong user cannot decide stage 1
        mockMvc.perform(post("/api/v1/requests/" + requestId + "/approvals/" + stage1Id + "/decision")
                        .header("Authorization", admToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVE\"}"))
                .andExpect(status().isForbidden());

        // Manager pending queue has stage 1
        mockMvc.perform(get("/api/v1/approvals/pending")
                        .header("Authorization", mgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].approvalId").value(stage1Id));

        // Manager approves stage 1 -> request still PENDING_APPROVAL
        mockMvc.perform(post("/api/v1/requests/" + requestId + "/approvals/" + stage1Id + "/decision")
                        .header("Authorization", mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVE\",\"comment\":\"Approved by manager\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(get("/api/v1/requests/" + requestId)
                        .header("Authorization", reqToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_APPROVAL"));

        // Duplicate decision on stage 1 fails with 409
        mockMvc.perform(post("/api/v1/requests/" + requestId + "/approvals/" + stage1Id + "/decision")
                        .header("Authorization", mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVE\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("APPROVAL_ALREADY_DECIDED"));

        // Admin approves stage 2 -> request becomes APPROVED
        mockMvc.perform(post("/api/v1/requests/" + requestId + "/approvals/" + stage2Id + "/decision")
                        .header("Authorization", admToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVE\",\"comment\":\"Final sign-off\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(get("/api/v1/requests/" + requestId)
                        .header("Authorization", reqToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        assertThat(outboxEventRepository.count()).isGreaterThanOrEqualTo(2);
    }

    @Test
    void rejectionSkipsRemainingStagesAndPreventsSelfApproval() throws Exception {
        String reqToken = "Bearer " + jwtService.issueAccessToken(requester);
        String mgrToken = "Bearer " + jwtService.issueAccessToken(manager);

        MvcResult createRes = mockMvc.perform(post("/api/v1/requests")
                        .header("Authorization", reqToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Extra monitor",
                                  "description": "Second display",
                                  "categoryId": "%s",
                                  "priority": "LOW",
                                  "submit": true
                                }
                                """.formatted(approvalCategory.getId())))
                .andExpect(status().isCreated())
                .andReturn();

        String requestId = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("id").asText();
        JsonNode approvals = objectMapper.readTree(
                mockMvc.perform(get("/api/v1/requests/" + requestId + "/approvals")
                                .header("Authorization", reqToken))
                        .andReturn().getResponse().getContentAsString());

        String stage1Id = approvals.get(0).get("id").asText();

        // Requester cannot self-approve
        mockMvc.perform(post("/api/v1/requests/" + requestId + "/approvals/" + stage1Id + "/decision")
                        .header("Authorization", reqToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVE\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SELF_APPROVAL_FORBIDDEN"));

        // Manager rejects stage 1 -> stage 2 becomes SKIPPED and request becomes REJECTED
        mockMvc.perform(post("/api/v1/requests/" + requestId + "/approvals/" + stage1Id + "/decision")
                        .header("Authorization", mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"REJECT\",\"comment\":\"Budget frozen\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        mockMvc.perform(get("/api/v1/requests/" + requestId)
                        .header("Authorization", reqToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        mockMvc.perform(get("/api/v1/requests/" + requestId + "/approvals")
                        .header("Authorization", reqToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[1].status").value("SKIPPED"));
    }
}
