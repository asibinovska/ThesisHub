package mk.thesishub;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import jakarta.persistence.EntityManager;

import java.util.List;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = {"spring.flyway.schemas=rules21", "spring.jpa.properties.hibernate.default_schema=rules21",
        "spring.datasource.hikari.schema=rules21", "thesishub.sample-workflows=true"})
@AutoConfigureMockMvc
@Transactional
class BusinessRulesIT extends IsolatedDatabaseIT {
    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcTemplate db;
    @Autowired
    EntityManager em;

    String read(String sql) {
        em.flush();
        return db.queryForObject(sql, String.class);
    }

    void decision(String action, int revision, String message) throws Exception {
        mvc.perform(post("/mentor/requests/4").with(user("2").roles("MENTOR")).with(csrf())
                        .param("action", action).param("key", "4").param("reviewRevision", "" + revision)
                        .param("feedback", message))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attributeExists("success"));
        em.flush();
        em.clear();
    }

    @Test
    void staleDecisionCannotWriteOrReserve() throws Exception {
        decision("review", 0, "");
        String count = read("select count(*) from proposal_events where request_id=4");
        mvc.perform(post("/mentor/requests/4").with(user("2").roles("MENTOR")).with(csrf())
                        .param("action", "accept").param("key", "4").param("reviewRevision", "0"))
                .andExpect(flash().attributeExists("problem"));
        assertEquals(count, read("select count(*) from proposal_events where request_id=4"));
        assertEquals("UNDER_REVIEW", read("select status from requests where id=4"));
        assertEquals("AVAILABLE", read("select status from topics where id=1"));
    }

    @Test
    void mismatchedRequestKeyCannotChangeAnotherRow() throws Exception {
        mvc.perform(post("/mentor/requests/4").with(user("2").roles("MENTOR")).with(csrf())
                        .param("action", "review").param("key", "5").param("reviewRevision", "0"))
                .andExpect(status().isForbidden());
        assertEquals("2",
                read("select count(*) from requests where id in (4,5) and status='SUBMITTED' and review_revision=0"));
    }

    @Test
    void applicationOwnerCannotBeOverridden() throws Exception {
        String count = read("select count(*) from requests");
        mvc.perform(post("/student/topics/2/apply").with(user("7").roles("STUDENT")).with(csrf())
                        .param("action", "apply").param("key", "2").param("mentorId", "3")
                        .param("motivation", "Мотивација").param("experience", "SQL"))
                .andExpect(status().isForbidden());
        assertEquals(count, read("select count(*) from requests"));
    }

    @Test
    void pausedMentorCanFinishCorrectionsAndPdfUsesSubmittedRevision() throws Exception {
        decision("review", 0, "");
        decision("correct", 1, "Дополни ја апликацијата");
        db.update("update mentors set accepting=false where id=2");
        em.clear();
        mvc.perform(get("/student/topics/2/apply").with(user("7").roles("STUDENT")))
                .andExpect(status().isNotFound());
        String prior = read("select proposal from requests where id=4");
        mvc.perform(post("/student/requests/4").with(user("7").roles("STUDENT")).with(csrf())
                        .param("action", "resubmit").param("key", "4").param("reviewRevision", "2")
                        .param("motivation", "Нова мотивација").param("experience", "Практично искуство"))
                .andExpect(flash().attributeExists("success"));
        assertEquals("SUBMITTED", read("select status from requests where id=4"));
        assertEquals(prior,
                read("select snapshot from proposal_events where request_id=4 and status='REVISION_REQUESTED'"));
        String snapshot = read("select snapshot from proposal_events where request_id=4 order by id desc limit 1");
        assertEquals(read("select proposal from requests where id=4"), snapshot);
        assertTrue(snapshot.contains("Нова мотивација"));
        for (String role : List.of("mentor", "student")) {
            var data = mvc.perform(get("/" + role + "/requests/4/pdf").with(user(role.equals("mentor") ? "2" : "7")
                            .roles(role.equals("mentor") ? "MENTOR" : "STUDENT"))).andExpect(status().isOk())
                    .andExpect(content().contentType("application/pdf")).andReturn().getResponse()
                    .getContentAsByteArray();
            try (var document = Loader.loadPDF(data)) {
                String text = new PDFTextStripper().getText(document);
                assertTrue(text.contains("Нова мотивација"));
                assertTrue(text.contains("Практично искуство"));
            }
        }
        mvc.perform(get("/student/requests/4/pdf").with(user("9").roles("STUDENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void areaDependencyCannotBeDisabledByAdmin() throws Exception {
        mvc.perform(post("/admin/areas").with(user("1").roles("ADMIN")).with(csrf())
                        .param("action", "toggleArea").param("key", "1"))
                .andExpect(flash().attributeExists("problem"));
        assertEquals("true", read("select active::text from areas where id=1"));
    }

    @Test
    void publishedTopicCannotBeEditedDuringReview() throws Exception {
        decision("review", 0, "");
        mvc.perform(get("/mentor/topics/1/edit").with(user("2").roles("MENTOR")))
                .andExpect(status().isForbidden());
        assertEquals("2",
                read("select count(*) from requests where topic_id=1 and status in ('SUBMITTED','UNDER_REVIEW')"));
    }
}
