package com.sentinelx.automation.pages;

import java.util.List;
import org.openqa.selenium.WebDriver;

public class InvestigationPage extends BasePage {
    public InvestigationPage(WebDriver driver) {
        super(driver);
    }

    public InvestigationPage open(String reference) {
        navigate("/investigations/" + reference);
        waits.visible(testId("inv-status"));
        return this;
    }

    public void awaitStatus(String status) {
        waits.until(d -> status.equals(d.findElement(testId("inv-status")).getAttribute("data-value")));
    }

    public void addNote(String note) {
        type("note-input", note);
        click("add-note");
        waits.until(d -> d.findElements(testId("timeline-event")).stream().anyMatch(e -> e.getText().contains(note)));
    }

    public void setPriority(String priority) {
        select("priority-select", priority);
        waits.until(d -> priority.equals(d.findElement(testId("inv-priority")).getAttribute("data-value")));
    }

    public void assign(String username) {
        waits.until(d -> d.findElements(testId("assignee-select")).stream()
                .anyMatch(s -> s.getText().contains(username)));
        select("assignee-select", username);
        click("assign-btn");
        waits.until(d -> username.equals(d.findElement(testId("inv-assignee")).getText()));
    }

    public void moveTo(String status, String comment) {
        type("status-comment", comment);
        click("status-btn-" + status);
        awaitStatus(status);
    }

    public boolean offers(String status) {
        waits.visible(testId("inv-status"));
        return isPresent("status-btn-" + status);
    }

    public List<String> timelineTypes() {
        return all("timeline-event").stream().map(e -> e.getAttribute("data-type")).toList();
    }
}
