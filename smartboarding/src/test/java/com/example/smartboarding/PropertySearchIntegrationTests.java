package com.example.smartboarding;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.lessThan;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.example.smartboarding.owner.OwnerProfile;
import com.example.smartboarding.owner.OwnerVerificationStatus;
import com.example.smartboarding.property.GenderPreference;
import com.example.smartboarding.property.Property;
import com.example.smartboarding.property.PropertyStatus;
import com.example.smartboarding.storage.SupabaseStorageService;
import com.example.smartboarding.room.BedReservation;
import com.example.smartboarding.room.BedReservationService;
import com.example.smartboarding.room.Room;
import com.example.smartboarding.room.RoomStatus;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserGender;
import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.user.UserStatus;

@SpringBootTest(properties = {
		"app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
		"app.supabase.url=https://storage.example.test",
		"app.supabase.bucket=test-bucket",
		"spring.mongodb.uri=mongodb://127.0.0.1:27017/smartboarding_selenium_test",
		"spring.data.mongodb.auto-index-creation=false"
})
@AutoConfigureMockMvc
class PropertySearchIntegrationTests {
	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private MongoTemplate mongoTemplate;

	@MockitoBean
	private SupabaseStorageService storageService;

	private ObjectId ownerId;
	private ObjectId studentId;
	private String testCity;
	private User owner;
	private Property affordableProperty;
	private Property expensiveProperty;
	private Property hiddenProperty;

	@BeforeEach
	void setUp() {
		when(storageService.publicUrl(anyString())).thenAnswer(invocation ->
				"https://storage.example.test/storage/v1/object/public/test-bucket/"
						+ invocation.getArgument(0, String.class));
		ownerId = new ObjectId();
		testCity = "Search-" + ownerId.toHexString();
		owner = new User();
		owner.setId(ownerId.toHexString());
		owner.setFullName("Search Test Owner");
		owner.setEmail("owner-" + ownerId.toHexString() + "@example.test");
		owner.setPassword("integration-test-hash");
		owner.setPhone("+94771234567");
		owner.setRole(UserRole.OWNER);
		owner.setStatus(UserStatus.ACTIVE);
		owner.setEmailVerified(true);
		owner.setCreatedAt(Instant.now());
		owner.setUpdatedAt(Instant.now());
		mongoTemplate.save(owner);

		var profile = new OwnerProfile();
		profile.setUserId(ownerId);
		profile.setVerificationStatus(OwnerVerificationStatus.APPROVED);
		profile.setCreatedAt(Instant.now());
		profile.setUpdatedAt(Instant.now());
		mongoTemplate.save(profile);

		affordableProperty = property("Affordable House", "18000", PropertyStatus.ACTIVE);
		affordableProperty.setGenderType(GenderPreference.FEMALE);
		expensiveProperty = property("Premium House", "28000", PropertyStatus.ACTIVE);
		expensiveProperty.setGenderType(GenderPreference.MALE);
		expensiveProperty.setLatitude(6.98);
		expensiveProperty.setLongitude(79.92);
		hiddenProperty = property("Hidden House", "10000", PropertyStatus.HIDDEN);
		mongoTemplate.save(affordableProperty);
		mongoTemplate.save(expensiveProperty);
		mongoTemplate.save(hiddenProperty);

		var image = new com.example.smartboarding.property.PropertyImage();
		image.setPropertyId(new ObjectId(affordableProperty.getId()));
		image.setOwnerId(ownerId);
		image.setObjectPath("properties/search-test.jpg");
		image.setOriginalFileName("search-test.jpg");
		image.setContentType("image/jpeg");
		image.setPrimary(true);
		image.setDisplayOrder(0);
		image.setUploadedAt(Instant.now());
		mongoTemplate.save(image);

		var room = new Room();
		room.setPropertyId(new ObjectId(affordableProperty.getId()));
		room.setOwnerId(ownerId);
		room.setRoomNumber("A1");
		room.setType("2-Bed Shared");
		room.setTotalBeds(2);
		room.setPricePerBed(new BigDecimal("300"));
		room.setStatus(RoomStatus.ACTIVE);
		room.setCreatedAt(Instant.now());
		room.setUpdatedAt(Instant.now());
		mongoTemplate.save(room);
	}

