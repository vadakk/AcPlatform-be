package com.acplatform.formative;

import com.acplatform.LocalIntegrationTest;
import com.acplatform.common.enums.AccessRole;
import com.acplatform.common.enums.Level;
import com.acplatform.common.enums.OverrideKind;
import com.acplatform.common.enums.Recurrence;
import com.acplatform.common.enums.Visibility;
import com.acplatform.organization.Branch;
import com.acplatform.organization.BranchRepository;
import com.acplatform.organization.Diocese;
import com.acplatform.organization.DioceseRepository;
import com.acplatform.organization.Parish;
import com.acplatform.organization.ParishRepository;
import com.acplatform.organization.Region;
import com.acplatform.organization.RegionRepository;
import com.acplatform.user.AppUser;
import com.acplatform.user.AppUserRepository;
import com.acplatform.user.RefreshTokenRepository;
import com.acplatform.user.Role;
import com.acplatform.user.UserRole;
import com.acplatform.user.UserRoleRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end integration tests for the Meeting domain.
 *
 * <p>Four users with disjoint roles exercise:</p>
 * <ul>
 *   <li>Alice  — RESPONSABILE at parish P1, branch GIOVANI. Creates and edits.</li>
 *   <li>Bob    — MEMBRO at parish P1 (no branch restriction). Read-only in reach.</li>
 *   <li>Carol  — RESPONSABILE at parish P2. Different parish: cannot see P1 meetings.</li>
 *   <li>Dave   — MEMBRO at P1, promoted to EDITOR collaborator on Alice's meeting.</li>
 * </ul>
 */
class MeetingFlowIT extends LocalIntegrationTest {

    @Autowired WebApplicationContext context;
    @Autowired ObjectMapper          objectMapper;

    @Autowired AppUserRepository      users;
    @Autowired UserRoleRepository     roles;
    @Autowired RefreshTokenRepository tokens;
    @Autowired RegionRepository       regions;
    @Autowired DioceseRepository      dioceses;
    @Autowired ParishRepository       parishes;
    @Autowired BranchRepository       branches;
    @Autowired MeetingRepository      meetings;
    @Autowired MeetingCollaboratorRepository collaborators;
    @Autowired MeetingBranchRepository meetingBranches;
    @Autowired MeetingOccurrenceOverrideRepository overrides;

    private MockMvc mockMvc;

    // ---- per-test state set in setUp() ----
    private Branch giovani;
    private Parish p1;
    private Parish p2;

    private String aliceToken;
    private String bobToken;
    private String carolToken;
    private String daveToken;

    private UUID aliceId;
    private UUID bobId;
    private UUID carolId;
    private UUID daveId;

    @BeforeEach
    void setUp() throws Exception {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        // --- clean tables in dependency order ---
        overrides.deleteAllInBatch();
        meetingBranches.deleteAllInBatch();
        collaborators.deleteAllInBatch();
        meetings.deleteAllInBatch();
        roles.deleteAllInBatch();
        tokens.deleteAllInBatch();
        users.deleteAllInBatch();
        parishes.deleteAllInBatch();
        dioceses.deleteAllInBatch();
        regions.deleteAllInBatch();

        // --- org hierarchy ---
        Region region = regions.save(Region.builder().name("Lazio").code("LAZ").build());
        Diocese diocese = dioceses.save(Diocese.builder().region(region).name("Roma").code("RO").build());
        p1 = parishes.save(Parish.builder().diocese(diocese).name("Parrocchia S. Pietro").build());
        p2 = parishes.save(Parish.builder().diocese(diocese).name("Parrocchia S. Paolo").build());
        giovani = branches.findByCode("ACG_GIOVANI").orElseThrow();

        // --- register users ---
        aliceToken = registerAndLogin("alice@ac.it");
        bobToken   = registerAndLogin("bob@ac.it");
        carolToken = registerAndLogin("carol@ac.it");
        daveToken  = registerAndLogin("dave@ac.it");

        aliceId = userId(aliceToken);
        bobId   = userId(bobToken);
        carolId = userId(carolToken);
        daveId  = userId(daveToken);

        // --- assign roles directly ---
        AppUser alice = users.findById(aliceId).orElseThrow();
        AppUser bob   = users.findById(bobId).orElseThrow();
        AppUser carol = users.findById(carolId).orElseThrow();
        AppUser dave  = users.findById(daveId).orElseThrow();

        // Alice: RESPONSABILE at P1, branch GIOVANI
        roles.save(UserRole.builder().user(alice).role(Role.RESPONSABILE)
                .level(Level.PARROCCHIALE).parish(p1).branch(giovani)
                .grantedAt(OffsetDateTime.now()).build());
        // Bob: MEMBRO at P1 (omnicomprensivo)
        roles.save(UserRole.builder().user(bob).role(Role.MEMBRO)
                .level(Level.PARROCCHIALE).parish(p1).branch(null)
                .grantedAt(OffsetDateTime.now()).build());
        // Carol: RESPONSABILE at P2, branch GIOVANI
        roles.save(UserRole.builder().user(carol).role(Role.RESPONSABILE)
                .level(Level.PARROCCHIALE).parish(p2).branch(giovani)
                .grantedAt(OffsetDateTime.now()).build());
        // Dave: MEMBRO at P1 (omnicomprensivo)
        roles.save(UserRole.builder().user(dave).role(Role.MEMBRO)
                .level(Level.PARROCCHIALE).parish(p1).branch(null)
                .grantedAt(OffsetDateTime.now()).build());
    }

