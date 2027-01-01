package mk.thesishub;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

/** Proposal and agreement states, from the rules in CLAUDE.md section 7. */
class LifecycleIT extends WebFlowIT {
    static final long REQUEST = 4, COMPETITOR = 5, TOPIC = 1, STUDENT = 7, MENTOR = 2;

    /** The only transitions a person may start, with the resulting visible state. */
    static final Map<String, Map<String, String>> ALLOWED = Map.of(
            "SUBMITTED", Map.of("review", "UNDER_REVIEW", "withdraw", "WITHDRAWN"),
            "UNDER_REVIEW", Map.of("correct", "REVISION_REQUESTED", "reject", "REJECTED", "accept", "ACTIVE",
                    "withdraw", "WITHDRAWN"),
            "REVISION_REQUESTED", Map.of("resubmit", "SUBMITTED", "withdraw", "WITHDRAWN"),
            "ACTIVE", Map.of("cancel", "CANCELLED", "confirmReady", "ACTIVE"),
            "REJECTED", Map.of(), "WITHDRAWN", Map.of(), "CLOSED", Map.of(), "CANCELLED", Map.of(), "COMPLETED",
            Map.of());

    static final List<String> ACTIONS =
            List.of("review", "correct", "reject", "accept", "withdraw", "resubmit", "cancel", "confirmReady");

    static Stream<Arguments> everyStateAndAction() {
        return ALLOWED.keySet().stream().sorted()
                .flatMap(state -> ACTIONS.stream().map(action -> Arguments.of(state, action)));
    }

    static String role(String action) {
        return Set.of("withdraw", "resubmit").contains(action) ? "STUDENT" : "MENTOR";
    }

    void reach(String state) throws Exception {
        switch (state) {
            case "SUBMITTED" -> {
            }
            case "UNDER_REVIEW" -> act(MENTOR, "MENTOR", REQUEST, "review");
            case "REVISION_REQUESTED" -> {
                reach("UNDER_REVIEW");
                act(MENTOR, "MENTOR", REQUEST, "correct", "feedback", "Дополни");
            }
            case "REJECTED" -> {
                reach("UNDER_REVIEW");
                act(MENTOR, "MENTOR", REQUEST, "reject", "feedback", "Причина");
            }
            case "WITHDRAWN" -> act(STUDENT, "STUDENT", REQUEST, "withdraw");
            case "CLOSED" -> {
                act(MENTOR, "MENTOR", COMPETITOR, "review");
                act(MENTOR, "MENTOR", COMPETITOR, "accept");
            }
            case "ACTIVE" -> {
                reach("UNDER_REVIEW");
                act(MENTOR, "MENTOR", REQUEST, "accept");
            }
            case "CANCELLED" -> {
                reach("ACTIVE");
                act(STUDENT, "STUDENT", REQUEST, "cancel", "feedback", "Промена");
            }
            case "COMPLETED" -> {
                reach("ACTIVE");
                act(STUDENT, "STUDENT", REQUEST, "confirmReady");
                act(MENTOR, "MENTOR", REQUEST, "confirmReady");
            }
            default -> fail(state);
        }
        assertEquals(state, state(REQUEST), "Почетна состојба");
    }

    String state(long id) {
        return value("select coalesce(agreement,status) from requests where id=?", id);
    }

    String topicStatus() {
        return value("select status from topics where id=?", TOPIC);
    }

    @ParameterizedTest(name = "{0} + {1}")
    @MethodSource("everyStateAndAction")
    void onlyListedTransitionsAreAccepted(String from, String action) throws Exception {
        reach(from);
        var before = request(REQUEST);
        long history = events(REQUEST);
        String topic = topicStatus();
        String role = role(action);
        long actor = role.equals("STUDENT") ? STUDENT : MENTOR;
        var response = mvc.perform(post("/" + role.toLowerCase() + "/requests/" + REQUEST)
                        .with(user("" + actor).roles(role)).with(csrf())
                        .param("action", action).param("key", "" + REQUEST)
                        .param("reviewRevision", before.get("review_revision").toString())
                        .param("feedback", "Образложение").param("motivation", "Мотив").param("experience", "Java"))
                .andReturn();
        em.flush();
        String expected = ALLOWED.get(from).get(action);
        if (expected != null) {
            assertTrue(response.getFlashMap().containsKey("success"), "Дозволен премин е одбиен");
            assertEquals(expected, state(REQUEST));
            assertEquals(history + 1, events(REQUEST), "Точно еден запис во историјата");
        } else {
            assertFalse(response.getFlashMap().containsKey("success"), "Недозволен премин е прифатен");
            assertTrue(response.getResponse().getStatus() == 403 || response.getFlashMap().containsKey("problem"));
            assertEquals(before, request(REQUEST), "Барањето е делумно изменето");
            assertEquals(history, events(REQUEST));
            assertEquals(topic, topicStatus());
        }
    }