	@AfterEach
	void cleanUp() {
		mongoTemplate.remove(Query.query(Criteria.where("ownerId").is(ownerId)), "properties");
		mongoTemplate.remove(Query.query(Criteria.where("ownerId").is(ownerId)), "property_images");
		mongoTemplate.remove(Query.query(Criteria.where("userId").is(ownerId)), "owners");
		mongoTemplate.remove(Query.query(Criteria.where("userId").is(ownerId)), "notifications");
		mongoTemplate.remove(Query.query(Criteria.where("_id").is(ownerId)), "users");
		if (studentId != null) {
			mongoTemplate.remove(Query.query(Criteria.where("userId").is(studentId)), "students");
			mongoTemplate.remove(Query.query(Criteria.where("_id").is(studentId)), "users");
			mongoTemplate.remove(Query.query(Criteria.where("_id").is(studentId)), "student_comparisons");
			mongoTemplate.remove(Query.query(Criteria.where("_id").is(studentId)), "student_favorites");
		}
		if (affordableProperty != null && affordableProperty.getId() != null) {
			mongoTemplate.remove(Query.query(Criteria.where("propertyId")
					.is(new ObjectId(affordableProperty.getId()))), "rooms");
		}
	}

	@Test
	void publicSearchFiltersPaginatesAndNeverReturnsUnpublishedProperties() throws Exception {
		mockMvc.perform(get("/properties/search")
						.param("city", testCity)
						.param("page", "0")
						.param("size", "1")
						.param("sortBy", "price-asc"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.content.length()").value(1))
				.andExpect(jsonPath("$.data.content[0].name").value("Affordable House"))
				.andExpect(jsonPath("$.data.totalElements").value(2))
				.andExpect(jsonPath("$.data.totalPages").value(2))
				.andExpect(jsonPath("$.data.first").value(true))
				.andExpect(jsonPath("$.data.last").value(false));

		mockMvc.perform(get("/properties/search")
						.param("city", testCity)
						.param("page", "1")
						.param("size", "1")
						.param("sortBy", "price-asc"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.content[0].name").value("Premium House"));

		mockMvc.perform(get("/properties/search")
						.param("minPrice", "20000")
						.param("city", testCity))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(1))
				.andExpect(jsonPath("$.data.content[0].name").value("Premium House"));
	}

	@Test
	void availableBedFilterUsesRoomInventory() throws Exception {
		mockMvc.perform(get("/properties/search")
						.param("minAvailableBeds", "2")
						.param("city", testCity))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(1))
				.andExpect(jsonPath("$.data.content[0].name").value("Affordable House"));

		mockMvc.perform(get("/properties/search")
						.param("minAvailableBeds", "3")
						.param("city", testCity))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(0));
	}

	@Test
	void perBedBudgetSearchReturnsRoomsWithActualAvailableBeds() throws Exception {
		var room = mongoTemplate.findOne(
				Query.query(Criteria.where("propertyId").is(new ObjectId(affordableProperty.getId()))),
				Room.class);
		assertNotNull(room);
		var reservation = new BedReservation();
		reservation.setBedId(BedReservationService.bedId(room.getId(), 1));
		reservation.setBookingId("synthetic-budget-search-booking");
		room.setBedReservations(List.of(reservation));
		mongoTemplate.save(room);

		mockMvc.perform(get("/properties/search")
						.param("city", testCity)
						.param("maxPricePerBed", "300"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(1))
				.andExpect(jsonPath("$.data.content[0].rooms[0].pricePerBed").value(300))
				.andExpect(jsonPath("$.data.content[0].rooms[0].availableBeds").value(1))
				.andExpect(jsonPath("$.data.content[0].rooms[0].beds[0].available").value(false))
				.andExpect(jsonPath("$.data.content[0].rooms[0].beds[1].available").value(true));

		mockMvc.perform(get("/properties/search")
						.param("city", testCity)
						.param("maxPricePerBed", "299"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(0));

		mockMvc.perform(get("/properties/search")
						.param("city", testCity)
						.param("sortBy", "price-per-bed-asc"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(1))
				.andExpect(jsonPath("$.data.content[0].rooms[0].pricePerBed").value(300));
	}

	@Test
	void combinesLocationPropertyRoomGenderPriceAndAvailableBedFilters() throws Exception {
		var student = createStudent(UserGender.FEMALE);

		mockMvc.perform(get("/properties/search").with(user(new UserPrincipal(student)))
				.param("location", testCity)
				.param("gender", "Female/Girls")
				.param("propertyType", "BOARDING_HOUSE")
				.param("roomType", "2-bed shared")
				.param("minPrice", "15000")
				.param("maxPrice", "20000")
				.param("minAvailableBeds", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(1))
				.andExpect(jsonPath("$.data.content[0].name").value("Affordable House"));
	}

	@Test
	void maleAndFemaleStudentsCanDiscoverBothVerifiedGenderCategories() throws Exception {
		var femaleStudent = createStudent(UserGender.FEMALE);

		mockMvc.perform(get("/properties/search").with(user(new UserPrincipal(femaleStudent)))
						.param("city", testCity))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(2))
				.andExpect(jsonPath("$.data.content[0].name").value("Affordable House"))
				.andExpect(jsonPath("$.data.content[1].name").value("Premium House"));

		mockMvc.perform(get("/properties/search")
						.with(user(new UserPrincipal(femaleStudent)))
						.param("city", testCity)
						.param("gender", "Male/Boys"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(1))
				.andExpect(jsonPath("$.data.content[0].name").value("Premium House"));

		mongoTemplate.remove(Query.query(Criteria.where("_id").is(studentId)), "users");
		mongoTemplate.remove(Query.query(Criteria.where("userId").is(studentId)), "students");
		var maleStudent = createStudent(UserGender.MALE);
		mockMvc.perform(get("/properties/search").with(user(new UserPrincipal(maleStudent)))
						.param("city", testCity))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(2))
				.andExpect(jsonPath("$.data.content[0].name").value("Affordable House"))
				.andExpect(jsonPath("$.data.content[1].name").value("Premium House"));
	}

	@Test
	void missingStudentGenderCanStillBrowseAllGenderCategories() throws Exception {
		var student = createStudent(null);

		mockMvc.perform(get("/properties/search").with(user(new UserPrincipal(student)))
						.param("city", testCity))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(2))
				.andExpect(jsonPath("$.data.content[0].name").value("Affordable House"))
				.andExpect(jsonPath("$.data.content[1].name").value("Premium House"));
	}

	@Test
	void studentDashboardSearchAndDetailsRequireApprovedOwnerAndActiveProperty() throws Exception {
		var student = createStudent(UserGender.FEMALE);
		var principal = user(new UserPrincipal(student));
		mongoTemplate.remove(
				Query.query(Criteria.where("propertyId").is(new ObjectId(affordableProperty.getId()))),
				"property_images");
		mockMvc.perform(get("/student/dashboard").with(principal))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.recommendedProperties[*].name")
						.value(hasItems("Affordable House", "Premium House")));

		for (var verificationStatus : List.of(
				OwnerVerificationStatus.PENDING, OwnerVerificationStatus.REJECTED)) {
			mongoTemplate.updateFirst(
					Query.query(Criteria.where("userId").is(ownerId)),
					new Update().set("verificationStatus", verificationStatus),
					"owners");

			mockMvc.perform(get("/student/dashboard").with(principal))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.data.recommendedProperties[*].name")
							.value(not(hasItems("Affordable House", "Premium House"))));
			mockMvc.perform(get("/properties/search").with(principal).param("city", testCity))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.data.totalElements").value(0));
			mockMvc.perform(get("/properties").with(principal).param("city", testCity))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.data").isEmpty());
			mockMvc.perform(get("/properties/{id}", affordableProperty.getId()).with(principal))
					.andExpect(status().isNotFound());
		}

		mongoTemplate.updateFirst(
				Query.query(Criteria.where("userId").is(ownerId)),
				new Update().set("verificationStatus", OwnerVerificationStatus.APPROVED),
				"owners");
		mongoTemplate.updateFirst(
				Query.query(Criteria.where("_id").is(new ObjectId(affordableProperty.getId()))),
				new Update().set("status", PropertyStatus.HIDDEN),
				"properties");

		mockMvc.perform(get("/student/dashboard").with(principal))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.recommendedProperties[*].name").value(hasItems("Premium House")))
				.andExpect(jsonPath("$.data.recommendedProperties[*].name")
						.value(not(hasItems("Affordable House"))));
		mockMvc.perform(get("/properties/search").with(principal).param("city", testCity))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(1))
				.andExpect(jsonPath("$.data.content[0].name").value("Premium House"));
		mockMvc.perform(get("/properties").with(principal).param("city", testCity))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(1))
				.andExpect(jsonPath("$.data[0].name").value("Premium House"));
		mockMvc.perform(get("/properties/{id}", affordableProperty.getId()).with(principal))
				.andExpect(status().isNotFound());
	}

	@Test
	void searchCoordinatesCalculateAndFilterStraightLineDistance() throws Exception {
		mockMvc.perform(get("/properties/search")
						.param("latitude", "6.9744")
						.param("longitude", "79.9161")
						.param("city", testCity)
						.param("maxDistance", "0.2")
						.param("sortBy", "distance-asc"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(1))
				.andExpect(jsonPath("$.data.content[0].name").value("Affordable House"))
				.andExpect(jsonPath("$.data.content[0].latitude").value(6.9744))
				.andExpect(jsonPath("$.data.content[0].longitude").value(79.9161))
				.andExpect(jsonPath("$.data.content[0].searchDistanceKm").value(lessThan(0.01)));

		mockMvc.perform(get("/properties/search")
						.param("latitude", "6.9744")
						.param("longitude", "79.9161")
						.param("city", testCity)
						.param("sortBy", "distance-asc")
						.param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.content[0].name").value("Affordable House"))
				.andExpect(jsonPath("$.data.content[1].name").value("Premium House"))
				.andExpect(jsonPath("$.data.content[0].searchDistanceKm").value(lessThan(0.01)))
				.andExpect(jsonPath("$.data.content[1].searchDistanceKm").value(org.hamcrest.Matchers.greaterThan(0.5)));
	}

	@Test
	void rejectsIncompleteAndOutOfRangeSearchCoordinates() throws Exception {
		mockMvc.perform(get("/properties/search").param("latitude", "6.9"))
				.andExpect(status().isBadRequest());

		mockMvc.perform(get("/properties/search")
						.param("latitude", "91")
						.param("longitude", "79.9"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void publicPropertyDetailsIncludeOnlyApprovedPublicInformation() throws Exception {
		mockMvc.perform(get("/properties/{id}", affordableProperty.getId()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.name").value("Affordable House"))
				.andExpect(jsonPath("$.data.propertyType").value("BOARDING_HOUSE"))
				.andExpect(jsonPath("$.data.ownerName").value("Search Test Owner"))
				.andExpect(jsonPath("$.data.ownerPhone").value(org.hamcrest.Matchers.nullValue()))
				.andExpect(jsonPath("$.data.status").value("Active"))
				.andExpect(jsonPath("$.data.verificationStatus").value("APPROVED"))
				.andExpect(jsonPath("$.data.images[0]").value(
						"https://storage.example.test/storage/v1/object/public/test-bucket/properties/search-test.jpg"))
				.andExpect(jsonPath("$.data.rooms[0].availableBeds").value(2))
				.andExpect(jsonPath("$.data.password").doesNotExist())
				.andExpect(jsonPath("$.data.nicNumber").doesNotExist());

		mockMvc.perform(get("/properties/{id}", hiddenProperty.getId()))
				.andExpect(status().isNotFound());
	}

	@Test
	void studentComparisonPersistsUniquePublicPropertiesAndSupportsRemovalAndClear() throws Exception {
		var student = createStudent(UserGender.FEMALE);
		var principal = user(new UserPrincipal(student));
		var requestBody = """
				{"propertyId":"%s"}
				""".formatted(affordableProperty.getId());

		mockMvc.perform(post("/comparison").with(principal)
						.contentType(MediaType.APPLICATION_JSON)
						.content(requestBody))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.length()").value(1))
				.andExpect(jsonPath("$.data[0].id").value(affordableProperty.getId()));

		mockMvc.perform(post("/comparison").with(principal)
						.contentType(MediaType.APPLICATION_JSON)
						.content(requestBody))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.length()").value(1));

		mockMvc.perform(get("/comparison").with(principal))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[0].name").value("Affordable House"));

		mockMvc.perform(delete("/comparison/{propertyId}", affordableProperty.getId()).with(principal))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data").isEmpty());

		mockMvc.perform(post("/comparison").with(principal)
						.contentType(MediaType.APPLICATION_JSON)
						.content(requestBody))
				.andExpect(status().isCreated());

		mockMvc.perform(delete("/comparison").with(principal))
				.andExpect(status().isOk());
		mockMvc.perform(get("/comparison").with(principal))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data").isEmpty());

		mockMvc.perform(post("/comparison").with(principal)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"propertyId":"%s"}
								""".formatted(hiddenProperty.getId())))
				.andExpect(status().isNotFound());
	}

	@Test
	void studentComparisonIsLimitedToFourProperties() throws Exception {
		var student = createStudent(UserGender.FEMALE);
		var principal = user(new UserPrincipal(student));
		var candidates = new java.util.ArrayList<Property>();
		candidates.add(affordableProperty);
		candidates.add(expensiveProperty);
		for (var index = 0; index < 3; index++) {
			var extraProperty = property("Extra House " + index, "31000", PropertyStatus.ACTIVE);
			mongoTemplate.save(extraProperty);
			candidates.add(extraProperty);
		}

		for (var index = 0; index < 4; index++) {
			mockMvc.perform(post("/comparison").with(principal)
							.contentType(MediaType.APPLICATION_JSON)
							.content("""
									{"propertyId":"%s"}
									""".formatted(candidates.get(index).getId())))
					.andExpect(status().isCreated());
		}

		mockMvc.perform(post("/comparison").with(principal)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"propertyId":"%s"}
								""".formatted(candidates.get(4).getId())))
				.andExpect(status().isBadRequest());
	}

	@Test
	void studentFavoritesPersistUniquePublicPropertiesAndRemoveUnavailableOnes() throws Exception {
		var student = createStudent(UserGender.FEMALE);
		var principal = user(new UserPrincipal(student));
		var ownerPrincipal = user(new UserPrincipal(owner));
		var requestBody = """
				{"propertyId":"%s"}
				""".formatted(affordableProperty.getId());

		mockMvc.perform(get("/favorites"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(post("/favorites").with(principal)
						.contentType(MediaType.APPLICATION_JSON)
						.content(requestBody))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.length()").value(1))
				.andExpect(jsonPath("$.data[0]").value(affordableProperty.getId()));

		mockMvc.perform(get("/notifications").with(ownerPrincipal))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(1))
				.andExpect(jsonPath("$.data[0].type").value("PROPERTY_FAVORITED"))
				.andExpect(jsonPath("$.data[0].message")
						.value("Search Test Student liked your boarding, Affordable House."))
				.andExpect(jsonPath("$.data[0].link").value("/owner/properties"));

		mockMvc.perform(post("/favorites").with(principal)
						.contentType(MediaType.APPLICATION_JSON)
						.content(requestBody))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.length()").value(1));

		mockMvc.perform(get("/notifications").with(ownerPrincipal))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(1));

		mockMvc.perform(get("/favorites").with(principal))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[0]").value(affordableProperty.getId()));

		mockMvc.perform(get("/favorites/properties").with(principal))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[0].name").value("Affordable House"))
				.andExpect(jsonPath("$.data[0].ownerPhone").value(org.hamcrest.Matchers.nullValue()));

		mockMvc.perform(delete("/favorites/{propertyId}", affordableProperty.getId()).with(principal))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data").isEmpty());

		mockMvc.perform(post("/favorites").with(principal)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"propertyId":"%s"}
								""".formatted(hiddenProperty.getId())))
				.andExpect(status().isNotFound());
	}

	private User createStudent(UserGender gender) {
		studentId = new ObjectId();
		var student = new User();
		student.setId(studentId.toHexString());
		student.setFullName("Search Test Student");
		student.setEmail("student-" + studentId.toHexString() + "@example.test");
		student.setPassword("integration-test-hash");
		student.setPhone("+94770000000");
		student.setRole(UserRole.STUDENT);
		student.setGender(gender);
		student.setStatus(UserStatus.ACTIVE);
		student.setEmailVerified(true);
		student.setCreatedAt(Instant.now());
		student.setUpdatedAt(Instant.now());
		mongoTemplate.save(student);

		var profile = new com.example.smartboarding.student.StudentProfile();
		profile.setUserId(studentId);
		profile.setGender(gender);
		profile.setCreatedAt(Instant.now());
		mongoTemplate.save(profile);
		return student;
	}

	private Property property(String name, String rent, PropertyStatus status) {
		var property = new Property();
		property.setOwnerId(ownerId);
		property.setPropertyName(name);
		property.setPropertyType("BOARDING_HOUSE");
		property.setDescription("Student accommodation for search tests.");
		property.setAddress("Test Road");
		property.setCity(testCity);
		property.setNearestUniversity("Test University");
		property.setGenderType(GenderPreference.MIXED);
		property.setMonthlyRent(new BigDecimal(rent));
		property.setDepositAmount(new BigDecimal("10000"));
		property.setDistanceKm(1.0);
		property.setLatitude(6.9744);
		property.setLongitude(79.9161);
		property.setStatus(status);
		property.setCreatedAt(Instant.now());
		property.setUpdatedAt(Instant.now());
		return property;
	}
}
