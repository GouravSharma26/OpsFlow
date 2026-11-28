package com.opsflow.sla;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.opsflow.common.security.JwtService;
import com.opsflow.identity.domain.User;
import com.opsflow.identity.domain.UserRole;
import com.opsflow.identity.infrastructure.UserRepository;
import com.opsflow.notifications.application.OutboxPublisher;
import com.opsflow.notifications.infrastructure.NotificationRepository;
import com.opsflow.organisation.domain.Department;
import com.opsflow.organisation.domain.RequestCategory;
import com.opsflow.organisation.infrastructure.DepartmentRepository;
import com.opsflow.organisation.infrastructure.RequestCategoryRepository;
import com.opsflow.requests.domain.ServiceRequest;
import com.opsflow.requests.infrastructure.ServiceRequestRepository;
import com.opsflow.sla.application.SlaService;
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
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.scheduling.enabled=false")
@AutoConfigureMockMvc
class SlaAndNotificationsIntegrationTest extends PostgresIntegrationTestBase {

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
    private ServiceRequestRepository requestRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private SlaService slaService;

    @Autowired
    private OutboxPublisher outboxPublisher;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private Clock clock;

    private User requester;
    private User otherUser;
    private User manager;
    private RequestCategory category;

    @BeforeEach
    void setUp() {
        Instant now = clock.instant();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String hash = passwordEncoder.encode("TestPass!2026");

        Department dept = departmentRepository.saveAndFlush(new Department(
                UUID.randomUUID(), "SLA_" + suffix, "Support", null, true, now));

        requester = userRepository.saveAndFlush(new User(
                UUID.randomUUID(), "sla-req-" + suffix + "@opsflow.local", hash, "Req", UserRole.REQUESTER, dept.getId(), true, now));
        otherUser = userRepository.saveAndFlush(new User(
                UUID.randomUUID(), "sla-oth-" + suffix + "@opsflow.local", hash, "Other", UserRole.REQUESTER, dept.getId(), true, now));
        manager = userRepository.saveAndFlush(new User(
                UUID.randomUUID(), "sla-mgr-" + suffix + "@opsflow.local", hash, "Mgr", UserRole.MANAGER, dept.getId(), true, now));

        category = categoryRepository.saveAndFlush(new RequestCategory(
                UUID.randomUUID(), "SLA_CAT_" + suffix, "Support", "No approval", true, false, now));
    }

    @Test
    void assignsSlaOnSubmitEscalatesIdempotentlyAndDeliversNotifications() throws Exception {
        String reqToken = "Bearer " + jwtService.issueAccessToken(requester);
        String otherToken = "Bearer " + jwtService.issueAccessToken(otherUser);
        String mgrToken = "Bearer " + jwtService.issueAccessToken(manager);

        MvcResult createRes = mockMvc.perform(post("/api/v1/requests")
                        .header("Authorization", reqToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Critical outage",
                                  "description": "Service unreachable",
                                  "categoryId": "%s",
                                  "priority": "CRITICAL",
                                  "submit": true
                                }
                                """.formatted(category.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slaDueAt").isNotEmpty())
                .andReturn();

        JsonNode created = objectMapper.readTree(createRes.getResponse().getContentAsString());
        UUID requestId = UUID.fromString(created.get("id").asText());
        Instant createdAt = Instant.parse(created.get("createdAt").asText());
        Instant slaDueAt = Instant.parse(created.get("slaDueAt").asText());
        assertThat(Duration.between(createdAt, slaDueAt).toMinutes()).isBetween(239L, 241L);

        // Force SLA due timestamp into the past to simulate overdue state
        ServiceRequest entity = requestRepository.findById(requestId).orElseThrow();
        entity.assignSlaDueAt(clock.instant().minus(Duration.ofMinutes(15)));
        requestRepository.saveAndFlush(entity);

        // First scan escalates; second scan is idempotent
        assertThat(slaService.scanAndEscalateOverdueRequests()).isGreaterThanOrEqualTo(1);
        assertThat(slaService.scanAndEscalateOverdueRequests()).isZero();

        // Manager can view overdue queue; requester cannot
        mockMvc.perform(get("/api/v1/sla/overdue").header("Authorization", mgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[?(@.id=='" + requestId + "')]").exists());
        mockMvc.perform(get("/api/v1/sla/overdue").header("Authorization", reqToken))
                .andExpect(status().isForbidden());

        // Outbox publisher delivers notification once
        assertThat(outboxPublisher.publishPending()).isGreaterThanOrEqualTo(1);
        assertThat(outboxPublisher.publishPending()).isZero();

        long countAfterFirst = notificationRepository.findAll().stream()
                .filter(n -> n.getRecipientId().equals(requester.getId()))
                .count();
        assertThat(countAfterFirst).isEqualTo(1);

        MvcResult notifRes = mockMvc.perform(get("/api/v1/notifications")
                        .header("Authorization", reqToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].type").value("SLA_ESCALATED"))
                .andReturn();

        String notifId = objectMapper.readTree(notifRes.getResponse().getContentAsString())
                .get("items").get(0).get("id").asText();

        // Other user cannot mark requester's notification read
        mockMvc.perform(post("/api/v1/notifications/" + notifId + "/read")
                        .header("Authorization", otherToken))
                .andExpect(status().isForbidden());

        // Recipient marks read
        mockMvc.perform(post("/api/v1/notifications/" + notifId + "/read")
                        .header("Authorization", reqToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readAt").isNotEmpty());
    }
}
