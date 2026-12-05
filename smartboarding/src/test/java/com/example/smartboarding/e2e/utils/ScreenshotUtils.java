package com.example.smartboarding.e2e.utils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

public final class ScreenshotUtils {
	private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

	private ScreenshotUtils() {}

	public static Path capture(WebDriver driver, String testName) throws IOException {
		var outputDirectory = Path.of("target", "selenium-screenshots");
		Files.createDirectories(outputDirectory);
		var safeName = testName.replaceAll("[^A-Za-z0-9._-]", "_");
		var outputPath = outputDirectory.resolve(
				safeName + "-" + LocalDateTime.now().format(TIMESTAMP) + ".png");
		Files.write(outputPath, ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES));
		return outputPath;
	}
}
