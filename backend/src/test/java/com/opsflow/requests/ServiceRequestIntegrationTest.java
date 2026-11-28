package com.opsflow.requests;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.opsflow.common.security.JwtService;
import com.opsflow.identity.domain.User;
import com.opsflow.identity.domain.UserRole;
import com.opsflow.identity.infrastructure.UserRepository;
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

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ServiceRequestIntegrationTest extends PostgresIntegrationTestBase {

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
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private Clock clock;

    private UUID deptId;
    private UUID otherDeptId;
    private UUID categoryNoApprovalId;
    private User requester1;
    private User requester2;
    private User agent1;
    private User agentOtherDept;
    private User manager1;

    @BeforeEach
    void setUp() {
        Instant now = clock.instant();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Department dept = departmentRepository.saveAndFlush(new Department(
                UUID.randomUUID(), "DEPT_" + suffix, "IT Support", null, true, now));
        Department otherDept = departmentRepository.saveAndFlush(new Department(
                UUID.randomUUID(), "OTHER_" + suffix, "Facilities", null, true, now));
        deptId = dept.getId();
        otherDeptId = otherDept.getId();

        RequestCategory category = categoryRepository.saveAndFlush(new RequestCategory(
                UUID.randomUUID(), "CAT_" + suffix, "General Support", "General", true, false, now));
        categoryNoApprovalId = category.getId();

        String hash = passwordEncoder.encode("TestPass!2026");
        requester1 = userRepository.saveAndFlush(new User(
                UUID.randomUUID(), "req1-" + suffix + "@opsflow.local", hash, "Req 1", UserRole.REQUESTER, deptId, true, now));
        requester2 = userRepository.saveAndFlush(new User(
                UUID.randomUUID(), "req2-" + suffix + "@opsflow.local", hash, "Req 2", UserRole.REQUESTER, deptId, true, now));
        agent1 = userRepository.saveAndFlush(new User(
                UUID.randomUUID(), "ag1-" + suffix + "@opsflow.local", hash, "Agent 1", UserRole.AGENT, deptId, true, now));
        agentOtherDept = userRepository.saveAndFlush(new User(
                UUID.randomUUID(), "ag2-" + suffix + "@opsflow.local", hash, "Agent 2", UserRole.AGENT, otherDeptId, true, now));
        manager1 = userRepository.saveAndFlush(new User(
                UUID.randomUUID(), "mgr1-" + suffix + "@opsflow.local", hash, "Mgr 1", UserRole.MANAGER, deptId, true, now));
    }

    @Test
    void fullLifecycleWithCommentsAssignmentAndClose() throws Exception {
        String reqToken = "Bearer " + jwtService.issueAccessToken(requester1);
        String mgrToken = "Bearer " + jwtService.issueAccessToken(manager1);
        String agToken = "Bearer " + jwtService.issueAccessToken(agent1);

        // 1. Create draft
        MvcResult createRes = mockMvc.perform(post("/api/v1/requests")
                        .header("Authorization", reqToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Monitor flickering",
                                  "description": "Display flickers intermittently.",
                                  "categoryId": "%s",
                                  "priority": "HIGH",
                                  "submit": false
                                }
                                """.formatted(categoryNoApprovalId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.requestKey").isNotEmpty())
                .andReturn();

        JsonNode created = objectMapper.readTree(createRes.getResponse().getContentAsString());
        String requestId = created.get("id").asText();
        long version = created.get("version").asLong();

        // 2. Edit draft
        MvcResult editRes = mockMvc.perform(patch("/api/v1/requests/" + requestId)
                        .header("Authorization", reqToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Monitor flickering on HDMI",
                                  "description": "Display flickers on HDMI port 1.",
                                  "categoryId": "%s",
                                  "priority": "HIGH",
                                  "expectedVersion": %d
                                }
                                """.formatted(categoryNoApprovalId, version)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Monitor flickering on HDMI"))
                .andReturn();
        version = objectMapper.readTree(editRes.getResponse().getContentAsString()).get("version").asLong();

        // 3. Submit (no approval required -> APPROVED)
        MvcResult submitRes = mockMvc.perform(post("/api/v1/requests/" + requestId + "/submit")
                        .header("Authorization", reqToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"expectedVersion\":" + version + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andReturn();
        version = objectMapper.readTree(submitRes.getResponse().getContentAsString()).get("version").asLong();

        // 4. Manager assigns to agent1
        MvcResult assignRes = mockMvc.perform(post("/api/v1/requests/" + requestId + "/assign")
                        .header("Authorization", mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assigneeId\":\"" + agent1.getId() + "\",\"expectedVersion\":" + version + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assigneeId").value(agent1.getId().toString()))
                .andReturn();
        version = objectMapper.readTree(assignRes.getResponse().getContentAsString()).get("version").asLong();

        // 5. Agent starts progress
        MvcResult startRes = mockMvc.perform(post("/api/v1/requests/" + requestId + "/transition")
                        .header("Authorization", agToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"START_PROGRESS\",\"expectedVersion\":" + version + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andReturn();
        version = objectMapper.readTree(startRes.getResponse().getContentAsString()).get("version").asLong();

        // 6. Agent adds public + internal comments; requester sees only public
        mockMvc.perform(post("/api/v1/requests/" + requestId + "/comments")
                        .header("Authorization", agToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"Checking cable now.\",\"visibility\":\"REQUESTER_VISIBLE\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/requests/" + requestId + "/comments")
                        .header("Authorization", agToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"Internal: dock firmware issue\",\"visibility\":\"INTERNAL\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/requests/" + requestId + "/comments")
                        .header("Authorization", reqToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].visibility").value("REQUESTER_VISIBLE"));

        mockMvc.perform(get("/api/v1/requests/" + requestId + "/comments")
                        .header("Authorization", agToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        // 7. Agent resolves with summary
        MvcResult resolveRes = mockMvc.perform(post("/api/v1/requests/" + requestId + "/transition")
                        .header("Authorization", agToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"RESOLVE\",\"resolutionSummary\":\"Replaced HDMI cable.\",\"expectedVersion\":" + version + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.resolutionSummary").value("Replaced HDMI cable."))
                .andReturn();
        version = objectMapper.readTree(resolveRes.getResponse().getContentAsString()).get("version").asLong();

        // 8. Requester closes
        mockMvc.perform(post("/api/v1/requests/" + requestId + "/transition")
                        .header("Authorization", reqToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"CLOSE\",\"expectedVersion\":" + version + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    void enforcesOptimisticLockingInvalidTransitionsAndAccessControls() throws Exception {
        String req1Token = "Bearer " + jwtService.issueAccessToken(requester1);
        String req2Token = "Bearer " + jwtService.issueAccessToken(requester2);
        String mgrToken = "Bearer " + jwtService.issueAccessToken(manager1);
        String agToken = "Bearer " + jwtService.issueAccessToken(agent1);

        MvcResult createRes = mockMvc.perform(post("/api/v1/requests")
                        .header("Authorization", req1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "VPN access",
                                  "description": "Need VPN access",
                                  "categoryId": "%s",
                                  "priority": "MEDIUM",
                                  "submit": true
                                }
                                """.formatted(categoryNoApprovalId)))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode created = objectMapper.readTree(createRes.getResponse().getContentAsString());
        String requestId = created.get("id").asText();
        long version = created.get("version").asLong();

        // Cross-user access denied
        mockMvc.perform(get("/api/v1/requests/" + requestId)
                        .header("Authorization", req2Token))
                .andExpect(status().isForbidden());

        // Requester cannot post internal comment
        mockMvc.perform(post("/api/v1/requests/" + requestId + "/comments")
                        .header("Authorization", req1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"Sneaky internal\",\"visibility\":\"INTERNAL\"}"))
                .andExpect(status().isForbidden());

        // Requester cannot access work-queue
        mockMvc.perform(get("/api/v1/work-queue/mine")
                        .header("Authorization", req1Token))
                .andExpect(status().isForbidden());

        // Invalid assignee from different department rejected
        mockMvc.perform(post("/api/v1/requests/" + requestId + "/assign")
                        .header("Authorization", mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assigneeId\":\"" + agentOtherDept.getId() + "\",\"expectedVersion\":" + version + "}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_ASSIGNEE"));

        // Assign to valid agent1
        MvcResult assignRes = mockMvc.perform(post("/api/v1/requests/" + requestId + "/assign")
                        .header("Authorization", mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assigneeId\":\"" + agent1.getId() + "\",\"expectedVersion\":" + version + "}"))
                .andExpect(status().isOk())
                .andReturn();
        long newVersion = objectMapper.readTree(assignRes.getResponse().getContentAsString()).get("version").asLong();

        // Stale expectedVersion returns 409 REQUEST_VERSION_CONFLICT
        mockMvc.perform(post("/api/v1/requests/" + requestId + "/transition")
                        .header("Authorization", agToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"START_PROGRESS\",\"expectedVersion\":" + version + "}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REQUEST_VERSION_CONFLICT"));

        // Invalid transition (APPROVED -> RESOLVE without START_PROGRESS) returns 422
        mockMvc.perform(post("/api/v1/requests/" + requestId + "/transition")
                        .header("Authorization", agToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"RESOLVE\",\"resolutionSummary\":\"Done\",\"expectedVersion\":" + newVersion + "}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_STATE_TRANSITION"));
    }
}
