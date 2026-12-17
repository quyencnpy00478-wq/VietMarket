package com.vietmarket.e2e;

import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.annotations.*;
import java.time.Duration;
import static org.testng.Assert.*;

public class VietMarketBrowserTest {
    private WebDriver driver;
    private WebDriverWait wait;
    private final String base = System.getProperty("baseUrl", "http://127.0.0.1:8081").replaceAll("/+$", "");

    @BeforeMethod
    public void openBrowser() {
        ChromeOptions options = new ChromeOptions();
        if (Boolean.getBoolean("headless")) options.addArguments("--headless=new");
        options.addArguments("--window-size=1280,900");
        driver = new ChromeDriver(options);
        wait = new WebDriverWait(driver, Duration.ofSeconds(15));
    }

    @Test
    public void customerCanLoginAndOpenProfile() {
        driver.get(base + "/login");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("email"))).sendKeys("customer1@example.com");
        String password = System.getenv("TEST_ACCOUNT_PASSWORD");
        driver.findElement(By.id("password")).sendKeys(password == null || password.isBlank() ? "Test@123456" : password);
        driver.findElement(By.cssSelector("form[action='/login'] button[type='submit']")).click();
        wait.until(ExpectedConditions.not(ExpectedConditions.urlContains("/login")));
        driver.get(base + "/profile");
        wait.until(ExpectedConditions.urlContains("/profile"));
        assertFalse(driver.getCurrentUrl().contains("/login"));
        assertEquals(wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("email"))).getAttribute("value"), "customer1@example.com");
    }

    @Test
    public void customerCanSearchAndOpenSampleProduct() {
        driver.get(base + "/products");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("filter-q"))).sendKeys("iPhone 15");
        driver.findElement(By.cssSelector(".vm-filter form button[type='submit']")).click();
        WebElement product = wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath("//a[contains(@class,'vm-product-name') and contains(.,'iPhone 15')]")));
        product.click();
        wait.until(ExpectedConditions.urlContains("/product/"));
        assertTrue(driver.getPageSource().contains("iPhone 15"));
    }

    @AfterMethod(alwaysRun = true)
    public void closeBrowser() {
        if (driver != null) driver.quit();
    }
}
