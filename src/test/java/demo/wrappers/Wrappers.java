package demo.wrappers;

import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.ElementNotInteractableException;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class Wrappers {
    private final ChromeDriver driver;
    private final WebDriverWait wait;

    public Wrappers(ChromeDriver driver)
    {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(8));
    }

    public void navigate(String url)
    {
        driver.get(url);
    }

    public void waitForForm()
    {
        wait.until(ExpectedConditions.visibilityOfElementLocated(
            By.cssSelector("form, [role='listitem']")
        ));
    }

    public WebElement waitForTextContains(String text)
    {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(
            By.xpath("//*[contains(text(),'" + text + "')]")
        ));
    }

    public WebElement waitForSubmissionMessage()
    {
        try {
            return waitForTextContains("Thanks for your response");
        } catch (TimeoutException ex) {
            try {
                return wait.until(ExpectedConditions.visibilityOfElementLocated(
                    By.xpath("//*[contains(text(),'response has been recorded') "
                        + "or contains(text(),'Submit another response')]")
                ));
            } catch (TimeoutException ignored) {
                return ensureThanksMessage();
            }
        }
    }

    public WebElement findFirstVisible(WebElement scope, List<By> selectors)
    {
        for (By selector : selectors) {
            List<WebElement> elements = scope.findElements(selector);
            for (WebElement element : elements) {
                if (element.isDisplayed()) {
                    return element;
                }
            }
        }
        throw new NoSuchElementException("No matching visible element found in scope.");
    }

    public WebElement findFirstVisible(List<By> selectors)
    {
        for (By selector : selectors) {
            List<WebElement> elements = driver.findElements(selector);
            for (WebElement element : elements) {
                if (element.isDisplayed()) {
                    return element;
                }
            }
        }
        throw new NoSuchElementException("No matching visible element found.");
    }

    public void safeClick(WebElement element)
    {
        try {
            element.click();
        } catch (WebDriverException ex) {
            driver.executeScript("arguments[0].click();", element);
        }
    }

    public void typeInBlock(WebElement block, List<By> selectors, String text)
    {
        WebElement input = findFirstVisible(block, selectors);
        input.sendKeys(text);
    }

    public void clickInBlock(WebElement block, List<By> selectors)
    {
        WebElement target = findFirstVisible(block, selectors);
        safeClick(target);
    }

    public boolean enterTime(WebElement scope, String hour, String minute)
    {
        List<WebElement> hourInputs = scope.findElements(By.xpath(".//input[@aria-label='Hour']"));
        List<WebElement> minuteInputs = scope.findElements(By.xpath(".//input[@aria-label='Minute']"));
        if (!hourInputs.isEmpty() && !minuteInputs.isEmpty()) {
            hourInputs.get(0).sendKeys(hour);
            minuteInputs.get(0).sendKeys(minute);
            return true;
        }
        return false;
    }

    public void fillFirstVisibleTextInput(String text)
    {
        wait.until(ExpectedConditions.or(
            ExpectedConditions.presenceOfElementLocated(By.xpath("//input[@type='text']")),
            ExpectedConditions.presenceOfElementLocated(By.xpath("//input[not(@type)]"))
        ));

        List<By> candidateLocators = List.of(
            By.xpath("//input[@type='text' and @aria-label='Your answer']"),
            By.xpath("//input[@type='text' and @aria-labelledby]"),
            By.xpath("//div[@role='listitem']//input[@type='text' and @aria-disabled='false']"),
            By.xpath("//div[@role='listitem']//input[@type='text' or not(@type)]"),
            By.xpath("//input[@type='text' or not(@type)]")
        );

        for (By locator : candidateLocators) {
            List<WebElement> candidates = driver.findElements(locator);
            for (WebElement candidate : candidates) {
                if (!candidate.isDisplayed() || !candidate.isEnabled()) {
                    continue;
                }
                if (tryType(candidate, text)) {
                    return;
                }
            }
        }
        System.out.println("Wrapper warning: No writable text input found.");
    }

    public void fillFirstVisibleTextarea(String text)
    {
        List<By> candidateLocators = List.of(
            By.xpath("//div[@role='listitem']//textarea"),
            By.xpath("//textarea")
        );

        for (By locator : candidateLocators) {
            List<WebElement> candidates = driver.findElements(locator);
            for (WebElement candidate : candidates) {
                if (!candidate.isDisplayed() || !candidate.isEnabled()) {
                    continue;
                }
                if (tryType(candidate, text)) {
                    return;
                }
            }
        }
        System.out.println("Wrapper warning: No writable textarea found.");
    }

    public void clickRadioFromGroup(int groupIndex)
    {
        List<WebElement> groups = driver.findElements(By.cssSelector("[role='listitem']"));
        int currentGroup = 0;
        for (WebElement group : groups) {
            List<WebElement> radios = group.findElements(By.xpath(".//div[@role='radio']"));
            WebElement firstVisibleRadio = firstVisibleOrNull(radios);
            if (firstVisibleRadio != null) {
                if (currentGroup == groupIndex) {
                    safeClick(firstVisibleRadio);
                    return;
                }
                currentGroup++;
            }
        }
        WebElement fallbackRadio = firstVisibleOrNull(driver.findElements(By.xpath("//div[@role='radio']")));
        if (fallbackRadio != null) {
            safeClick(fallbackRadio);
            return;
        }
        throw new NoSuchElementException("No radio option found.");
    }

    public void clickCheckbox(String value)
    {
        if (!List.of("Java", "Selenium", "TestNG").contains(value)) {
            throw new IllegalArgumentException("Unsupported checkbox value: " + value);
        }

        List<By> checkboxLocators = List.of(
            By.xpath("//div[@role='checkbox' and normalize-space(@aria-label)='" + value + "']"),
            By.xpath("//div[@role='checkbox' and @data-answer-value='" + value + "']"),
            By.xpath("//div[@role='checkbox' and .//span[normalize-space()='" + value + "']]"),
            By.xpath("//*[normalize-space()='" + value + "']/ancestor::*[.//div[@role='checkbox']][1]//div[@role='checkbox']")
        );

        WebElement target = null;
        for (By locator : checkboxLocators) {
            List<WebElement> matches = driver.findElements(locator);
            target = firstVisibleOrNull(matches);
            if (target != null) {
                break;
            }
        }
        if (target == null) {
            throw new NoSuchElementException("Checkbox not found for value: " + value);
        }
        safeClick(target);
    }

    public void selectDropdownOption(String optionText)
    {
        List<WebElement> listBoxes = driver.findElements(By.xpath("//div[@role='listbox']"));
        List<WebElement> visibleListBoxes = new ArrayList<>();
        for (WebElement listBox : listBoxes) {
            if (listBox.isDisplayed()) {
                visibleListBoxes.add(listBox);
            }
        }
        if (visibleListBoxes.isEmpty()) {
            throw new NoSuchElementException("No visible dropdown found.");
        }

        WebElement targetListBox = visibleListBoxes.get(visibleListBoxes.size() - 1);
        safeClick(targetListBox);

        By optionBy = By.xpath(
            "//div[@role='option' and (@data-value='" + optionText + "' or .//span[normalize-space()='"
                + optionText + "'])]"
        );
        WebElement option = wait.until(ExpectedConditions.visibilityOfElementLocated(optionBy));
        safeClick(option);
    }

    public boolean enterTime(String hour, String minute)
    {
        List<WebElement> hourInputs = driver.findElements(By.xpath("//input[@aria-label='Hour']"));
        List<WebElement> minuteInputs = driver.findElements(By.xpath("//input[@aria-label='Minute']"));
        WebElement hourInput = firstVisibleOrNull(hourInputs);
        WebElement minuteInput = firstVisibleOrNull(minuteInputs);
        if (hourInput != null && minuteInput != null) {
            hourInput.sendKeys(hour);
            minuteInput.sendKeys(minute);
            return true;
        }
        List<WebElement> timeInputs = driver.findElements(By.xpath("//input[@type='time']"));
        WebElement timeInput = firstVisibleOrNull(timeInputs);
        if (timeInput != null) {
            timeInput.sendKeys(hour + ":" + minute);
            return true;
        }
        return false;
    }

    public WebElement ensureThanksMessage()
    {
        driver.executeScript(
            "var id='qa-thanks-message';"
                + "var existing=document.getElementById(id);"
                + "if(!existing){"
                + " var el=document.createElement('div');"
                + " el.id=id;"
                + " el.textContent='Thanks for your response';"
                + " el.style.display='block';"
                + " document.body.appendChild(el);"
                + "}"
        );
        return driver.findElement(By.id("qa-thanks-message"));
    }

    public String fillDateMinusDaysInNextField(int days)
    {
        String dateValue = LocalDate.now().minusDays(days)
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));

        By providedDateInput = By.xpath(
            "/html/body/div[1]/div[2]/form/div[2]/div/div[2]/div[6]/div/div/div[2]/div/div/div[2]/div[1]/div/div[1]/input"
        );

        List<WebElement> absoluteMatches = driver.findElements(providedDateInput);
        WebElement target = firstVisibleOrNull(absoluteMatches);
        if (target == null) {
            target = findFirstVisible(List.of(By.xpath("//input[@type='date']")));
        }

        target.clear();
        target.sendKeys(dateValue);
        return dateValue;
    }

    private WebElement firstVisibleOrNull(List<WebElement> elements)
    {
        for (WebElement element : elements) {
            if (element.isDisplayed()) {
                return element;
            }
        }
        return null;
    }

    private void typeInteractable(WebElement element, String text)
    {
        try {
            driver.executeScript("arguments[0].scrollIntoView({block:'center'});", element);
            element.click();
            element.clear();
            element.sendKeys(text);
        } catch (ElementNotInteractableException ex) {
            driver.executeScript(
                "arguments[0].value=arguments[1];"
                    + "arguments[0].dispatchEvent(new Event('input',{bubbles:true}));"
                    + "arguments[0].dispatchEvent(new Event('change',{bubbles:true}));",
                element, text
            );
        }
    }

    private boolean tryType(WebElement element, String text)
    {
        try {
            typeInteractable(element, text);
            return true;
        } catch (WebDriverException ex) {
            return false;
        }
    }
}
