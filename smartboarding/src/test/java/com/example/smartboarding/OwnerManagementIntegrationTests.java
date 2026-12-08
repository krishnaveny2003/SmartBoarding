package com.example.smartboarding;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import java.time.Instant;
import java.util.Date;

import org.bson.Document;
import org.bson.types.Decimal128;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.example.smartboarding.owner.OwnerProfile;
import com.example.smartboarding.owner.OwnerVerificationStatus;
import com.example.smartboarding.room.Room;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.storage.SupabaseStorageService;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.user.UserStatus;
import com.example.smartboarding.verification.VerificationRequest;
import com.example.smartboarding.verification.VerificationRequestStatus;

@SpringBootTest(properties = {
		"app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
		"spring.mongodb.uri=mongodb://127.0.0.1:27017/smartboarding_selenium_test",
		"spring.data.mongodb.auto-index-creation=false"
})
@AutoConfigureMockMvc
class OwnerManagementIntegrationTests {
	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private MongoTemplate mongoTemplate;

	@MockitoBean
	private SupabaseStorageService storageService;

	private User owner;
	private UserPrincipal ownerPrincipal;
	private ObjectId ownerObjectId;
	private String propertyId;
	private String roomId;

	@BeforeEach
	void setUp() {
		ownerObjectId = new ObjectId();
		owner = new User();
		owner.setId(ownerObjectId.toHexString());
		owner.setFullName("Integration Owner");
		owner.setEmail("owner-" + ownerObjectId.toHexString() + "@example.test");
		owner.setPassword("integration-test-hash");
		owner.setRole(UserRole.OWNER);
		owner.setStatus(UserStatus.ACTIVE);
		owner.setEmailVerified(true);
		owner.setCreatedAt(Instant.now());
		owner.setUpdatedAt(Instant.now());
		mongoTemplate.save(owner);
		ownerPrincipal = new UserPrincipal(owner);

		var profile = new OwnerProfile();
		profile.setUserId(ownerObjectId);
		profile.setVerificationStatus(OwnerVerificationStatus.APPROVED);
		profile.setCreatedAt(Instant.now());
		profile.setUpdatedAt(Instant.now());
		mongoTemplate.save(profile);
	}

	@AfterEach
	void cleanUp() {
		if (roomId != null) {
			var roomObjectId = new ObjectId(roomId);
			mongoTemplate.remove(Query.query(Criteria.where("roomId").is(roomObjectId)), "bookings");
		}
		mongoTemplate.remove(Query.query(Criteria.where("ownerId").is(ownerObjectId)), "rooms");
		mongoTemplate.remove(Query.query(Criteria.where("ownerId").is(ownerObjectId)), "properties");
		mongoTemplate.remove(Query.query(Criteria.where("ownerId").is(ownerObjectId)), "verification_requests");
		mongoTemplate.remove(Query.query(Criteria.where("userId").is(ownerObjectId)), "owners");
		mongoTemplate.remove(Query.query(Criteria.where("_id").is(ownerObjectId)), "users");
	}

