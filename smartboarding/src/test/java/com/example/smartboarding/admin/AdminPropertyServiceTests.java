package com.example.smartboarding.admin;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import com.example.smartboarding.audit.AuditService;
import com.example.smartboarding.owner.OwnerProfileRepository;
import com.example.smartboarding.property.Property;
import com.example.smartboarding.property.PropertyModerationStatus;
import com.example.smartboarding.property.PropertyRepository;
import com.example.smartboarding.property.PropertyService;
import com.example.smartboarding.property.PropertyStatus;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRepository;
import com.example.smartboarding.user.UserRole;

@ExtendWith(MockitoExtension.class)
class AdminPropertyServiceTests {
	private static final String PROPERTY_ID = "507f1f77bcf86cd799439013";
	private static final String OWNER_ID = "507f1f77bcf86cd799439011";
	private static final String ADMIN_ID = "507f1f77bcf86cd799439012";

	@Mock
	private PropertyRepository propertyRepository;

	@Mock
	private PropertyService propertyService;

	@Mock
	private OwnerProfileRepository ownerProfileRepository;

	@Mock
	private UserRepository userRepository;

	@Mock
	private MongoTemplate mongoTemplate;

	@Mock
	private AuditService auditService;

	@InjectMocks
	private AdminPropertyService adminPropertyService;

	@Test
	void approvesPendingPropertyWithoutBoundaryConfiguration() {
		var property = new Property();
		property.setId(PROPERTY_ID);
		property.setOwnerId(new ObjectId(OWNER_ID));
		property.setPropertyName("Green View Lodge");
		property.setAddress("45 Temple Road");
		property.setStatus(PropertyStatus.HIDDEN);
		property.setModerationStatus(PropertyModerationStatus.PENDING);
		var owner = new User();
		owner.setId(OWNER_ID);
		owner.setRole(UserRole.OWNER);
		var admin = new User();
		admin.setId(ADMIN_ID);
		admin.setRole(UserRole.ADMIN);

		when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.of(property));
		when(userRepository.findById(OWNER_ID)).thenReturn(Optional.of(owner));
		when(mongoTemplate.findAndModify(
				any(Query.class), any(Update.class), any(FindAndModifyOptions.class), eq(Property.class)))
				.thenReturn(property);

		var administrator = new UserPrincipal(admin);
		assertDoesNotThrow(() -> adminPropertyService.approveProperty(PROPERTY_ID, administrator));

		verify(mongoTemplate).findAndModify(
				any(Query.class), any(Update.class), any(FindAndModifyOptions.class), eq(Property.class));
		verify(propertyService).getProperty(PROPERTY_ID, administrator);
	}
}
