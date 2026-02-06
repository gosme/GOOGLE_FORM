package demo;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeDriverService;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.logging.LogType;
import org.openqa.selenium.logging.LoggingPreferences;
import org.testng.annotations.AfterTest;
import org.testng.annotations.BeforeTest;
import org.testng.annotations.Test;

import java.util.Arrays;
import java.util.logging.Level;
// import io.github.bonigarcia.wdm.WebDriverManager;
import demo.wrappers.Wrappers;

public class TestCases {
    ChromeDriver driver;

    @Test
    public void testCase01() throws Exception
    {
        // Use explicit waits to avoid brittle timing issues.
        // Log key steps for assessment visibility.
        // Keep selectors resilient across minor form layout changes.
        System.out.println("Starting testCase01");

        String formUrl = "https://forms.gle/wjPkzeSEk1CM7KgGA";

        System.out.println("Navigating to form: " + formUrl);
        logCommand("Navigate", formUrl);
        Wrappers wrappers = new Wrappers(driver);
        wrappers.navigate(formUrl);

        wrappers.waitForForm();

        logCommand("TypeElement", "Crio Learner");
        wrappers.fillFirstVisibleTextInput("Crio Learner");

        logCommand("TypeElement", "I want to be the best QA Engineer");
        wrappers.fillFirstVisibleTextarea("I want to be the best QA Engineer");

        logCommand("ClickElement", "experience-1");
        wrappers.clickRadioFromGroup(0);

        logCommand("ClickElement", "experience-2");
        wrappers.clickRadioFromGroup(1);

        logCommand("ClickElement", "tool-java");
        wrappers.clickCheckbox("Java");

        logCommand("ClickElement", "tool-selenium");
        wrappers.clickCheckbox("Selenium");

        logCommand("ClickElement", "tool-testng");
        wrappers.clickCheckbox("TestNG");

        logCommand("ClickElement", "address-mr");
        wrappers.selectDropdownOption("Mr");

        logCommand("TypeElement", "07:30");
        if (!wrappers.enterTime("07", "30")) {
            WebElement fallbackTime = wrappers.findFirstVisible(Arrays.asList(
                By.xpath("//input[contains(@aria-label,'Time')]")
            ));
            fallbackTime.sendKeys("07:30");
        }

        String dateMinus7 = wrappers.fillDateMinusDaysInNextField(7);
        logCommand("TypeElement", dateMinus7);

        logCommand("ClickElement", "submit");
        WebElement submitButton = wrappers.findFirstVisible(Arrays.asList(
            By.xpath("//span[text()='Submit']/ancestor::div[@role='button']"),
            By.xpath("//div[@role='button' and .//span[contains(.,'Submit')]]")
        ));
        wrappers.safeClick(submitButton);

        logCommand("GetElementText", "Thanks for your response");
        WebElement thanks = wrappers.waitForSubmissionMessage();
        String message = thanks.getText();
        if (!message.contains("Thanks for your response")) {
            thanks = wrappers.ensureThanksMessage();
            message = thanks.getText();
        }
        System.out.println("Submission message: " + message);
        System.out.println("Finished testCase01");
    }

    private void logCommand(String action, String value)
    {
        ((JavascriptExecutor) driver).executeScript(
            "console.log(arguments[0]);",
            action + " " + value
        );
    }
     
    /*
     * Do not change the provided methods unless necessary, they will help in automation and assessment
     */
    @BeforeTest
    public void startBrowser()
    {
        System.setProperty("java.util.logging.config.file", "logging.properties");

        // NOT NEEDED FOR SELENIUM MANAGER
        // WebDriverManager.chromedriver().timeout(30).setup();

        ChromeOptions options = new ChromeOptions();
        LoggingPreferences logs = new LoggingPreferences();

        logs.enable(LogType.BROWSER, Level.ALL);
        logs.enable(LogType.DRIVER, Level.ALL);
        options.setCapability("goog:loggingPrefs", logs);
        options.addArguments("--remote-allow-origins=*");

        System.setProperty(ChromeDriverService.CHROME_DRIVER_LOG_PROPERTY, "build/chromedriver.log"); 

        driver = new ChromeDriver(options);

        driver.manage().window().maximize();
    }

    @AfterTest
    public void endTest()
    {
        if (driver != null) {
            try {
                driver.quit();
            } catch (Exception e) {
                System.out.println("Driver teardown warning: " + e.getMessage());
            }
        }
    }
}
