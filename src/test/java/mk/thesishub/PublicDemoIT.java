package mk.thesishub;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import mk.thesishub.service.Hub;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** The default "demo" profile, where sample mentors are switched off. */
@SpringBootTest(properties = {
        "spring.flyway.schemas=public_demo", "spring.jpa.properties.hibernate.default_schema=public_demo",
        "spring.datasource.hikari.schema=public_demo"
})
@AutoConfigureMockMvc
@Transactional
class PublicDemoIT extends IsolatedDatabaseIT {
    @Autowired
    MockMvc mvc;
    @Autowired
    Hub hub;

    @Test
    void sampleMentorsCannotLogInButStudentsAndTheAdministratorCan() throws Exception {
        mvc.perform(formLogin().user("mentor@thesishub.example").password("MentorDemo123!"))
                .andExpect(unauthenticated());
        mvc.perform(formLogin().user("student@thesishub.example").password("StudentDemo123!"))
                .andExpect(authenticated());
        mvc.perform(formLogin().user("admin@thesishub.example").password("AdminDemo123!")).andExpect(authenticated());
    }

    @Test
    void sampleTopicsAndMentorsAreHidden() throws Exception {
        var catalog = hub.read(null);
        assertTrue(catalog.published().stream().allMatch(t -> t.idea() || t.official()));
        assertTrue(catalog.directory().stream().allMatch(m -> m.source != null));
        assertEquals(23, catalog.directory().size());
        assertEquals(38, catalog.published().size());
        mvc.perform(get("/topics/2")).andExpect(status().isNotFound());
        mvc.perform(get("/mentors/2")).andExpect(status().isNotFound());
        mvc.perform(get("/student/topics/2/apply").with(user("7").roles("STUDENT"))).andExpect(status().isNotFound());
    }

    @Test
    void publicPagesOpen() throws Exception {
        for (String path : new String[]{"/", "/about", "/topics", "/mentors", "/mentors?mode=demo", "/thesis-match",
                "/thesis-builder"}) {
            mvc.perform(get(path)).andExpect(status().isOk());
        }
    }
}
