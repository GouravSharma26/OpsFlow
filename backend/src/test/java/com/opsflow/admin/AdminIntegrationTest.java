package com.opsflow.admin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.opsflow.common.security.JwtService;
import com.opsflow.identity.domain.User;
import com.opsflow.identity.domain.UserRole;
import com.opsflow.identity.infrastructure.UserRepository;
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
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AdminIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private Clock clock;

    private User admin;
    private User requester;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String hash = passwordEncoder.encode("TestPass!2026");
        admin = userRepository.saveAndFlush(new User(
                UUID.randomUUID(), "adm-" + suffix + "@opsflow.local", hash, "Admin", UserRole.ADMIN, null, true, clock.instant()));
        requester = userRepository.saveAndFlush(new User(
                UUID.randomUUID(), "req-" + suffix + "@opsflow.local", hash, "Req", UserRole.REQUESTER, null, true, clock.instant()));
    }

    @Test
    void adminCanManageDepartmentsCategoriesUsersAndVersionedWorkflows() throws Exception {
        String admToken = "Bearer " + jwtService.issueAccessToken(admin);
        String reqToken = "Bearer " + jwtService.issueAccessToken(requester);
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        // Non-admin blocked from admin writes
        mockMvc.perform(post("/api/v1/departments")
                        .header("Authorization", reqToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"SEC_" + suffix + "\",\"name\":\"Sec\",\"active\":true}"))
                .andExpect(status().isForbidden());

        // Create department
        MvcResult deptRes = mockMvc.perform(post("/api/v1/departments")
                        .header("Authorization", admToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"SEC_" + suffix + "\",\"name\":\"Security Ops\",\"active\":true}"))
                .andExpect(status().isCreated())
                .andReturn();
        String deptId = objectMapper.readTree(deptRes.getResponse().getContentAsString()).get("id").asText();

        // Create category
        MvcResult catRes = mockMvc.perform(post("/api/v1/categories")
                        .header("Authorization", admToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"ACCESS_" + suffix + "\",\"name\":\"Access\",\"description\":\"Access\",\"active\":true,\"requiresApproval\":true}"))
                .andExpect(status().isCreated())
                .andReturn();
        String catId = objectMapper.readTree(catRes.getResponse().getContentAsString()).get("id").asText();

        // Create user and deactivate
        String userEmail = "new-" + suffix.toLowerCase() + "@opsflow.local";
        MvcResult userRes = mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", admToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "StrongPassword!2026",
                                  "displayName": "New Agent",
                                  "role": "AGENT",
                                  "departmentId": "%s",
                                  "active": true
                                }
                                """.formatted(userEmail, deptId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andReturn();
        String userId = objectMapper.readTree(userRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(patch("/api/v1/users/" + userId)
                        .header("Authorization", admToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "displayName": "New Agent Updated",
                                  "role": "AGENT",
                                  "departmentId": "%s",
                                  "active": false
                                }
                                """.formatted(deptId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        // Create versioned workflow template (v1, then v2)
        mockMvc.perform(post("/api/v1/workflows")
                        .header("Authorization", admToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Access Approval %s",
                                  "categoryId": "%s",
                                  "active": true,
                                  "stages": [{"approverRole": "MANAGER", "required": true}]
                                }
                                """.formatted(suffix, catId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.version").value(1));

        MvcResult wf2Res = mockMvc.perform(post("/api/v1/workflows")
                        .header("Authorization", admToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Access Approval %s",
                                  "categoryId": "%s",
                                  "active": true,
                                  "stages": [
                                    {"approverRole": "MANAGER", "required": true},
                                    {"approverRole": "ADMIN", "required": true}
                                  ]
                                }
                                """.formatted(suffix, catId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.version").value(2))
                .andReturn();

        JsonNode wf2 = objectMapper.readTree(wf2Res.getResponse().getContentAsString());
        assert(wf2.get("stages").size() == 2);

        mockMvc.perform(get("/api/v1/workflows").header("Authorization", admToken))
                .andExpect(status().isOk());
    }
}
