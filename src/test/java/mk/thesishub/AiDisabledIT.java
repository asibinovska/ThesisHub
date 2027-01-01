package mk.thesishub;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

/** AI_MODE=disabled: the application works as before and does not show the assistant. */
@TestPropertySource(properties = "thesishub.ai.mode=disabled")
class AiDisabledIT extends WebFlowIT {
    @Test
    void formsDoNotShowTheAssistant() throws Exception {
        String topic = page(2, "MENTOR", "/mentor/topics/new");
        assertFalse(topic.contains("Подобри со AI") || topic.contains("Демо режим"));
        String builder = mvc.perform(post("/thesis-builder/start").with(user("8").roles("STUDENT")).with(csrf()))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        String form = page(8, "STUDENT", builder);
        assertTrue(form.contains("name=\"idea\""));
        assertFalse(form.contains("Подобри со AI") || form.contains("Демо режим"));
    }

    @Test
    void directRequestGetsAnExplanation() throws Exception {
        mvc.perform(post("/ai/improve").param("text", "Опис").param("consent", "true")
                        .with(user("2").roles("MENTOR")).with(csrf()))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value(
                        "AI помошникот моментално не е достапен. Можеш да продолжиш со рачно уредување."));
    }
}
