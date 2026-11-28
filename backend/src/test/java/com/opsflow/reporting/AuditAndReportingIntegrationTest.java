package com.opsflow.reporting;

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

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuditAndReportingIntegrationTest extends PostgresIntegrationTestBase {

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

    private User requester;
    private User agent;
    private User manager;
    private User admin;
    private RequestCategory category;
    private Department otherDept;

    @BeforeEach
    void setUp() {
        Instant now = clock.instant();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String hash = passwordEncoder.encode("TestPass!2026");

        Department dept = departmentRepository.saveAndFlush(new Department(
                UUID.randomUUID(), "REP_" + suffix, "Ops", null, true, now));
        otherDept = departmentRepository.saveAndFlush(new Department(
                UUID.randomUUID(), "OTH_" + suffix, "Other", null, true, now));

        requester = userRepository.saveAndFlush(new User(
                UUID.randomUUID(), "rep-req-" + suffix + "@opsflow.local", hash, "Req", UserRole.REQUESTER, dept.getId(), true, now));
        agent = userRepository.saveAndFlush(new User(
                UUID.randomUUID(), "rep-ag-" + suffix + "@opsflow.local", hash, "Agent", UserRole.AGENT, dept.getId(), true, now));
        manager = userRepository.saveAndFlush(new User(
                UUID.randomUUID(), "rep-mgr-" + suffix + "@opsflow.local", hash, "Mgr", UserRole.MANAGER, dept.getId(), true, now));
        admin = userRepository.saveAndFlush(new User(
                UUID.randomUUID(), "rep-adm-" + suffix + "@opsflow.local", hash, "Admin", UserRole.ADMIN, null, true, now));

        category = categoryRepository.saveAndFlush(new RequestCategory(
                UUID.randomUUID(), "REP_CAT_" + suffix, "General", "No approval", true, false, now));
    }

    @Test
    void auditSearchAndRoleScopedDashboardsReflectPersistedData() throws Exception {
        String reqToken = "Bearer " + jwtService.issueAccessToken(requester);
        String agToken = "Bearer " + jwtService.issueAccessToken(agent);
        String mgrToken = "Bearer " + jwtService.issueAccessToken(manager);
        String admToken = "Bearer " + jwtService.issueAccessToken(admin);

        // Create and resolve a request
        MvcResult createRes = mockMvc.perform(post("/api/v1/requests")
                        .header("Authorization", reqToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Reporting test request",
                                  "description": "Testing dashboards",
                                  "categoryId": "%s",
                                  "priority": "HIGH",
                                  "submit": true
                                }
                                """.formatted(category.getId())))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode created = objectMapper.readTree(createRes.getResponse().getContentAsString());
        String requestId = created.get("id").asText();
        long version = created.get("version").asLong();

        MvcResult assignRes = mockMvc.perform(post("/api/v1/requests/" + requestId + "/assign")
                        .header("Authorization", mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assigneeId\":\"" + agent.getId() + "\",\"expectedVersion\":" + version + "}"))
                .andExpect(status().isOk())
                .andReturn();
        version = objectMapper.readTree(assignRes.getResponse().getContentAsString()).get("version").asLong();

        MvcResult startRes = mockMvc.perform(post("/api/v1/requests/" + requestId + "/transition")
                        .header("Authorization", agToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"START_PROGRESS\",\"expectedVersion\":" + version + "}"))
                .andExpect(status().isOk())
                .andReturn();
        version = objectMapper.readTree(startRes.getResponse().getContentAsString()).get("version").asLong();

        // Requester dashboard shows 1 open request
        mockMvc.perform(get("/api/v1/dashboard/requester").header("Authorization", reqToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openCount").value(1))
                .andExpect(jsonPath("$.windowDays").value(30));

        // Agent dashboard shows 1 assigned open request
        mockMvc.perform(get("/api/v1/dashboard/agent").header("Authorization", agToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignedOpenCount").value(1))
                .andExpect(jsonPath("$.openPriorityBreakdown.HIGH").value(1));

        // Resolve request
        mockMvc.perform(post("/api/v1/requests/" + requestId + "/transition")
                        .header("Authorization", agToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"RESOLVE\",\"resolutionSummary\":\"Done\",\"expectedVersion\":" + version + "}"))
                .andExpect(status().isOk());

        // Manager dashboard reflects 100% SLA compliance on 1 resolved request; cross-dept denied
        mockMvc.perform(get("/api/v1/dashboard/manager").header("Authorization", mgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slaComplianceDenominator").value(1))
                .andExpect(jsonPath("$.slaCompliancePercent").value(100.0));

        mockMvc.perform(get("/api/v1/dashboard/manager?departmentId=" + otherDept.getId())
                        .header("Authorization", mgrToken))
                .andExpect(status().isForbidden());

        // Admin dashboard
        mockMvc.perform(get("/api/v1/dashboard/admin").header("Authorization", admToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRequestsLast30Days").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.slaComplianceDenominator").value(greaterThanOrEqualTo(1)));

        // Non-admin cannot access /audit or /dashboard/admin
        mockMvc.perform(get("/api/v1/audit").header("Authorization", reqToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/dashboard/admin").header("Authorization", mgrToken))
                .andExpect(status().isForbidden());

        // Admin searches audit events and views detail; DELETE is not allowed
        MvcResult auditRes = mockMvc.perform(get("/api/v1/audit?entityId=" + requestId)
                        .header("Authorization", admToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(greaterThanOrEqualTo(4)))
                .andReturn();

        String auditId = objectMapper.readTree(auditRes.getResponse().getContentAsString())
                .get("items").get(0).get("id").asText();

        mockMvc.perform(get("/api/v1/audit/" + auditId).header("Authorization", admToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(auditId));

        mockMvc.perform(delete("/api/v1/audit/" + auditId).header("Authorization", admToken))
                .andExpect(status().is4xxClientError());
    }
}
