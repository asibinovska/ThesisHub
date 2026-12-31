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
  @LocalServerPort int port;
  ChromeDriver browser;
  WebDriverWait wait;

  @BeforeEach void start() {
    var options = new ChromeOptions();
    options.addArguments("--headless=new", "--disable-dev-shm-usage", "--window-size=1440,960");
    if (Boolean.getBoolean("thesishub.tests.chrome.noSandbox")) options.addArguments("--no-sandbox");
    browser = new ChromeDriver(options);
    wait = new WebDriverWait(browser, Duration.ofSeconds(10));
  }

  @AfterEach void stop() {
    if (browser != null) browser.quit();
  }

  void open(String path) { browser.get("http://127.0.0.1:" + port + path); }
  WebElement focused() { return browser.switchTo().activeElement(); }
  void press(CharSequence... keys) { focused().sendKeys(keys); }

  /** Moves with Tab until the element has focus, as a person without a mouse would. */
  void tabTo(String css) {
    for (int i = 0; i < 80; i++) {
      if (Boolean.TRUE.equals(browser.executeScript("return document.activeElement.matches(arguments[0])", css))) return;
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

  @Test void skipLinkIsFirstAndMovesPastTheNavigation() {
    open("/topics");
    press(Keys.TAB);
    assertEquals("Премини на содржината", focused().getText());
    assertTrue(focused().getLocation().y >= 0, "Линкот е видлив кога има фокус");
    press(Keys.ENTER);
    assertEquals("content", focused().getAttribute("id"));
    press(Keys.TAB);
    assertEquals(Boolean.TRUE, browser.executeScript("return document.querySelector('#content').contains(document.activeElement)"));
  }

  @Test void studentAppliesForATopicAndCanCancelTheConfirmation() {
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

  @Test void mentorStartsAReview() {
    login("mentor", "MentorDemo123!");
    open("/mentor/requests/13");
    tabTo("button[value=review]");
    press(Keys.ENTER);
    wait.until(d -> !d.findElements(By.cssSelector("button[value=accept]")).isEmpty());
  }

  @Test void paragraphsDoNotKeepLineBreaksFromTheTemplate() {
    open("/about");
    assertEquals("normal", browser.executeScript("return getComputedStyle(document.querySelector('main p')).whiteSpace"));
    open("/topics/2");
    assertEquals("pre-line", browser.executeScript("return getComputedStyle(document.querySelector('.topic-description p')).whiteSpace"));
  }
}
