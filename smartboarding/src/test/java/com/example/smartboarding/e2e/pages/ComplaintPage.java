package com.example.smartboarding.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class ComplaintPage extends BasePage {
	private static final By COMPLAINTS_TAB = By.xpath(
			"//button[.//span[starts-with(normalize-space(), 'My Complaints & Reports')]]");

	public ComplaintPage(WebDriver driver) {
		super(driver);
	}

	public ComplaintPage open() {
		openRoute("/student/reviews-complaints");
		visible(COMPLAINTS_TAB);
		return this;
	}

	public void showComplaints() {
		click(COMPLAINTS_TAB);
	}

	public void submitComplaint(String title, String description) {
		click(By.xpath("//button[normalize-space()='File a Complaint']"));
		visible(By.xpath("//*[normalize-space()='Submit Grievance / Complaint']"));
		fill(By.cssSelector("input[placeholder^='e.g. Low water pressure']"), title);
		fill(By.cssSelector("textarea[placeholder^='Provide exact dates']"), description);
		click(By.xpath("//button[normalize-space()='Submit Complaint']"));
	}
}
