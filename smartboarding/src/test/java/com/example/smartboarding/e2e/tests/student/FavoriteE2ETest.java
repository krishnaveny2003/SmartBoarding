package com.example.smartboarding.e2e.tests.student;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.smartboarding.e2e.base.BaseTest;
import com.example.smartboarding.e2e.pages.FavoritesPage;
import com.example.smartboarding.e2e.pages.LoginPage;
import com.example.smartboarding.e2e.pages.PropertyDetailsPage;
import com.example.smartboarding.e2e.utils.TestDataFactory;

class FavoriteE2ETest extends BaseTest {
	private long testStartedAt;

	@BeforeEach
	void recordTestStartTime() {
		testStartedAt = System.currentTimeMillis();
	}

	@AfterEach
	void removeCreatedFavoriteNotification() {
		if (!isSeleniumEnabled()) return;
		runMongo("const property=db.properties.findOne({_id:ObjectId('" + TestDataFactory.propertyId()
				+ "')},{ownerId:1,propertyName:1});"
				+ "const student=db.users.findOne({email:'" + TestDataFactory.studentEmail()
				+ "'},{fullName:1});"
				+ "if(!property||!student)throw new Error('Prepared favorite fixtures are unavailable.');"
				+ "const message=student.fullName+' liked your boarding, '+property.propertyName+'.';"
				+ "db.notifications.deleteMany({userId:property.ownerId,type:'PROPERTY_FAVORITED',"
				+ "message:message,createdAt:{$gte:new Date(" + testStartedAt + ")}});");
	}

	@Test
	void studentCanFavoriteAPropertyAndSeeItInFavorites() {
		new LoginPage(driver).open().signIn(
				TestDataFactory.studentEmail(),
				TestDataFactory.studentPassword(),
				"/student/dashboard");
		var propertyId = TestDataFactory.propertyId();
		var details = new PropertyDetailsPage(driver).open(propertyId);
		var alreadyFavorite = details.isSavedToFavorites();
		try {
			details.saveToFavorites();
			assertTrue(details.isSavedToFavorites());
			assertTrue(new FavoritesPage(driver).open()
					.containsProperty(TestDataFactory.propertyName()));
		} finally {
			if (!alreadyFavorite) {
				new PropertyDetailsPage(driver).open(propertyId).removeFromFavorites();
			}
		}
	}

	private static void runMongo(String javascript) {
		try {
			Process process = new ProcessBuilder(
					"mongosh.exe",
					"mongodb://127.0.0.1:27017/smartboarding_selenium_test",
					"--quiet",
					"--eval",
					javascript)
					.redirectErrorStream(true)
					.redirectOutput(ProcessBuilder.Redirect.DISCARD)
					.start();
			if (process.waitFor() != 0) {
				throw new IllegalStateException("MongoDB favorite-notification cleanup failed.");
			}
		} catch (Exception exception) {
			throw new IllegalStateException("Unable to clean the disposable favorite notification.", exception);
		}
	}
}
