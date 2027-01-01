package mk.thesishub;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.Duration;

import org.junit.jupiter.api.*;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Live mode: the assistant over HTTP and in Chrome, with a simulated API. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.flyway.schemas=ai_assistant", "spring.jpa.properties.hibernate.default_schema=ai_assistant",
        "spring.datasource.hikari.schema=ai_assistant", "thesishub.sample-workflows=true", "server.address=127.0.0.1"})
@AutoConfigureMockMvc
class AiAssistantIT extends IsolatedDatabaseIT {
    static final FakeAi api = new FakeAi();
    static final String UNAVAILABLE =
            "AI помошникот моментално не е достапен. Можеш да продолжиш со рачно уредување.";
    static final String ORIGINAL = "апликација за резервации на лаборатории со Spring Boot";
    @LocalServerPort
    int port;
    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcTemplate db;
    ChromeDriver browser;
    WebDriverWait wait;

    @DynamicPropertySource
    static void simulatedApi(DynamicPropertyRegistry registry) {
        registry.add("thesishub.ai.mode", () -> "live");
        registry.add("thesishub.ai.key", () -> FakeAi.KEY);
        registry.add("thesishub.ai.url", api::url);
    }

    @BeforeEach
    void reset() {
        api.reset();
    }

    @AfterEach
    void stop() {
        if (browser != null) {
            browser.quit();
        }
    }

    MockHttpServletRequestBuilder ask(String text) {
        return post("/ai/improve").param("text", text).param("consent", "true");
    }