	@Test
	void ownerProfileAndVerificationReadsAreScopedToAuthenticatedOwner() throws Exception {
		var verification = new VerificationRequest();
		verification.setOwnerId(ownerObjectId);
		verification.setElectricityBillNumber("TEST-ACCOUNT");
		verification.setElectricityBillImageUrl("test-file-reference");
		verification.setSubmittedAddress("Test owner address");
		verification.setStatus(VerificationRequestStatus.PENDING);
		verification.setSubmittedAt(Instant.now());
		mongoTemplate.save(verification);

		mockMvc.perform(get("/owner/profile").with(user(ownerPrincipal)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.user.id").value(ownerObjectId.toHexString()))
				.andExpect(jsonPath("$.data.user.email").value(owner.getEmail()))
				.andExpect(jsonPath("$.data.user.password").doesNotExist());

		mockMvc.perform(put("/owner/registration-property")
						.with(user(ownerPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Changed Lodge","propertyType":"ANNEX","accommodationGender":"Girls",
								 "address":"Changed Address","latitude":7.0,"longitude":80.0}
								"""))
				.andExpect(status().isNotFound());

		mockMvc.perform(get("/verification/owner/{ownerId}", ownerObjectId.toHexString())
						.with(user(ownerPrincipal)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.ownerId").value(ownerObjectId.toHexString()))
				.andExpect(jsonPath("$.data.status").value("Pending"));

		mockMvc.perform(get("/verification/owner/{ownerId}", new ObjectId().toHexString())
						.with(user(ownerPrincipal)))
				.andExpect(status().isForbidden());
	}

	@Test
	void ownerPropertyRoomBookingAndDashboardFlowUsesPersistedDataAndOwnerIdentity() throws Exception {
		var createProperty = mockMvc.perform(post("/properties")
						.with(user(ownerPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Integration Lodge",
								  "description": "A test boarding property.",
								  "address": "10 Test Road",
								  "city": "Colombo",
								  "nearestUniversity": "Test University",
								  "propertyType": "BOARDING_HOUSE",
								  "genderCategory": "Male/Boys",
								  "monthlyPrice": 36000,
								  "depositAmount": 12000,
								  "distanceKm": 1.5,
								  "latitude": 6.9744,
								  "longitude": 79.9161,
								  "area": "Dalugama",
								  "buildingNumber": "10",
								  "streetName": "Test Road",
								  "amenities": ["High-Speed Wi-Fi"]
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.status").value("Hidden"))
				.andReturn();
		propertyId = responseId(createProperty);
		approvePropertyForOwnerActivation();

		mockMvc.perform(put("/properties/{id}", propertyId)
						.with(user(ownerPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Changed Lodge\",\"address\":\"Changed Address\"}"))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/properties")
						.with(user(ownerPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Second Lodge",
								  "description": "A second test boarding property.",
								  "address": "11 Test Road",
								  "city": "Colombo",
								  "nearestUniversity": "Test University",
								  "propertyType": "ANNEX",
								  "genderCategory": "Male/Boys",
								  "monthlyPrice": 36000,
								  "depositAmount": 12000,
								  "latitude": 6.9744,
								  "longitude": 79.9161,
								  "area": "Dalugama",
								  "buildingNumber": "10",
								  "streetName": "Photo Road"
								}
								"""))
				.andExpect(status().isConflict());

		mockMvc.perform(patch("/properties/{id}/activate", propertyId).with(user(ownerPrincipal)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("Active"));

		var createRoom = mockMvc.perform(post("/properties/{propertyId}/rooms", propertyId)
						.with(user(ownerPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "roomNumber": "A1",
								  "type": "Shared",
								  "totalBeds": 3,
								  "pricePerBed": 12000,
								  "hasAttachedBath": false,
								  "genderRestriction": "Male/Boys",
								  "facilities": ["Study Desk"],
								  "description": "Integration test room",
								  "floorNumber": 1
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.totalBeds").value(3))
				.andReturn();
		roomId = responseId(createRoom);

		mockMvc.perform(get("/properties").param("amenities", "High-Speed Wi-Fi"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[0].amenities[0]").value("High-Speed Wi-Fi"))
				.andExpect(jsonPath("$.data[0].rooms[0].roomNumber").value("A1"));

		saveBooking("PENDING");
		saveBooking("APPROVED");

		mockMvc.perform(get("/rooms/{roomId}", roomId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.occupiedBeds").value(2))
				.andExpect(jsonPath("$.data.availableBeds").value(1));

		mockMvc.perform(put("/rooms/{roomId}", roomId)
						.with(user(ownerPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"totalBeds\":1}"))
				.andExpect(status().isConflict());

		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
						.delete("/rooms/{roomId}", roomId).with(user(ownerPrincipal)))
				.andExpect(status().isConflict());

		mockMvc.perform(get("/owner/dashboard").with(user(ownerPrincipal)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.totalProperties").value(1))
				.andExpect(jsonPath("$.data.activeProperties").value(1))
				.andExpect(jsonPath("$.data.totalRooms").value(1))
				.andExpect(jsonPath("$.data.totalBeds").value(3))
				.andExpect(jsonPath("$.data.occupiedBeds").value(2))
				.andExpect(jsonPath("$.data.availableBeds").value(1))
				.andExpect(jsonPath("$.data.properties[0].name").value("Integration Lodge"))
				.andExpect(jsonPath("$.data.properties[0].propertyType").value("BOARDING_HOUSE"))
				.andExpect(jsonPath("$.data.properties[0].rooms[0].totalBeds").value(3))
				.andExpect(jsonPath("$.data.properties[0].rooms[0].availableBeds").value(1))
				.andExpect(jsonPath("$.data.registrationProperty.name").value("Integration Lodge"))
				.andExpect(jsonPath("$.data.registrationProperty.description").value("A test boarding property."))
				.andExpect(jsonPath("$.data.registrationProperty.city").value("Kelaniya"))
				.andExpect(jsonPath("$.data.registrationProperty.nearestUniversity").value("Test University"))
				.andExpect(jsonPath("$.data.registrationProperty.monthlyPrice").value(36000))
				.andExpect(jsonPath("$.data.registrationProperty.depositAmount").value(12000))
				.andExpect(jsonPath("$.data.registrationProperty.genderCategory").value("Male/Boys"))
				.andExpect(jsonPath("$.data.registrationProperty.amenities[0]").value("High-Speed Wi-Fi"))
				.andExpect(jsonPath("$.data.ownerVerificationStatus").value("APPROVED"))
				.andExpect(jsonPath("$.data.pendingPropertyVerification").doesNotExist())
				.andExpect(jsonPath("$.data.propertyVerificationTracked").value(false));
	}

	@Test
	void roomPhotosRemainScopedToTheirRoomAndRequireTheOwningOwner() throws Exception {
		when(storageService.validateImage(any(byte[].class), anyString())).thenReturn("image/png");
		when(storageService.publicUrl(anyString())).thenAnswer(invocation ->
				"https://storage.example.test/" + invocation.getArgument(0, String.class));
		when(storageService.upload(anyString(), any(byte[].class), anyString()))
				.thenAnswer(invocation -> invocation.getArgument(0, String.class));

		var createProperty = mockMvc.perform(post("/properties")
						.with(user(ownerPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Room Photo Lodge",
								  "description": "A test boarding property.",
								  "address": "10 Photo Road",
								  "city": "Colombo",
								  "nearestUniversity": "Test University",
								  "propertyType": "BOARDING_HOUSE",
								  "genderCategory": "Male/Boys",
								  "monthlyPrice": 36000,
								  "depositAmount": 12000,
								  "latitude": 6.9744,
								  "longitude": 79.9161,
								  "area": "Dalugama",
								  "buildingNumber": "10",
								  "streetName": "Photo Road"
								}
								"""))
				.andExpect(status().isCreated())
				.andReturn();
		propertyId = responseId(createProperty);
		approvePropertyForOwnerActivation();
		mockMvc.perform(patch("/properties/{id}/activate", propertyId).with(user(ownerPrincipal)))
				.andExpect(status().isOk());

		roomId = createRoom("101");
		var secondRoomId = createRoom("102");
		uploadPhotos(roomId, "101-1.png", "101-2.png", "101-3.png")
				.andExpect(jsonPath("$.data.length()").value(3))
				.andExpect(jsonPath("$.data[0].roomId").value(roomId))
				.andExpect(jsonPath("$.data[0].propertyId").value(propertyId));
		uploadPhotos(secondRoomId, "102-1.png", "102-2.png")
				.andExpect(jsonPath("$.data.length()").value(2))
				.andExpect(jsonPath("$.data[0].roomId").value(secondRoomId));

		var anotherOwner = new User();
		anotherOwner.setId(new ObjectId().toHexString());
		anotherOwner.setRole(UserRole.OWNER);
		mockMvc.perform(multipart("/rooms/{roomId}/images", roomId)
						.file(photo("unauthorized.png"))
						.with(user(new UserPrincipal(anotherOwner))))
				.andExpect(status().isNotFound());

		var savedRoom = mongoTemplate.findById(roomId, Room.class);
		var deletedImage = savedRoom.getImages().get(0);
		mockMvc.perform(delete("/rooms/{roomId}/images/{imageId}", roomId, deletedImage.getImageId())
						.with(user(ownerPrincipal)))
				.andExpect(status().isNoContent());
		verify(storageService).delete(deletedImage.getStoragePath());

		mockMvc.perform(get("/properties/{propertyId}/rooms", propertyId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[0].roomNumber").value("101"))
				.andExpect(jsonPath("$.data[0].images.length()").value(2))
				.andExpect(jsonPath("$.data[0].images[0].roomId").value(roomId))
				.andExpect(jsonPath("$.data[1].roomNumber").value("102"))
				.andExpect(jsonPath("$.data[1].images.length()").value(2))
				.andExpect(jsonPath("$.data[1].images[0].roomId").value(secondRoomId));
		mockMvc.perform(get("/properties/{propertyId}", propertyId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.rooms[0].images.length()").value(2))
				.andExpect(jsonPath("$.data.rooms[1].images.length()").value(2));
	}

	private void approvePropertyForOwnerActivation() {
		mongoTemplate.updateFirst(
				Query.query(Criteria.where("_id").is(new ObjectId(propertyId))),
				new Update().set("moderationStatus", "APPROVED"),
				"properties");
	}

	private String createRoom(String roomNumber) throws Exception {
		var result = mockMvc.perform(post("/properties/{propertyId}/rooms", propertyId)
						.with(user(ownerPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "roomNumber": "%s",
								  "type": "Single",
								  "totalBeds": 1,
								  "pricePerBed": 12000,
								  "hasAttachedBath": false
								}
								""".formatted(roomNumber)))
				.andExpect(status().isCreated())
				.andReturn();
		return responseId(result);
	}

	private org.springframework.test.web.servlet.ResultActions uploadPhotos(
			String targetRoomId,
			String... filenames) throws Exception {
		var request = multipart("/rooms/{roomId}/images", targetRoomId).with(user(ownerPrincipal));
		for (var filename : filenames) {
			request.file(photo(filename));
		}
		return mockMvc.perform(request).andExpect(status().isCreated());
	}

	private static MockMultipartFile photo(String filename) {
		return new MockMultipartFile("files", filename, "image/png", new byte[] {1, 2, 3});
	}

	private void saveBooking(String bookingStatus) {
		var now = Date.from(Instant.now());
		var booking = new Document("studentId", new ObjectId())
				.append("propertyId", new ObjectId(propertyId))
				.append("ownerId", ownerObjectId)
				.append("roomId", new ObjectId(roomId))
				.append("bookingDate", now)
				.append("moveInDate", now)
				.append("moveOutDate", now)
				.append("monthlyRent", new Decimal128(12000))
				.append("depositAmount", new Decimal128(12000))
				.append("status", bookingStatus)
				.append("createdAt", now)
				.append("updatedAt", now);
		mongoTemplate.getCollection("bookings").insertOne(booking);
	}

	private static String responseId(MvcResult result) throws Exception {
		return Document.parse(result.getResponse().getContentAsString())
				.get("data", Document.class)
				.getString("id");
	}
}
