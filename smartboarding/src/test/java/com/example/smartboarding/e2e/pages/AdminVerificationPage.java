package com.example.smartboarding.e2e.pages;

import java.time.Duration;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

public class AdminVerificationPage extends BasePage {
	public AdminVerificationPage(WebDriver driver) {
		super(driver);
	}

	public AdminVerificationPage open() {
		openRoute("/admin/verification");
		visible(By.tagName("h1"));
		return this;
	}

	public boolean containsDisposableOwner() {
		return bodyText().contains("E2E Moderation Pending Owner");
	}

	public boolean showsStatusForOwner(String ownerName, String status) {
		return driver.findElements(By.xpath("//tr[contains(., '" + ownerName + "')]")).stream()
				.anyMatch(row -> row.getText().contains(status));
	}

	public boolean canInspectDisposableEvidence() {
		driver.findElement(By.xpath("//button[contains(., 'Inspect & Decide')]")).click();
		return new WebDriverWait(driver, Duration.ofSeconds(10)).until(d -> {
			var images = d.findElements(By.cssSelector("img[alt='Bill evidence']"));
			return !images.isEmpty()
					&& Boolean.TRUE.equals(((JavascriptExecutor) d).executeScript(
							"return arguments[0].complete && arguments[0].naturalWidth > 0", images.get(0)));
		});
	}
}
