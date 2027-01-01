package mk.thesishub;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(
        properties = {
                "spring.flyway.schemas=hub_v9_test",
                "thesishub.sample-workflows=true",
                "spring.jpa.properties.hibernate.default_schema=hub_v9_test",
                "spring.datasource.hikari.schema=hub_v9_test"
        })
@AutoConfigureMockMvc
@Transactional
class WorkflowIT extends IsolatedDatabaseIT {
    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcTemplate db;
    @Autowired
    jakarta.persistence.EntityManager em;

    String value(String sql) {
        em.flush();
        return db.queryForObject(sql, String.class);
    }

    void change(String role, String url, String action, String... values) throws Exception {
        String id =
                switch (role) {
                    case "MENTOR" -> "2";
                    case "ADMIN" -> "1";
                    default -> "7";
                };
        var request = post(url).with(csrf()).param("action", action);
        if (!role.isEmpty()) {
            request.with(user(id).roles(role));
        }
        for (int i = 0; i < values.length; i += 2) {
            request.param(values[i], values[i + 1]);
        }
        if (java.util.Set.of("review", "accept", "reject", "withdraw", "cancel", "correct", "resubmit")
                .contains(action)) {
            String key = values[1];
            request.param("reviewRevision", value("select review_revision from requests where id=" + key));
        }
        // Since V22 a topic carries an optimistic version that every change must repeat.
        if (java.util.Set.of("publish", "archive").contains(action)) {
            request.param("version", value("select version from topics where id=" + values[1]));
        }
        mvc.perform(request)
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("success"));
    }

    @Test
    void loginAndAccess() throws Exception {
        for (String role : new String[]{"Student", "Mentor", "Admin"}) {
            mvc.perform(
                            formLogin()
                                    .user(role.toLowerCase() + "@thesishub.example")
                                    .password(role + "Demo123!"))
                    .andExpect(authenticated());
        }
        mvc.perform(formLogin().user("student@thesishub.example").password("wrong"))
                .andExpect(unauthenticated());
        mvc.perform(get("/admin/users").with(user("7").roles("STUDENT")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/student/requests/3").with(user("7").roles("STUDENT")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/mentor/topics/3/edit").with(user("2").roles("MENTOR")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/student/requests").with(user("7").roles("STUDENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void registrationAndDeactivation() throws Exception {
        change(
                "",
                "/register",
                "register",
                "first",
                "Ана",
                "last",
                "Тест",
                "program",
                "ПИТ",
                "index",
                "990123",
                "email",
                "test@example.org",
                "password",
                "Password123",
                "confirm",
                "Password123");
        mvc.perform(formLogin().user("test@example.org").password("Password123"))
                .andExpect(authenticated());
        change(
                "ADMIN",
                "/admin/users",
                "toggleUser",
                "key",
                value("select id from users where email='test@example.org'"));
        mvc.perform(formLogin().user("test@example.org").password("Password123"))
                .andExpect(unauthenticated());
    }

    @Test
    void applicationAndCancellation() throws Exception {
        change(
                "MENTOR",
                "/mentor/topics/new",
                "save",
                "title",
                "Тест тема",
                "summary",
                "Опис",
                "description",
                "Опис",
                "area",
                "1",
                "objective",
                "Цел",
                "outcome",
                "Исход",
                "kind",
                "MIXED",
                "requirements",
                "SQL",
                "tech",
                "Java",
                "difficulty",
                "BEGINNER",
                "months",
                "3");
        String id = value("select id from topics where title='Тест тема'");
        change("MENTOR", "/mentor/topics", "publish", "key", id);
        mvc.perform(get("/topics").param("area", "1").param("q", "Тест тема"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Тест тема")));
        mvc.perform(get("/topics/compare?ids=1,2")).andExpect(status().isOk());
        String url = "/student/topics/" + id + "/apply";
        change("STUDENT", url, "apply", "key", id, "motivation", "Мотив", "experience", "Java");
        mvc.perform(
                        post(url)
                                .with(user("7").roles("STUDENT"))
                                .with(csrf())
                                .param("action", "apply")
                                .param("key", id)
                                .param("motivation", "А")
                                .param("experience", "Б"))
                .andExpect(flash().attributeExists("problem"));
        String r = value("select id from requests where topic_id=" + id);
        change("MENTOR", "/mentor/requests/" + r, "review", "key", r);
        change("MENTOR", "/mentor/requests/" + r, "accept", "key", r);
        assertEquals("ASSIGNED", value("select status from topics where id=" + id));
        assertEquals("CLOSED", value("select status from requests where id=4"));
        change("MENTOR", "/mentor/agreements", "cancel", "key", r, "feedback", "Промена");
        assertEquals("AVAILABLE", value("select status from topics where id=" + id));
        change("MENTOR", "/mentor/topics", "archive", "key", id);
        assertEquals("ARCHIVED", value("select status from topics where id=" + id));
    }

    @Test
    void proposalAndCancellationWithoutInventingTopic() throws Exception {
        String count = value("select count(*) from topics");
        change("MENTOR", "/mentor/requests/13", "review", "key", "13");
        change("MENTOR", "/mentor/requests/13", "accept", "key", "13");
        assertEquals("ACTIVE", value("select agreement from requests where id=13"));
        assertNull(value("select topic_id from requests where id=13"));
        mvc.perform(post("/mentor/agreements").with(user("2").roles("MENTOR")).with(csrf())
                .param("action", "complete").param("key", "13")).andExpect(status().isForbidden());
        change("MENTOR", "/mentor/requests/13", "cancel", "key", "13", "feedback", "Промена");
        assertEquals("CANCELLED", value("select agreement from requests where id=13"));
        assertEquals(count, value("select count(*) from topics"));
    }

    @Test
    void competingRequests() throws Exception {
        change("MENTOR", "/mentor/requests/4", "review", "key", "4");
        change("MENTOR", "/mentor/requests/4", "accept", "key", "4");
        assertEquals("CLOSED", value("select status from requests where id=5"));
    }

    @Test
    void withdrawalAndRejection() throws Exception {
        change("STUDENT", "/student/requests", "withdraw", "key", "4");
        change("MENTOR", "/mentor/requests/5", "review", "key", "5");
        change("MENTOR", "/mentor/requests/5", "reject", "key", "5", "feedback", "Образложение");
        assertEquals("WITHDRAWN", value("select status from requests where id=4"));
        assertEquals("REJECTED", value("select status from requests where id=5"));
    }

    @Test
    void mentorAvailabilityPreservesPendingRequests() throws Exception {
        change(
                "MENTOR",
                "/mentor/profile",
                "profile",
                "first",
                "Илина",
                "last",
                "Ветрова",
                "areas",
                "1",
                "areas",
                "2",
                "degree",
                "Професор");
        mvc.perform(
                        post("/student/topics/2/apply")
                                .with(user("7").roles("STUDENT"))
                                .with(csrf())
                                .param("action", "apply")
                                .param("key", "2")
                                .param("motivation", "Мотив")
                                .param("experience", "SQL"))
                .andExpect(flash().attributeExists("problem"));
        assertEquals("SUBMITTED", value("select status from requests where id=4"));
    }

    @Test
    void archiveClosesApplications() throws Exception {
        change("MENTOR", "/mentor/topics", "archive", "key", "1", "reason", "Промена на планот");
        assertEquals("2", value("select count(*) from requests where topic_id=1 and status='CLOSED'"));
    }

    @Test
    void studentCancelsCustomAgreementWithHistory() throws Exception {
        change("MENTOR", "/mentor/requests/13", "review", "key", "13");
        change("MENTOR", "/mentor/requests/13", "accept", "key", "13");
        mvc.perform(post("/student/requests/13").with(user("12").roles("STUDENT")).with(csrf())
                .param("action", "cancel").param("key", "13").param("reviewRevision", "2")
                .param("feedback", "Промена")).andExpect(flash().attributeExists("success"));
        assertEquals("CANCELLED", value("select agreement from requests where id=13"));
        assertEquals("ACCEPTED", value("select status from requests where id=13"));
        assertEquals("12", value("select actor_id from proposal_events where request_id=13 order by id desc limit 1"));
    }

    @Test
    void publicDirectorySeparatesAcademicProfilesFromDemoAccounts() throws Exception {
        var html = mvc.perform(get("/mentors").param("q", "Китановски"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(html.contains("Иван Китановски"));
        String id = value("select id from mentors where contact='ivan.kitanovski@finki.ukim.mk'");
        assertTrue(html.contains("/mentors/" + id));
        assertEquals("0",
                value("select count(*) from topics t join mentors m on m.id=t.mentor_id where m.source is not null"));
        assertEquals("0",
                value("select count(*) from users u join mentors m using(id) where m.source is not null and (u.active or u.password_hash is not null or m.accepting)"));
        for (Long key : db.queryForList("select id from mentors where source is not null", Long.class)) {
            mvc.perform(get("/mentors/" + key))
                    .andExpect(status().isOk())
                    .andExpect(content().string(org.hamcrest.Matchers.containsString("Предмети по семестар")))
                    .andExpect(content().string(
                            org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("/propose"))));
        }
        mvc.perform(get("/mentors").param("q", "Ветрова"))
                .andExpect(content().string(
                        org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Илина Ветрова"))));
        mvc.perform(get("/mentors").param("mode", "demo").param("q", "Ветрова"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Илина Ветрова")));
    }

    @Test
    void cannotSendProposalsToPublicProfessors() throws Exception {
        String id = value("select id from mentors where contact='ivan.kitanovski@finki.ukim.mk'");
        String path = "/student/mentors/" + id + "/propose";
        mvc.perform(get(path).with(user("7").roles("STUDENT"))).andExpect(status().isForbidden());
        mvc.perform(post(path).with(user("7").roles("STUDENT")).with(csrf())
                        .param("action", "propose").param("key", id).param("title", "Предлог")
                        .param("area", "1").param("description", "Опис").param("objective", "Цел")
                        .param("outcome", "Резултат"))
                .andExpect(status().isForbidden());
        assertEquals("0",
                value("select count(*) from requests r join mentors m on m.id=r.mentor_id where m.source is not null"));
    }
}
