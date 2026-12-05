package com.example.smartboarding.favorite;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.bson.types.ObjectId;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.example.smartboarding.property.PropertyNotFoundException;
import com.example.smartboarding.property.PropertyService;
import com.example.smartboarding.property.dto.PropertyResponse;
import com.example.smartboarding.notification.NotificationService;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.UserRole;

@Service
public class StudentFavoriteService {
	private final StudentFavoriteRepository favoriteRepository;
	private final PropertyService propertyService;
	private final NotificationService notificationService;

	public StudentFavoriteService(
			StudentFavoriteRepository favoriteRepository,
			PropertyService propertyService,
			NotificationService notificationService) {
		this.favoriteRepository = favoriteRepository;
		this.propertyService = propertyService;
		this.notificationService = notificationService;
	}

	public List<String> getFavoriteIds(UserPrincipal principal) {
		return favoriteRepository.findById(requireStudent(principal))
				.map(this::loadPublicProperties)
				.orElseGet(List::of)
				.stream()
				.map(PropertyResponse::id)
				.toList();
	}

	public List<PropertyResponse> getFavoriteProperties(UserPrincipal principal) {
		return favoriteRepository.findById(requireStudent(principal))
				.map(this::loadPublicProperties)
				.orElseGet(List::of);
	}

	public List<String> addFavorite(String propertyId, UserPrincipal principal) {
		var studentId = requireStudent(principal);
		if (!ObjectId.isValid(propertyId)) {
			throw new IllegalArgumentException("Enter a valid property ID.");
		}
		var parsedPropertyId = new ObjectId(propertyId);
		var property = propertyService.getProperty(propertyId, null);

		var favorite = favoriteRepository.findById(studentId).orElseGet(() -> {
			var newFavorite = new StudentFavorite();
			newFavorite.setStudentId(studentId);
			newFavorite.setCreatedAt(Instant.now());
			return newFavorite;
		});
		if (!favorite.getPropertyIds().contains(parsedPropertyId)) {
			favorite.getPropertyIds().add(parsedPropertyId);
			favorite.setUpdatedAt(Instant.now());
			favoriteRepository.save(favorite);
			notifyPropertyOwner(property, principal);
		}
		return getFavoriteIds(principal);
	}

	private void notifyPropertyOwner(PropertyResponse property, UserPrincipal principal) {
		if (!ObjectId.isValid(property.ownerId())) {
			throw new IllegalStateException("The favorited property does not have a valid owner.");
		}
		var studentName = principal.getUser().getFullName();
		if (studentName == null || studentName.isBlank()) {
			studentName = "A student";
		}
		notificationService.createFavorite(
				new ObjectId(property.ownerId()), studentName, property.name());
	}

	public List<String> removeFavorite(String propertyId, UserPrincipal principal) {
		var studentId = requireStudent(principal);
		if (!ObjectId.isValid(propertyId)) {
			throw new IllegalArgumentException("Enter a valid property ID.");
		}
		var favorite = favoriteRepository.findById(studentId).orElse(null);
		if (favorite == null) {
			return List.of();
		}
		favorite.getPropertyIds().remove(new ObjectId(propertyId));
		favorite.setUpdatedAt(Instant.now());
		favoriteRepository.save(favorite);
		return getFavoriteIds(principal);
	}

	private List<PropertyResponse> loadPublicProperties(StudentFavorite favorite) {
		var responses = new ArrayList<PropertyResponse>();
		var unavailableIds = new ArrayList<ObjectId>();
		for (var propertyId : favorite.getPropertyIds()) {
			try {
				responses.add(propertyService.getProperty(propertyId.toHexString(), null));
			} catch (PropertyNotFoundException exception) {
				unavailableIds.add(propertyId);
			}
		}
		if (!unavailableIds.isEmpty()) {
			favorite.getPropertyIds().removeAll(unavailableIds);
			favorite.setUpdatedAt(Instant.now());
			if (favorite.getPropertyIds().isEmpty()) {
				favoriteRepository.delete(favorite);
			} else {
				favoriteRepository.save(favorite);
			}
		}
		return List.copyOf(responses);
	}

	private static ObjectId requireStudent(UserPrincipal principal) {
		if (principal == null || principal.getRole() != UserRole.STUDENT) {
			throw new AccessDeniedException("Only students can manage favorites.");
		}
		var studentId = principal.getUser().getId();
		if (!ObjectId.isValid(studentId)) {
			throw new AccessDeniedException("The authenticated student account is invalid.");
		}
		return new ObjectId(studentId);
	}
}