    // =========================================================================
    // Create
    // =========================================================================

    @Test
    void create_byResponsabile_returns201WithMeetingDto() throws Exception {
        String body = createBody(p1.getId(), giovani.getId(), Visibility.PUBBLICO,
                Recurrence.UNA_TANTUM, null);

        MvcResult result = mockMvc.perform(post("/api/v1/meetings")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Test meeting"))
                .andExpect(jsonPath("$.published").value(false))
                .andReturn();

        JsonNode dto = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(dto.get("id").asText()).isNotBlank();
        assertThat(dto.get("objective").asText()).isEqualTo("Some objective");
    }

    @Test
    void create_byMembro_returns403() throws Exception {
        // Bob is MEMBRO — no authoring rights
        String body = createBody(p1.getId(), giovani.getId(), Visibility.PUBBLICO,
                Recurrence.UNA_TANTUM, null);

        mockMvc.perform(post("/api/v1/meetings")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void create_atWrongParish_returns403() throws Exception {
        // Carol has RESPONSABILE only at P2, not P1
        String body = createBody(p1.getId(), giovani.getId(), Visibility.PUBBLICO,
                Recurrence.UNA_TANTUM, null);

        mockMvc.perform(post("/api/v1/meetings")
                        .header("Authorization", "Bearer " + carolToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    // =========================================================================
    // Read / visibility
    // =========================================================================

    @Test
    void getById_draft_onlyCreatorCanSee() throws Exception {
        UUID meetingId = createMeeting(aliceToken, p1.getId(), giovani.getId(),
                Visibility.PUBBLICO, Recurrence.UNA_TANTUM, null);

        // Alice (creator) can see draft
        mockMvc.perform(get("/api/v1/meetings/" + meetingId)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk());

        // Bob (MEMBRO, in reach) cannot see draft — returns 404 (hidden, not forbidden)
        mockMvc.perform(get("/api/v1/meetings/" + meetingId)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void getById_published_inReachVisible_outOfReachHidden() throws Exception {
        UUID meetingId = createMeeting(aliceToken, p1.getId(), giovani.getId(),
                Visibility.PUBBLICO, Recurrence.UNA_TANTUM, null);
        publishMeeting(aliceToken, meetingId);

        // Bob is in reach (P1) — can see it
        mockMvc.perform(get("/api/v1/meetings/" + meetingId)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Test meeting"));

        // Carol is in reach of P2 only — cannot see P1 meeting
        mockMvc.perform(get("/api/v1/meetings/" + meetingId)
                        .header("Authorization", "Bearer " + carolToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void getById_riservato_sensitiveFieldsHiddenFromNonCollaborator() throws Exception {
        UUID meetingId = createMeeting(aliceToken, p1.getId(), giovani.getId(),
                Visibility.RISERVATO, Recurrence.UNA_TANTUM, null);
        publishMeeting(aliceToken, meetingId);

        // Bob can read (in reach) but sensitive fields must be null
        MvcResult result = mockMvc.perform(get("/api/v1/meetings/" + meetingId)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode dto = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(dto.get("objective").isNull()).isTrue();
        assertThat(dto.get("gospelText").isNull()).isTrue();
        assertThat(dto.get("activityDescription").isNull()).isTrue();
        // Title and description must still be visible
        assertThat(dto.get("title").asText()).isEqualTo("Test meeting");
    }

    @Test
    void getById_riservato_creatorSeesDetails() throws Exception {
        UUID meetingId = createMeeting(aliceToken, p1.getId(), giovani.getId(),
                Visibility.RISERVATO, Recurrence.UNA_TANTUM, null);
        publishMeeting(aliceToken, meetingId);

        MvcResult result = mockMvc.perform(get("/api/v1/meetings/" + meetingId)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode dto = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(dto.get("objective").asText()).isEqualTo("Some objective");
    }

    // =========================================================================
    // Edit
    // =========================================================================

    @Test
    void update_byCreator_succeeds() throws Exception {
        UUID meetingId = createMeeting(aliceToken, p1.getId(), giovani.getId(),
                Visibility.PUBBLICO, Recurrence.UNA_TANTUM, null);

        String patchBody = """
                { "title": "Updated title" }
                """;

        mockMvc.perform(patch("/api/v1/meetings/" + meetingId)
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated title"));
    }

    @Test
    void update_byEditorCollaborator_succeeds() throws Exception {
        UUID meetingId = createMeeting(aliceToken, p1.getId(), giovani.getId(),
                Visibility.PUBBLICO, Recurrence.UNA_TANTUM, null);

        // Promote Dave to EDITOR collaborator directly in the DB
        Meeting meeting = meetings.findById(meetingId).orElseThrow();
        AppUser dave = users.findById(daveId).orElseThrow();
        collaborators.save(MeetingCollaborator.builder()
                .meeting(meeting)
                .user(dave)
                .accessRole(AccessRole.EDITOR)
                .invitedBy(users.findById(aliceId).orElseThrow())
                .build());

        String patchBody = """
                { "title": "Dave's title" }
                """;

        mockMvc.perform(patch("/api/v1/meetings/" + meetingId)
                        .header("Authorization", "Bearer " + daveToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Dave's title"));
    }

    @Test
    void update_byNonEditor_returns403() throws Exception {
        UUID meetingId = createMeeting(aliceToken, p1.getId(), giovani.getId(),
                Visibility.PUBBLICO, Recurrence.UNA_TANTUM, null);

        String patchBody = """
                { "title": "Bob's title" }
                """;

        mockMvc.perform(patch("/api/v1/meetings/" + meetingId)
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchBody))
                .andExpect(status().isForbidden());
    }

    // =========================================================================
    // Recurrence + holiday-skip
    // =========================================================================

    @Test
    void occurrences_weeklySeriesSkipsItalianHoliday() throws Exception {
        // Weekly series in the window around Christmas 2025.
        // Series starts 2025-12-11 (Thursday), until 2026-01-08, weekly.
        // Thursdays: 12-11 (ok), 12-18 (ok), 12-25 (Christmas→skip),
        //            2026-01-01 (New Year→skip), 2026-01-08 (ok).
        // Expected: 12-11, 12-18, 01-08 → 3 occurrences.

        String body = """
                {
                  "title": "Weekly meeting",
                  "visibility": "PUBBLICO",
                  "level": "PARROCCHIALE",
                  "parishId": "%s",
                  "scheduledAt": "2025-12-11T18:00:00Z",
                  "durationMinutes": 60,
                  "recurrence": "SETTIMANALE",
                  "recurrenceUntil": "2026-01-08",
                  "branchIds": ["%s"]
                }
                """.formatted(p1.getId(), giovani.getId());

        MvcResult created = mockMvc.perform(post("/api/v1/meetings")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        String meetingId = objectMapper.readTree(created.getResponse().getContentAsString())
                .get("id").asText();

        MvcResult result = mockMvc.perform(get("/api/v1/meetings/" + meetingId + "/occurrences"
                        + "?from=2025-12-11&to=2026-01-08")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode occurrences = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(occurrences).hasSize(3);
        assertThat(occurrences.get(0).get("date").asText()).isEqualTo("2025-12-11");
        assertThat(occurrences.get(1).get("date").asText()).isEqualTo("2025-12-18");
        assertThat(occurrences.get(2).get("date").asText()).isEqualTo("2026-01-08");
    }

    @Test
    void occurrences_rescheduledOverride_movesOccurrence() throws Exception {
        // Series: weekly on Thursdays, 2025-12-04 start.
        // We cancel 12-11 and reschedule 12-18 to 12-20.
        // Visible dates: 12-04, (12-11 cancelled), 12-20 (rescheduled), 12-25 (holiday→skip).

        String body = """
                {
                  "title": "Override meeting",
                  "visibility": "PUBBLICO",
                  "level": "PARROCCHIALE",
                  "parishId": "%s",
                  "scheduledAt": "2025-12-04T18:00:00Z",
                  "durationMinutes": 60,
                  "recurrence": "SETTIMANALE",
                  "recurrenceUntil": "2025-12-25",
                  "branchIds": ["%s"]
                }
                """.formatted(p1.getId(), giovani.getId());

        MvcResult created = mockMvc.perform(post("/api/v1/meetings")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        String meetingId = objectMapper.readTree(created.getResponse().getContentAsString())
                .get("id").asText();

        // Cancel 12-11
        mockMvc.perform(put("/api/v1/meetings/" + meetingId + "/occurrences/2025-12-11/override")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "kind": "CANCELLED" }
                                """))
                .andExpect(status().isNoContent());

        // Reschedule 12-18 to 12-20
        mockMvc.perform(put("/api/v1/meetings/" + meetingId + "/occurrences/2025-12-18/override")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "kind": "RESCHEDULED", "newDate": "2025-12-20" }
                                """))
                .andExpect(status().isNoContent());

        MvcResult result = mockMvc.perform(get("/api/v1/meetings/" + meetingId + "/occurrences"
                        + "?from=2025-12-04&to=2025-12-25")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode occurrences = objectMapper.readTree(result.getResponse().getContentAsString());
        // Expected: 12-04, 12-20 (rescheduled). 12-11 cancelled, 12-18 moved, 12-25 holiday.
        assertThat(occurrences).hasSize(2);
        assertThat(occurrences.get(0).get("date").asText()).isEqualTo("2025-12-04");
        assertThat(occurrences.get(1).get("date").asText()).isEqualTo("2025-12-20");
        assertThat(occurrences.get(1).get("overrideKind").asText())
                .isEqualTo(OverrideKind.RESCHEDULED.name());
    }

    // =========================================================================
    // Calendar endpoint
    // =========================================================================

    @Test
    void calendar_returnsOccurrencesInReach() throws Exception {
        // Alice creates and publishes a UNA_TANTUM meeting on 2025-06-15.
        String body = """
                {
                  "title": "June meeting",
                  "visibility": "PUBBLICO",
                  "level": "PARROCCHIALE",
                  "parishId": "%s",
                  "scheduledAt": "2025-06-15T10:00:00Z",
                  "recurrence": "UNA_TANTUM",
                  "branchIds": ["%s"]
                }
                """.formatted(p1.getId(), giovani.getId());

        MvcResult created = mockMvc.perform(post("/api/v1/meetings")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        String meetingId = objectMapper.readTree(created.getResponse().getContentAsString())
                .get("id").asText();
        publishMeeting(aliceToken, meetingId);

        // Bob (in reach of P1) sees the meeting in the calendar
        MvcResult calResult = mockMvc.perform(get("/api/v1/meetings/calendar?from=2025-06-01&to=2025-06-30")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode occ = objectMapper.readTree(calResult.getResponse().getContentAsString());
        assertThat(occ).hasSize(1);
        assertThat(occ.get(0).get("meetingTitle").asText()).isEqualTo("June meeting");

        // Carol (in reach of P2 only) sees nothing
        MvcResult carolResult = mockMvc.perform(get("/api/v1/meetings/calendar?from=2025-06-01&to=2025-06-30")
                        .header("Authorization", "Bearer " + carolToken))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(objectMapper.readTree(carolResult.getResponse().getContentAsString())).isEmpty();
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    private String registerAndLogin(String email) throws Exception {
        String regBody = """
                { "email": "%s", "password": "ChangeMe123!" }
                """.formatted(email);

        MvcResult reg = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regBody))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(reg.getResponse().getContentAsString())
                .get("accessToken").asText();
    }

    private UUID userId(String token) throws Exception {
        // JWT sub claim carries the user UUID (not the email).
        String payload = token.split("\\.")[1];
        int mod = payload.length() % 4;
        if (mod != 0) payload = payload + "=".repeat(4 - mod);
        byte[] bytes = java.util.Base64.getUrlDecoder().decode(payload);
        JsonNode claims = objectMapper.readTree(bytes);
        return UUID.fromString(claims.get("sub").asText());
    }

    private String createBody(UUID parishId, UUID branchId, Visibility visibility,
                               Recurrence recurrence, LocalDate recurrenceUntil) {
        String until = recurrenceUntil != null
                ? "\"recurrenceUntil\": \"" + recurrenceUntil + "\","
                : "";
        return """
                {
                  "title": "Test meeting",
                  "objective": "Some objective",
                  "visibility": "%s",
                  "level": "PARROCCHIALE",
                  "parishId": "%s",
                  "scheduledAt": "2025-09-10T18:00:00Z",
                  "recurrence": "%s",
                  %s
                  "branchIds": ["%s"]
                }
                """.formatted(visibility.name(), parishId, recurrence.name(), until, branchId);
    }

    private UUID createMeeting(String token, UUID parishId, UUID branchId,
                                Visibility visibility, Recurrence recurrence,
                                LocalDate recurrenceUntil) throws Exception {
        String body = createBody(parishId, branchId, visibility, recurrence, recurrenceUntil);

        MvcResult result = mockMvc.perform(post("/api/v1/meetings")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        return UUID.fromString(
                objectMapper.readTree(result.getResponse().getContentAsString())
                        .get("id").asText());
    }

    private void publishMeeting(String token, UUID meetingId) throws Exception {
        publishMeeting(token, meetingId.toString());
    }

    private void publishMeeting(String token, String meetingId) throws Exception {
        mockMvc.perform(post("/api/v1/meetings/" + meetingId + "/publish")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
    }
}
