package mk.thesishub;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;

import mk.thesishub.repository.AccountRepo;
import mk.thesishub.service.Hub;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "spring.flyway.schemas=qa_security", "spring.jpa.properties.hibernate.default_schema=qa_security",
        "spring.datasource.hikari.schema=qa_security", "thesishub.sample-workflows=true"
})
@AutoConfigureMockMvc
class SecurityAndNavigationIT extends IsolatedDatabaseIT {
    @Autowired
    MockMvc mvc;
    @Autowired
    Hub hub;
    @Autowired
    AccountRepo accounts;
    @Autowired
    BCryptPasswordEncoder passwords;

    @Test
    void authorizationMatrixAndCsrf() throws Exception {
        mvc.perform(get("/student/profile")).andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/mentor/profile").with(user("7").roles("STUDENT")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/admin/catalog").with(user("2").roles("MENTOR")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/student/profile").with(user("1").roles("ADMIN")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/admin/catalog").with(user("1").roles("ADMIN"))).andExpect(status().isOk());
        mvc.perform(get("/mentor/profile").with(user("2").roles("MENTOR"))).andExpect(status().isOk());
        mvc.perform(post("/student/profile").with(user("7").roles("STUDENT")).param("action", "profile"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/student/profile").with(user("7").roles("STUDENT")).with(csrf().useInvalidToken())
                .param("action", "profile")).andExpect(status().isForbidden());
    }

    @Test
    void registrationPersistsAHashAndInvalidRegistrationRollsBack() throws Exception {
        var before = accounts.count();
        register("reject-qa@example.test", "12", "TestPass123!", "TestPass123!");
        assertEquals(before, accounts.count());
        register("valid-qa@example.test", "982301", "TestPass123!", "TestPass123!");
        var user = accounts.findByEmailIgnoreCase("valid-qa@example.test").orElseThrow();
        assertNotEquals("TestPass123!", user.passwordHash);
        assertTrue(passwords.matches("TestPass123!", user.passwordHash));
        mvc.perform(formLogin().user("valid-qa@example.test").password("wrong-password"))
                .andExpect(unauthenticated());
        mvc.perform(formLogin().user("valid-qa@example.test").password("TestPass123!"))
                .andExpect(authenticated().withRoles("STUDENT"));
    }

    private void register(String email, String index, String password, String confirm) throws Exception {
        mvc.perform(post("/register").with(csrf()).param("action", "register")
                        .param("first", "Тест").param("last", "Студент").param("program", "ПИТ")
                        .param("index", index).param("email", email).param("password", password).param("confirm", confirm))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void serverFiltersBeforePagingAndDoesNotDuplicateResults() throws Exception {
        var c = hub.read(null);
        var topic = c.published().stream().filter(t -> t.idea()).findFirst().orElseThrow();
        var request = "/topics/" + topic.id + "/select-mentor";
        var response = mvc.perform(get(request).param("page", "2"))
                .andExpect(status().isOk()).andExpect(model().attribute("currentPage", 2))
                .andReturn().getModelAndView();
        assertNotNull(response);
        assertEquals(8, ((List<?>) response.getModel().get("mentorChoices")).size());
        mvc.perform(get(request).param("q", "zz-qa-no-results").param("page", "9"))
                .andExpect(status().isOk()).andExpect(model().attribute("currentPage", 1))
                .andExpect(model().attribute("mentorTotal", 0));
        mvc.perform(get("/topics").param("q", topic.title).param("area", topic.areaId.toString()))
                .andExpect(status().isOk()).andExpect(content().string(containsString(topic.title)));
        mvc.perform(get("/mentors").param("q", "Иван Китановски"))
                .andExpect(status().isOk()).andExpect(model().attribute("total", 1));
    }

    @Test
    void missingRecordIdReturnsValidationInsteadOfAnInternalError() throws Exception {
        mvc.perform(post("/student/requests/1").with(user("7").roles("STUDENT")).with(csrf())
                        .param("action", "withdraw"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("problem"));
    }
}
