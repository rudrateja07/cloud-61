
package tests;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.AriaRole;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestExecutionExceptionHandler;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class WeatherAppTest {

    static Playwright playwright;
    static Browser browser;

    BrowserContext context;
    Page page;

    String testUsername;
    String testPassword = "Test@12345";

    String appUrl =
            "https://weather-app-ten-gamma-19.vercel.app/";

    boolean debug =
            Boolean.parseBoolean(
                    System.getProperty("debug", "false")
            );

    // ==================================================
    // BROWSER SETUP
    // ==================================================

    @BeforeAll
    static void setup() {

        playwright = Playwright.create();

        String browserName =
                System.getProperty("browser", "chromium");

        BrowserType.LaunchOptions options =
                new BrowserType.LaunchOptions()
                        .setHeadless(false);

        switch (browserName.toLowerCase()) {

            case "firefox":
                browser = playwright.firefox().launch(options);
                System.out.println(
                        "========== BROWSER: FIREFOX =========="
                );
                break;

            case "edge":
                browser = playwright.chromium().launch(
                        options
                                .setChannel("msedge")
                                .setArgs(List.of(
                                        "--disable-features=LocalNetworkAccessChecks"
                                ))
                );
                System.out.println(
                        "========== BROWSER: EDGE =========="
                );
                break;

            case "chromium":
                browser = playwright.chromium().launch(options);
                System.out.println(
                        "========== BROWSER: CHROMIUM =========="
                );
                break;

            default:
                throw new IllegalArgumentException(
                        "Unsupported browser: " + browserName
                );
        }
    }

    // ==================================================
    // FRESH BROWSER CONTEXT FOR EACH TEST
    // ==================================================
    

    @BeforeEach
    void createPage() {

        context = browser.newContext(
                new Browser.NewContextOptions()
                        .setGeolocation(16.4419, 80.6225)
                        .setPermissions(List.of("geolocation"))
        );

        page = context.newPage();
        page.setDefaultTimeout(15000);
    }

    // ==================================================
    // SCREENSHOT CAPTURE ON TEST EXCEPTION
    // ==================================================

    @RegisterExtension
TestExecutionExceptionHandler screenshotOnFailure =
        new TestExecutionExceptionHandler() {

    @Override
    public void handleTestExecutionException(
            ExtensionContext extensionContext,
            Throwable cause) throws Throwable {

        System.out.println(
                "SCREENSHOT HANDLER: test exception detected");

        String testName =
                extensionContext.getRequiredTestMethod().getName();

        String browserName =
                System.getProperty("browser", "chromium");

        String timestamp = LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS"));

        Path evidenceDirectory = Paths.get("screenshots");

        try {
            Files.createDirectories(evidenceDirectory);

            Path textPath = evidenceDirectory.resolve(
                    testName + "_" + timestamp + ".txt");

            String currentUrl = "Unavailable";
            String pageTitle = "Unavailable";

            if (page != null && !page.isClosed()) {
                try {
                    currentUrl = page.url();
                } catch (Exception ignored) {
                    // Page URL could not be retrieved.
                }

                try {
                    pageTitle = page.title();
                } catch (Exception ignored) {
                    // Page title could not be retrieved.
                }

                Path screenshotPath = evidenceDirectory.resolve(
                        testName + "_" + timestamp + ".png");

                try {
                    page.screenshot(
                            new Page.ScreenshotOptions()
                                    .setPath(screenshotPath)
                                    .setFullPage(true));

                    System.out.println(
                            "Failure screenshot saved: "
                                    + screenshotPath.toAbsolutePath());

                } catch (Exception screenshotError) {
                    System.err.println(
                            "Screenshot failed: "
                                    + screenshotError.getMessage());
                }
            }

            String details =
                    "TEST FAILURE DETAILS\n"
                    + "====================\n"
                    + "Test name: " + testName + "\n"
                    + "Browser: " + browserName + "\n"
                    + "Timestamp: " + LocalDateTime.now() + "\n"
                    + "Current URL: " + currentUrl + "\n"
                    + "Page title: " + pageTitle + "\n"
                    + "Exception type: "
                    + cause.getClass().getName() + "\n"
                    + "Failure reason: " + cause.getMessage() + "\n";

            Files.writeString(textPath, details);

            System.out.println(
                    "Failure details saved: "
                            + textPath.toAbsolutePath());

        } catch (Exception evidenceError) {
            System.err.println(
                    "Could not save failure details: "
                            + evidenceError.getMessage());
        }

        throw cause;
    }
};

    // ==================================================
    // REGISTER USER
    // ==================================================

    private void registerUser() {

        testUsername =
                "cloud61_" + System.currentTimeMillis();

        String email =
                testUsername + "@example.com";

        System.out.println(
                "Creating test user: " + testUsername
        );

        page.navigate(appUrl);

        page.getByRole(
                AriaRole.LINK,
                new Page.GetByRoleOptions()
                        .setName("Get Started")
        ).first().click();

        page.locator("#username").fill(testUsername);
        page.locator("#email").fill(email);
        page.locator("#password").fill(testPassword);
        page.locator("#confirmPassword").fill(testPassword);

        page.getByRole(
                AriaRole.BUTTON,
                new Page.GetByRoleOptions()
                        .setName("Create Account")
        ).click();

        page.waitForURL("**/login");

        System.out.println(
                "Registration completed for: " + testUsername
        );
    }

    // ==================================================
    // LOGIN USER
    // ==================================================

    private void performLogin() {

        System.out.println(
                "Logging in with registered user: " + testUsername
        );

        page.locator("#username").fill(testUsername);
        page.locator("#password").fill(testPassword);

        page.getByRole(
                AriaRole.BUTTON,
                new Page.GetByRoleOptions()
                        .setName("Sign In")
        ).click();

        page.waitForURL("**/dashboard");

        Assertions.assertTrue(
                page.url().endsWith("/dashboard"),
                "User was not redirected to dashboard"
        );

        Locator dashboard =
                page.getByText(
                        "Weather Dashboard",
                        new Page.GetByTextOptions()
                                .setExact(true)
                );

        dashboard.waitFor();

        Assertions.assertTrue(
                dashboard.isVisible(),
                "Weather Dashboard was not displayed"
        );

        System.out.println(
                "Login successful for: " + testUsername
        );

        System.out.println(
                "Dashboard displayed successfully"
        );

        page.waitForTimeout(3000);
    }

    // ==================================================
    // SEARCH WEATHER
    // ==================================================

    private void searchWeather() {

        Locator searchBox =
                page.locator(
                        "input[placeholder='Search for a city...']"
                );

        searchBox.waitFor();
        searchBox.fill("Hyderabad");

        System.out.println("Searching for city: Hyderabad");

        page.getByRole(AriaRole.BUTTON).nth(1).click();

        page.waitForTimeout(3000);

        Assertions.assertTrue(
                page.locator("body")
                        .innerText()
                        .toLowerCase()
                        .contains("hyderabad"),
                "Hyderabad weather information was not displayed"
        );

        Assertions.assertTrue(
                page.getByText(
                        "5-Day Forecast",
                        new Page.GetByTextOptions()
                                .setExact(true)
                ).isVisible(),
                "5-Day Forecast was not displayed"
        );

        System.out.println(
                "Weather search result displayed successfully"
        );
    }

    // ==================================================
    // TEST 1: REGISTRATION
    // ==================================================

    @Test
    void registerNewUser() {

        registerUser();

        Assertions.assertTrue(
                page.url().contains("/login"),
                "Registration did not redirect to login page"
        );

        System.out.println(
                "Registration test completed successfully"
        );

        page.waitForTimeout(3000);

        if (debug) {
            page.waitForTimeout(10000);
        }
    }

    // ==================================================
    // TEST 2: LOGIN
    // ==================================================

    @Test
    void loginUser() {

        registerUser();
        performLogin();

        System.out.println(
                "Login test completed successfully"
        );

        if (debug) {
            page.waitForTimeout(10000);
        }
    }

    // ==================================================
    // TEST 3: WEATHER SEARCH
    // ==================================================

    @Test
    void searchWeatherByCity() {

        registerUser();
        performLogin();
        searchWeather();

        System.out.println(
                "Weather search test completed successfully"
        );

        if (debug) {
            page.waitForTimeout(10000);
        }
    }

    // ==================================================
    // CLEANUP AFTER EACH TEST
    // ==================================================

    @AfterEach
    void closeContext() {

        if (context != null) {
            context.close();
        }
    }

    // ==================================================
    // CLEANUP AFTER ALL TESTS
    // ==================================================

    @AfterAll
    static void tearDown() {

        if (browser != null) {
            browser.close();
        }

        if (playwright != null) {
            playwright.close();
        }
    }
}
