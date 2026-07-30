package com.yourpackage.tests;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.safari.SafariDriver;
import org.junit.jupiter.api.*;

import java.time.Duration;

import org.openqa.selenium.support.ui.WebDriverWait;
import org.openqa.selenium.support.ui.ExpectedConditions;

public class LoginTest {
    private WebDriver driver;
    private WebDriverWait wait;

    @BeforeEach
    public void setup() {
        // SafariDriver comes built-in with macOS
        driver = new SafariDriver();
        wait = new WebDriverWait(driver, Duration.ofSeconds(20)); // increased wait time

        driver.get("http://localhost:8080/login"); // your Spring Boot login page

        // Wait until username and password fields are visible
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("username")));
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("password")));
    }

    @Test
    public void testLoginSuccess() {
        try {
            WebElement username = wait.until(ExpectedConditions.elementToBeClickable(By.name("username")));
            username.sendKeys("testuser");

            WebElement password = wait.until(ExpectedConditions.elementToBeClickable(By.name("password")));
            password.sendKeys("test123");

            // Updated locator for Safari
            WebElement loginBtn = wait.until(ExpectedConditions.elementToBeClickable(
                    By.cssSelector("button[type='submit'].btn.btn-success")));
            loginBtn.click();

            // Wait for page to load and check welcome message
            wait.until(ExpectedConditions.visibilityOfElementLocated(By.tagName("body")));
            WebElement welcomeMsg = wait.until(ExpectedConditions.visibilityOfElementLocated(
                    By.xpath("//*[contains(text(),'Welcome back, testuser!')]")));
            Assertions.assertTrue(welcomeMsg.isDisplayed(), "Login success message not displayed!");

        } catch (Exception e) {
            Assertions.fail("Login Success Test Failed: " + e.getMessage());
        }
    }

    @Test
    public void testLoginFailure() {
        try {
            WebElement username = wait.until(ExpectedConditions.elementToBeClickable(By.name("username")));
            username.sendKeys("wronguser");

            WebElement password = wait.until(ExpectedConditions.elementToBeClickable(By.name("password")));
            password.sendKeys("wrongpass");

            // Updated locator for Safari
            WebElement loginBtn = wait.until(ExpectedConditions.elementToBeClickable(
                    By.cssSelector("button[type='submit'].btn.btn-success")));
            loginBtn.click();

            // Wait for error message to appear
            wait.until(ExpectedConditions.visibilityOfElementLocated(By.tagName("body")));
            WebElement errorMsg = wait.until(ExpectedConditions.visibilityOfElementLocated(
                    By.xpath("//*[contains(text(),'Invalid username or password')]")));
            Assertions.assertTrue(errorMsg.isDisplayed(), "Error message not displayed!");

        } catch (Exception e) {
            Assertions.fail("Login Failure Test Failed: " + e.getMessage());
        }
    }

    @AfterEach
    public void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }
}