    @ParameterizedTest(name = "прв потврдува {0}")
    @CsvSource({"STUDENT", "MENTOR"})
    void agreementCompletesOnlyAfterBothSidesConfirm(String first) throws Exception {
        reach("ACTIVE");
        String second = first.equals("STUDENT") ? "MENTOR" : "STUDENT";
        act(first.equals("STUDENT") ? STUDENT : MENTOR, first, REQUEST, "confirmReady");
        assertEquals("ACTIVE", state(REQUEST));
        act(first.equals("STUDENT") ? STUDENT : MENTOR, first, REQUEST, "confirmReady");
        assertEquals("ACTIVE", state(REQUEST), "Една страна не може да потврди двапати");
        act(second.equals("STUDENT") ? STUDENT : MENTOR, second, REQUEST, "confirmReady");
        assertEquals("COMPLETED", state(REQUEST));
        assertEquals("ASSIGNED", topicStatus());
        assertEquals(List.of("SUBMITTED", "UNDER_REVIEW", "ACCEPTED", "ACCEPTED", "ACCEPTED"),
                db.queryForList(
                        "select case status when 'PENDING' then 'SUBMITTED' else status end from proposal_events "
                                + "where request_id=? order by id", String.class, REQUEST));
    }

    @Test
    void acceptanceClosesCompetitorsAndOtherRequestsOfTheStudent() throws Exception {
        submitAndFollow(STUDENT, "STUDENT", "/student/topics/3/apply", "action", "apply", "key", "3",
                "motivation", "Мотив", "experience", "Python");
        String other = value("select id from requests where student_id=7 and topic_id=3 and status='SUBMITTED'");
        reach("ACTIVE");
        assertEquals("CLOSED", state(COMPETITOR));
        assertEquals("CLOSED", state(Long.parseLong(other)), "Барање кај друг ментор");
        assertEquals("AVAILABLE", value("select status from topics where id=3"));
    }

    @Test
    void cancellationReleasesTheTopicWithoutReopeningClosedRequests() throws Exception {
        reach("CANCELLED");
        assertEquals("CLOSED", state(COMPETITOR));
        assertEquals("AVAILABLE", topicStatus());
        assertTrue(page(9, "STUDENT", "/topics/1").contains("/student/topics/1/apply"),
                "Темата повторно прима апликации");
    }

    @ParameterizedTest(name = "{0} бара причина")
    @CsvSource({"correct,UNDER_REVIEW", "reject,UNDER_REVIEW"})
    void reasonIsMandatory(String action, String from) throws Exception {
        reach(from);
        var before = request(REQUEST);
        act(MENTOR, "MENTOR", REQUEST, action, "feedback", "   ");
        assertEquals(before, request(REQUEST));
    }

    @ParameterizedTest(name = "{1} ({0}) не може {2}")
    @CsvSource({"7,STUDENT,accept", "7,STUDENT,reject", "7,STUDENT,review", "7,STUDENT,correct",
            "3,MENTOR,accept", "3,MENTOR,reject", "9,STUDENT,withdraw", "2,MENTOR,withdraw", "2,MENTOR,resubmit",
            "1,ADMIN,accept", "1,ADMIN,reject", "1,ADMIN,review", "1,ADMIN,cancel", "1,ADMIN,confirmReady"})
    void onlyTheParticipantInTheRightRoleActs(long actor, String role, String action) throws Exception {
        reach(Set.of("cancel", "confirmReady").contains(action) ? "ACTIVE" : "UNDER_REVIEW");
        var before = request(REQUEST);
        for (String area : List.of("student", "mentor", "admin")) {
            mvc.perform(post("/" + area + "/requests/" + REQUEST).with(user("" + actor).roles(role)).with(csrf())
                            .param("action", action).param("key", "" + REQUEST).param("feedback", "Текст")
                            .param("reviewRevision", before.get("review_revision").toString()))
                    .andExpect(status().isForbidden());
        }
        em.flush();
        assertEquals(before, request(REQUEST));
    }

    @Test
    void studentWithAnAgreementCannotStartAnother() throws Exception {
        reach("COMPLETED");
        String text = submitAndFollow(STUDENT, "STUDENT", "/student/topics/2/apply", "action", "apply", "key", "2",
                "motivation", "Мотив", "experience", "Java");
        assertTrue(text.contains("Веќе имаш"));
        assertEquals("0",
                value("select count(*) from requests where student_id=7 and topic_id=2 and status='SUBMITTED'"));
    }

    @ParameterizedTest
    @CsvSource({"archive", "publish"})
    void reservedTopicCannotBeChanged(String action) throws Exception {
        reach("COMPLETED");
        mvc.perform(post("/mentor/topics").with(user("2").roles("MENTOR")).with(csrf()).param("action", action)
                        .param("key", "1").param("version", value("select version from topics where id=1"))
                        .param("reason", "Измена"))
                .andExpect(status().isForbidden());
        assertEquals("ASSIGNED", topicStatus());
    }

    @Test
    @DisplayName("Апликација за тема може да се поднесе само еднаш")
    void duplicateApplicationIsRefused() throws Exception {
        String[] form = {"action", "apply", "key", "2", "motivation", "Мотив", "experience", "Java"};
        submitAndFollow(14, "STUDENT", "/student/topics/2/apply", form);
        String text = submitAndFollow(14, "STUDENT", "/student/topics/2/apply", form);
        assertTrue(text.contains("Веќе имаш поднесено барање."));
        assertEquals("1", value("select count(*) from requests where student_id=14 and topic_id=2"));
    }
}
