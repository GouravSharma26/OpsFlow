package com.opsflow.security;

import com.opsflow.common.security.JwtService;
import com.opsflow.identity.domain.User;
import com.opsflow.identity.domain.UserRole;
import com.opsflow.identity.infrastructure.UserRepository;
import com.opsflow.organisation.domain.Department;
import com.opsflow.organisation.infrastructure.DepartmentRepository;
import com.opsflow.support.PostgresIntegrationTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class RoleAccessMatrixIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private Clock clock;

    private String reqToken;
    private String agToken;
    private String mgrToken;
    private String admToken;

    @BeforeEach
    void setUp() {
        Instant now = clock.instant();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String hash = passwordEncoder.encode("TestPass!2026");

        Department dept = departmentRepository.saveAndFlush(new Department(
                UUID.randomUUID(), "MX_" + suffix, "Matrix Dept", null, true, now));

        reqToken = "Bearer " + jwtService.issueAccessToken(userRepository.saveAndFlush(new User(
                UUID.randomUUID(), "mx-req-" + suffix + "@opsflow.local", hash, "Req", UserRole.REQUESTER, dept.getId(), true, now)));
        agToken = "Bearer " + jwtService.issueAccessToken(userRepository.saveAndFlush(new User(
                UUID.randomUUID(), "mx-ag-" + suffix + "@opsflow.local", hash, "Ag", UserRole.AGENT, dept.getId(), true, now)));
        mgrToken = "Bearer " + jwtService.issueAccessToken(userRepository.saveAndFlush(new User(
                UUID.randomUUID(), "mx-mgr-" + suffix + "@opsflow.local", hash, "Mgr", UserRole.MANAGER, dept.getId(), true, now)));
        admToken = "Bearer " + jwtService.issueAccessToken(userRepository.saveAndFlush(new User(
                UUID.randomUUID(), "mx-adm-" + suffix + "@opsflow.local", hash, "Adm", UserRole.ADMIN, null, true, now)));
    }

    @Test
    void enforcesRoleMatrixAndSecurityHeaders() throws Exception {
        // Security headers present on API response
        mockMvc.perform(get("/api/v1/categories").header("Authorization", reqToken))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"));

        // Work queue mine: AGENT/MANAGER/ADMIN allowed; REQUESTER denied
        mockMvc.perform(get("/api/v1/work-queue/mine").header("Authorization", reqToken)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/work-queue/mine").header("Authorization", agToken)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/work-queue/mine").header("Authorization", mgrToken)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/work-queue/mine").header("Authorization", admToken)).andExpect(status().isOk());

        // SLA overdue: MANAGER/ADMIN allowed; REQUESTER/AGENT denied
        mockMvc.perform(get("/api/v1/sla/overdue").header("Authorization", reqToken)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sla/overdue").header("Authorization", agToken)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sla/overdue").header("Authorization", mgrToken)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/sla/overdue").header("Authorization", admToken)).andExpect(status().isOk());

        // Audit, workflows, outbox failed: ADMIN only
        for (String path : new String[]{"/api/v1/audit", "/api/v1/workflows", "/api/v1/outbox/failed"}) {
            mockMvc.perform(get(path).header("Authorization", reqToken)).andExpect(status().isForbidden());
            mockMvc.perform(get(path).header("Authorization", agToken)).andExpect(status().isForbidden());
            mockMvc.perform(get(path).header("Authorization", mgrToken)).andExpect(status().isForbidden());
            mockMvc.perform(get(path).header("Authorization", admToken)).andExpect(status().isOk());
        }
    }
}
