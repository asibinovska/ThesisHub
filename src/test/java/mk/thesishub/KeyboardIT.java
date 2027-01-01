package mk.thesishub;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;

import org.junit.jupiter.api.*;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

/** Important flows with the keyboard only: no clicks and no scripted form values. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.flyway.schemas=keyboard", "spring.jpa.properties.hibernate.default_schema=keyboard",
        "spring.datasource.hikari.schema=keyboard", "thesishub.sample-workflows=true", "server.address=127.0.0.1"})
class KeyboardIT extends IsolatedDatabaseIT {
    @LocalServerPort
    int port;
    ChromeDriver browser;
    WebDriverWait wait;

    @BeforeEach
    void start() {
        var options = new ChromeOptions();
        options.addArguments("--headless=new", "--disable-dev-shm-usage", "--window-size=1440,960");
        if (Boolean.getBoolean("thesishub.tests.chrome.noSandbox")) {
            options.addArguments("--no-sandbox");
        }
        browser = new ChromeDriver(options);
        wait = new WebDriverWait(browser, Duration.ofSeconds(10));
    }

    @AfterEach
    void stop() {
        if (browser != null) {
            browser.quit();
        }
    }

    void open(String path) {
        browser.get("http://127.0.0.1:" + port + path);
    }

    WebElement focused() {
        return browser.switchTo().activeElement();
    }

    void press(CharSequence... keys) {
        focused().sendKeys(keys);
    }

    /** Moves with Tab until the element has focus, as a person without a mouse would. */
    void tabTo(String css) {
        for (int i = 0; i < 80; i++) {
            if (Boolean.TRUE.equals(
                    browser.executeScript("return document.activeElement.matches(arguments[0])", css))) {
                return;
            }
            press(Keys.TAB);
        }
        fail("Не е достапно со Tab: " + css);
    }

    void login(String name, String password) {
        open("/login");
        tabTo("[name=username]");
        press(name + "@thesishub.example");
        tabTo("[name=password]");
        press(password, Keys.ENTER);
        wait.until(d -> d.getCurrentUrl().endsWith("/dashboard"));
    }

    @Test
    void skipLinkIsFirstAndMovesPastTheNavigation() {
        open("/topics");
        press(Keys.TAB);
        assertEquals("Премини на содржината", focused().getText());
        assertTrue(focused().getLocation().y >= 0, "Линкот е видлив кога има фокус");
        press(Keys.ENTER);
        assertEquals("content", focused().getAttribute("id"));
        press(Keys.TAB);
        assertEquals(Boolean.TRUE,
                browser.executeScript("return document.querySelector('#content').contains(document.activeElement)"));
    }

    @Test
    void studentAppliesForATopicAndCanCancelTheConfirmation() {
        login("student8", "StudentDemo123!");
        open("/student/topics/2/apply");
        tabTo("[name=motivation]");
        press("Мотивација внесена со тастатура");
        tabTo("[name=experience]");
        press("Java");
        tabTo("button[value=apply]");
        press(Keys.ENTER);
        wait.until(d -> !d.findElements(By.cssSelector("#th-confirm[open]")).isEmpty());
        press(Keys.ESCAPE);
        wait.until(d -> d.findElements(By.cssSelector("#th-confirm[open]")).isEmpty());
        assertEquals("apply", focused().getAttribute("value"), "Фокусот се враќа на копчето");
        press(Keys.ENTER);
        wait.until(d -> !d.findElements(By.cssSelector("#th-confirm[open]")).isEmpty());
        tabTo("#th-confirm button[value=confirm]");
        press(Keys.ENTER);
        wait.until(d -> d.getCurrentUrl().matches(".*/student/requests/[0-9]+"));
        assertTrue(browser.findElement(By.tagName("main")).getText().contains("Мотивација внесена со тастатура"));
    }

    @Test
    void mentorStartsAReview() {
        login("mentor", "MentorDemo123!");
        open("/mentor/requests/13");
        tabTo("button[value=review]");
        press(Keys.ENTER);
        wait.until(d -> !d.findElements(By.cssSelector("button[value=accept]")).isEmpty());
    }

    @Test
    void mentorUsesTheAiDemoWithoutAnyRequest() {
        login("mentor", "MentorDemo123!");
        open("/mentor/topics/new");
        aiDemo("description", "лабораториска опрема");
    }

    @Test
    void studentUsesTheAiDemoWithoutAnyRequest() {
        login("student8", "StudentDemo123!");
        open("/thesis-builder");
        tabTo("main form[action$='/thesis-builder/start'] button");
        press(Keys.ENTER);
        wait.until(d -> !d.findElements(By.name("idea")).isEmpty());
        aiDemo("idea", "заедничко учење");
    }

    /** Empty field, reject, apply and manual editing; the browser sends nothing while the example is used. */
    void aiDemo(String name, String example) {
        var field = browser.findElement(By.name(name));
        var result = browser.findElement(By.cssSelector("[data-ai=result]"));
        browser.executeScript("performance.clearResourceTimings()");
        tabTo("[data-ai=ask]");
        press(Keys.ENTER);
        assertEquals("Најпрво внеси опис што сакаш да го подобриш.",
                browser.findElement(By.cssSelector("[data-ai=status]")).getText());
        assertFalse(result.isDisplayed());
        assertEquals(name, focused().getAttribute("name"));
        press("мој опис");
        tabTo("[data-ai=ask]");
        press(Keys.ENTER);
        assertTrue(result.isDisplayed());
        assertTrue(result.getText().contains("Не е генериран од AI") && result.getText().contains(example));
        assertEquals("мој опис", field.getDomProperty("value"), "Полето не се менува без „Примени“");
        tabTo("[data-ai=reject]");
        press(Keys.ENTER);
        assertFalse(result.isDisplayed());
        assertEquals("мој опис", field.getDomProperty("value"));
        press(Keys.ENTER);
        tabTo("[data-ai=apply]");
        press(Keys.ENTER);
        assertTrue(field.getDomProperty("value").contains(example));
        press(Keys.END, " Рачна измена.");
        assertTrue(field.getDomProperty("value").contains("Рачна измена."));
        assertEquals(0L, browser.executeScript(
                "return performance.getEntriesByType('resource').filter(r => r.initiatorType === 'fetch' || r.initiatorType === 'xmlhttprequest').length"));
    }

    @Test
    void homeBookOpensTurnsPagesAndCloses() {
        open("/");
        var toggle = browser.findElement(By.cssSelector(".folio-toggle"));
        var counter = browser.findElement(By.cssSelector(".folio-count"));
        String first = browser.findElement(By.cssSelector(".b-title")).getText();
        String total = counter.getText().substring(5);
        tabTo(".folio [data-turn='1']");
        press(Keys.ENTER);
        assertEquals("02 / " + total, counter.getText());
        wait.until(d -> !d.findElement(By.cssSelector(".b-title")).getText().equals(first));
        press(Keys.ARROW_LEFT);
        assertEquals("01 / " + total, counter.getText());
        assertEquals(0L, reachable(), "Затворена книга нема достапни линкови");

        browser.executeScript("arguments[0].focus()", toggle);
        press(Keys.ENTER);
        assertEquals("true", toggle.getAttribute("aria-expanded"));
        assertEquals("Затвори ја книгата", toggle.getText());
        assertEquals(1L, reachable(), "Се користи само линкот на тековната тема");
        press(Keys.ARROW_RIGHT);
        assertEquals("02 / " + total, counter.getText());
        assertEquals(1L, reachable());
        assertEquals(true, browser.executeScript("""
                const sheet = document.querySelector('.folio .sheet.turned');
                sheet.getAnimations().forEach(a => { a.pause(); a.currentTime = a.effect.getTiming().duration * .45; });
                const inFront = new DOMMatrix(getComputedStyle(sheet).transform).transformPoint(new DOMPoint(100, 0)).z > 20;
                sheet.getAnimations().forEach(a => a.finish());
                return inFront;"""), "Листот се врти пред книгата, не зад неа");
        press(Keys.ESCAPE);
        assertEquals("false", toggle.getAttribute("aria-expanded"));
        assertEquals("Отвори ја книгата", focused().getText());
        press(Keys.ENTER);
        browser.executeScript("document.querySelector('.folio .sheet:not([inert]) a').focus()");
        String target = focused().getAttribute("href");
        press(Keys.ENTER);
        wait.until(d -> d.getCurrentUrl().equals(target));
    }

    @Test
    void firstVisitRendersTheWholeHomePage() {
        browser.manage().deleteAllCookies();
        open("/");
        assertFalse(browser.findElements(By.cssSelector("form[action='/thesis-match'] [name='_csrf']")).isEmpty());
        assertFalse(browser.findElements(By.cssSelector("footer")).isEmpty(), "Страницата не смее да се прекине");
    }

    long reachable() {
        return (Long) browser.executeScript(
                "return [...document.querySelectorAll('.folio .book a')].filter(a => !a.closest('[inert]')).length");
    }

    @Test
    void paragraphsDoNotKeepLineBreaksFromTheTemplate() {
        open("/about");
        assertEquals("normal",
                browser.executeScript("return getComputedStyle(document.querySelector('main p')).whiteSpace"));
        open("/topics/2");
        assertEquals("pre-line", browser.executeScript(
                "return getComputedStyle(document.querySelector('.topic-description p')).whiteSpace"));
    }
}
