package com.penstone.qa.pages;

import com.penstone.qa.utils.Ui;
import com.penstone.qa.utils.Waits;
import org.openqa.selenium.WebDriver;

public abstract class BasePage {

    protected final WebDriver driver;
    protected final Waits waits;
    protected final Ui ui;

    protected BasePage(WebDriver driver) {
        this.driver = driver;
        this.waits = new Waits(driver);
        this.ui = new Ui(driver, waits);
    }

    public String title() {
        return driver.getTitle();
    }

    public String currentUrl() {
        return driver.getCurrentUrl();
    }

    public Waits waits() {
        return waits;
    }

    public Ui ui() {
        return ui;
    }
}
