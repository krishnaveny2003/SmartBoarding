package com.example.smartboarding.comparison;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.bson.types.ObjectId;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.example.smartboarding.property.PropertyNotFoundException;
import com.example.smartboarding.property.PropertyService;
import com.example.smartboarding.property.dto.PropertyResponse;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.UserRole;

@Service
public class StudentComparisonService {
	private static final int MAX_PROPERTIES = 4;

	private final StudentComparisonRepository comparisonRepository;
	private final PropertyService propertyService;

	public StudentComparisonService(
			StudentComparisonRepository comparisonRepository,
			PropertyService propertyService) {
		this.comparisonRepository = comparisonRepository;
		this.propertyService = propertyService;
	}

	public List<PropertyResponse> getComparison(UserPrincipal principal) {
		var studentId = requireStudent(principal);
		return comparisonRepository.findById(studentId)
				.map(this::loadPublicProperties)
				.orElseGet(List::of);
	}

	public List<PropertyResponse> addProperty(String propertyId, UserPrincipal principal) {
		var studentId = requireStudent(principal);
		if (!ObjectId.isValid(propertyId)) {
			throw new IllegalArgumentException("Enter a valid property ID.");
		}
		var parsedPropertyId = new ObjectId(propertyId);
		propertyService.getProperty(propertyId, null);

		var comparison = comparisonRepository.findById(studentId).orElseGet(() -> {
			var newComparison = new StudentComparison();
			newComparison.setStudentId(studentId);
			newComparison.setCreatedAt(Instant.now());
			return newComparison;
		});
		if (!comparison.getPropertyIds().contains(parsedPropertyId)) {
			if (comparison.getPropertyIds().size() >= MAX_PROPERTIES) {
				throw new IllegalArgumentException("A comparison can contain at most 4 properties.");
			}
			comparison.getPropertyIds().add(parsedPropertyId);
			comparison.setUpdatedAt(Instant.now());
			comparisonRepository.save(comparison);
		}
		return loadPublicProperties(comparison);
	}

	public List<PropertyResponse> removeProperty(String propertyId, UserPrincipal principal) {
		var studentId = requireStudent(principal);
		if (!ObjectId.isValid(propertyId)) {
			throw new IllegalArgumentException("Enter a valid property ID.");
		}
		var comparison = comparisonRepository.findById(studentId).orElse(null);
		if (comparison == null) {
			return List.of();
		}
		comparison.getPropertyIds().remove(new ObjectId(propertyId));
		comparison.setUpdatedAt(Instant.now());
		comparisonRepository.save(comparison);
		return loadPublicProperties(comparison);
	}

	public void clearComparison(UserPrincipal principal) {
		comparisonRepository.deleteById(requireStudent(principal));
	}

	private List<PropertyResponse> loadPublicProperties(StudentComparison comparison) {
		var responses = new ArrayList<PropertyResponse>();
		var unavailableIds = new ArrayList<ObjectId>();
		for (var propertyId : comparison.getPropertyIds()) {
			try {
				responses.add(propertyService.getProperty(propertyId.toHexString(), null));
			} catch (PropertyNotFoundException exception) {
				unavailableIds.add(propertyId);
			}
		}
		if (!unavailableIds.isEmpty()) {
			comparison.getPropertyIds().removeAll(unavailableIds);
			comparison.setUpdatedAt(Instant.now());
			if (comparison.getPropertyIds().isEmpty()) {
				comparisonRepository.delete(comparison);
			} else {
				comparisonRepository.save(comparison);
			}
		}
		return List.copyOf(responses);
	}

	private static ObjectId requireStudent(UserPrincipal principal) {
		if (principal == null || principal.getRole() != UserRole.STUDENT) {
			throw new AccessDeniedException("Only students can manage property comparisons.");
		}
		var studentId = principal.getUser().getId();
		if (!ObjectId.isValid(studentId)) {
			throw new AccessDeniedException("The authenticated student account is invalid.");
		}
		return new ObjectId(studentId);
	}
}
