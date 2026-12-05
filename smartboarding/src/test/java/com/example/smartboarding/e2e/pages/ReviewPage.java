package com.example.smartboarding.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class ReviewPage extends BasePage {
	private static final By REVIEWS_TAB = By.xpath(
			"//button[.//span[starts-with(normalize-space(), 'My Verified Reviews')]]");

	public ReviewPage(WebDriver driver) {
		super(driver);
	}

	public ReviewPage open() {
		openRoute("/student/reviews-complaints");
		visible(REVIEWS_TAB);
		return this;
	}

	public void showReviews() {
		click(REVIEWS_TAB);
	}

	public void submitReview(String ratingTitle, String comment) {
		click(By.xpath("//button[normalize-space()='Write Review']"));
		visible(By.xpath("//*[normalize-space()='Submit Verified Review']"));
		fill(By.cssSelector("input[placeholder^='e.g. Great study environment']"), ratingTitle);
		fill(By.cssSelector("textarea[placeholder^='Mention Wi-Fi']"), comment);
		click(By.xpath("//button[normalize-space()='Publish Review']"));
	}
}
