package mk.thesishub;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

/** AI_MODE=demo, the default: a prepared example for each form and no request to any AI service. */
class AiDemoIT extends WebFlowIT {
    static final String EXPLANATION = "Ова е однапред подготвен пример. Не е генериран од AI";

    @Test
    void eachFormHasItsOwnLabelledExample() throws Exception {
        String mentor = page(2, "MENTOR", "/mentor/topics/new");
        String builder = mvc.perform(post("/thesis-builder/start").with(user("8").roles("STUDENT")).with(csrf()))
                .andReturn().getResponse().getRedirectedUrl();
        String student = page(8, "STUDENT", builder);
        for (String form : new String[]{mentor, student}) {
            assertEquals(1, count(form, "data-ai=\"ask\""));
            assertTrue(form.contains("Демо режим") && form.contains(EXPLANATION));
            assertFalse(form.contains("Предлог од AI"), "Примерот не се претставува како резултат од AI");
            assertFalse(form.contains("OpenAI"), "Нема согласност бидејќи ништо не се испраќа");
        }
        assertTrue(mentor.contains("лабораториска опрема") && !student.contains("лабораториска опрема"));
        assertTrue(student.contains("заедничко учење") && !mentor.contains("заедничко учење"));
    }

    @Test
    void guestDoesNotSeeTheDemo() throws Exception {
        var session = new MockHttpSession();
        String url = mvc.perform(post("/thesis-builder/start").session(session).with(csrf()))
                .andReturn().getResponse().getRedirectedUrl();
        String form = mvc.perform(get(url).session(session)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(form.contains("name=\"idea\""));
        assertFalse(form.contains("Подобри со AI"));
    }

    @Test
    void endpointDoesNotImproveTextInDemoMode() throws Exception {
        mvc.perform(post("/ai/improve").param("text", "Опис").param("consent", "true")
                        .with(user("2").roles("MENTOR")).with(csrf()))
                .andExpect(status().isServiceUnavailable());
    }
}