    @Test
    void mentorAndStudentReceiveASuggestion() throws Exception {
        mvc.perform(ask("опис").with(user("2").roles("MENTOR")).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.text").value("Подобрен опис."));
        mvc.perform(ask("опис").with(user("7").roles("STUDENT")).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.text").value("Подобрен опис."));
    }

    @Test
    void otherRolesGuestsAndRequestsWithoutCsrfAreRejected() throws Exception {
        mvc.perform(ask("опис").with(user("1").roles("ADMIN")).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(ask("опис").with(csrf())).andExpect(status().is3xxRedirection());
        mvc.perform(ask("опис").with(user("7").roles("STUDENT"))).andExpect(status().isForbidden());
        assertTrue(api.bodies.isEmpty());
    }

    @Test
    void deactivatedAccountCannotSpendCalls() throws Exception {
        db.update("update users set active=false where id=11");
        try {
            mvc.perform(ask("опис").with(user("11").roles("STUDENT")).with(csrf())).andExpect(status().isForbidden());
            assertTrue(api.bodies.isEmpty());
        } finally {
            db.update("update users set active=true where id=11");
        }
    }

    @Test
    void consentAndTextAreCheckedOnTheServer() throws Exception {
        mvc.perform(post("/ai/improve").param("text", "опис").with(user("7").roles("STUDENT")).with(csrf()))
                .andExpect(status().isBadRequest());
        mvc.perform(ask(" ").with(user("7").roles("STUDENT")).with(csrf())).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Најпрво внеси опис што сакаш да го подобриш."));
        mvc.perform(ask("а".repeat(3001)).with(user("7").roles("STUDENT")).with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Описот може да има најмногу 3000 знаци."));
        assertTrue(api.bodies.isEmpty());
    }

    @Test
    void guestDoesNotSeeTheAssistant() {
        start();
        browser.get(address("/thesis-builder"));
        openBuilder();
        assertTrue(browser.findElements(By.cssSelector("[data-ai]")).isEmpty());
    }

    @Test
    void mentorAppliesTheSuggestionAndCanEditIt() {
        start();
        login("mentor", "MentorDemo123!");
        browser.get(address("/mentor/topics/new"));
        long topics = topics();
        var field = browser.findElement(By.name("description"));
        field.sendKeys(ORIGINAL);
        api.answer = FakeAi.text("Апликација за <b>резервации</b> на лаборатории.");
        click("[data-ai=ask]");
        assertTrue(api.bodies.isEmpty(), "Ништо не се испраќа пред согласност");
        assertTrue(browser.findElement(By.cssSelector(".ai")).getText().contains("надворешен AI сервис"));
        click("[data-ai=send]");
        waitForResult();
        assertEquals("Апликација за <b>резервации</b> на лаборатории.",
                browser.findElement(By.cssSelector("[data-ai=text]")).getText(), "HTML се прикажува како текст");
        assertEquals(ORIGINAL, field.getDomProperty("value"), "Полето се менува само со „Примени“");
        click("[data-ai=apply]");
        assertEquals("Апликација за <b>резервации</b> на лаборатории.", field.getDomProperty("value"));
        field.sendKeys(" Рачна измена.");
        assertTrue(field.getDomProperty("value").endsWith("Рачна измена."));
        assertEquals(topics, topics(), "Ништо не е зачувано");
        assertEquals(1, api.bodies.size());
        assertFalse(api.bodies.getFirst().contains("mentor@"));
    }

    @Test
    void studentRejectsTheSuggestionAndKeepsTheOriginal() {
        var field = studentForm();
        click("[data-ai=ask]");
        click("[data-ai=send]");
        waitForResult();
        click("[data-ai=reject]");
        assertEquals(ORIGINAL, field.getDomProperty("value"));
        assertFalse(browser.findElement(By.cssSelector("[data-ai=result]")).isDisplayed());
        click("[data-ai=ask]");
        waitForResult();
        assertEquals(2, api.bodies.size(), "Согласноста важи додека е отворена страницата");
    }

    @Test
    void errorAndEmptyFieldKeepTheText() {
        var field = studentForm();
        api.status = 500;
        click("[data-ai=ask]");
        click("[data-ai=send]");
        waitForMessage(UNAVAILABLE);
        assertEquals(ORIGINAL, field.getDomProperty("value"));
        assertTrue(browser.findElement(By.cssSelector("[data-ai=ask]")).isEnabled(), "Може повторно да се обиде");
        field.clear();
        click("[data-ai=ask]");
        waitForMessage("Најпрво внеси опис што сакаш да го подобриш.");
        assertEquals(1, api.bodies.size());
    }

    @Test
    void repeatedClicksSendOneRequest() {
        studentForm();
        api.delay = 800;
        click("[data-ai=ask]");
        browser.executeScript(
                "const b=document.querySelector('[data-ai=send]');b.click();b.click();document.querySelector('[data-ai=ask]').click()");
        waitForMessage("Се подобрува текстот...");
        waitForResult();
        assertEquals(1, api.bodies.size());
    }

    void start() {
        var options = new ChromeOptions();
        options.addArguments("--headless=new", "--disable-dev-shm-usage", "--window-size=1440,960");
        String binary = System.getProperty("thesishub.tests.chrome.binary");
        if (binary != null && !binary.isBlank()) {
            options.setBinary(binary);
        }
        if (Boolean.getBoolean("thesishub.tests.chrome.noSandbox")) {
            options.addArguments("--no-sandbox");
        }
        browser = new ChromeDriver(options);
        wait = new WebDriverWait(browser, Duration.ofSeconds(10));
    }

    WebElement studentForm() {
        start();
        login("student8", "StudentDemo123!");
        browser.get(address("/thesis-builder"));
        openBuilder();
        var field = browser.findElement(By.name("idea"));
        field.sendKeys(ORIGINAL);
        return field;
    }

    void openBuilder() {
        browser.findElement(By.cssSelector("main form[action$='/thesis-builder/start'] button")).click();
        wait.until(d -> !d.findElements(By.name("idea")).isEmpty());
    }

    void login(String name, String password) {
        browser.get(address("/login"));
        browser.findElement(By.name("username")).sendKeys(name + "@thesishub.example");
        browser.findElement(By.name("password")).sendKeys(password, Keys.ENTER);
        wait.until(d -> d.getCurrentUrl().endsWith("/dashboard"));
    }

    String address(String path) {
        return "http://127.0.0.1:" + port + path;
    }

    void click(String css) {
        var element = browser.findElement(By.cssSelector(css));
        browser.executeScript("arguments[0].scrollIntoView({block:'center',behavior:'instant'})", element);
        element.click();
    }

    void waitForResult() {
        wait.until(d -> d.findElement(By.cssSelector("[data-ai=result]")).isDisplayed());
    }

    void waitForMessage(String text) {
        wait.until(d -> d.findElement(By.cssSelector("[data-ai=status]")).getText().equals(text));
    }

    long topics() {
        return db.queryForObject("select count(*) from topics", Long.class);
    }
}
