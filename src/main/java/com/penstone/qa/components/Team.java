package com.penstone.qa.components;

import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/** {@code section#team}: the two people behind Penstone, with a "signature" each. */
public class Team extends BaseComponent {

    private static final By MEMBERS = By.cssSelector("[data-signs] > div");

    public record Member(String name, String role) {
    }

    public Team(WebDriver driver) {
        super(driver, By.id("team"));
    }

    public String heading() {
        return text(find(By.id("team-title")));
    }

    public List<Member> members() {
        return findAll(MEMBERS).stream().map(Team::toMember).toList();
    }

    private static Member toMember(WebElement block) {
        List<WebElement> paragraphs = block.findElements(By.tagName("p"));
        return new Member(text(paragraphs.get(0)), text(paragraphs.get(paragraphs.size() - 1)));
    }
}
