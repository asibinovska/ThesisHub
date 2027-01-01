package mk.thesishub;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Drives the real controllers against PostgreSQL. Each test is rolled back, so subclasses share
 * one context and one schema. Seed data: mentor 2, admin 1, request 4 (student 7) and request 5
 * compete for topic 1, request 13 is a custom proposal by student 12.
 */
@SpringBootTest(properties = {
        "spring.flyway.schemas=web_flow", "spring.jpa.properties.hibernate.default_schema=web_flow",
        "spring.datasource.hikari.schema=web_flow", "thesishub.sample-workflows=true"
})
@AutoConfigureMockMvc
@Transactional
abstract class WebFlowIT extends IsolatedDatabaseIT {
    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcTemplate db;
    @Autowired
    jakarta.persistence.EntityManager em;

    /** Submits a form and opens the page the browser is redirected to, with its flash messages. */
    String submitAndFollow(long actor, String role, String url, String... params) throws Exception {
        var form = post(url).with(user(String.valueOf(actor)).roles(role)).with(csrf());
        for (int i = 0; i < params.length; i += 2) {
            form.param(params[i], params[i + 1]);
        }
        var redirect = mvc.perform(form).andExpect(status().is3xxRedirection()).andReturn();
        em.flush();
        em.clear();
        return mvc.perform(get(redirect.getResponse().getRedirectedUrl())
                        .with(user(String.valueOf(actor)).roles(role)).flashAttrs(redirect.getFlashMap()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    Map<String, Object> request(long id) {
        return db.queryForMap("select * from requests where id=?", id);
    }

    long events(long id) {
        return db.queryForObject("select count(*) from proposal_events where request_id=?", Long.class, id);
    }

    String revision(long id) {
        em.flush();
        return request(id).get("review_revision").toString();
    }

    void act(long actor, String role, long id, String action, String... more) throws Exception {
        var params = new ArrayList<>(List.of("action", action, "key", String.valueOf(id),
                "reviewRevision", revision(id)));
        params.addAll(List.of(more));
        submitAndFollow(actor, role, "/" + role.toLowerCase() + "/requests/" + id, params.toArray(String[]::new));
    }

    String page(long actor, String role, String url) throws Exception {
        em.flush();
        em.clear();
        return mvc.perform(get(url).with(user(String.valueOf(actor)).roles(role)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    String guest(String url) throws Exception {
        return mvc.perform(get(url)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    String value(String sql, Object... params) {
        em.flush();
        return db.queryForObject(sql, String.class, params);
    }

    static int count(String text, String part) {
        return (text.length() - text.replace(part, "").length()) / part.length();
    }
}
