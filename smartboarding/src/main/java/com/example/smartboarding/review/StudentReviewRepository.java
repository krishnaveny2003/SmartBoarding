package com.example.smartboarding.review;

import java.util.List;
import java.util.Optional;
import java.util.Collection;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface StudentReviewRepository extends MongoRepository<StudentReview, String> {
	List<StudentReview> findByPropertyIdOrderByCreatedAtDesc(ObjectId propertyId);

	List<StudentReview> findByPropertyIdInOrderByCreatedAtDesc(Collection<ObjectId> propertyIds);

	List<StudentReview> findByStudentIdOrderByCreatedAtDesc(ObjectId studentId);

	Optional<StudentReview> findByBookingId(ObjectId bookingId);

	boolean existsByBookingId(ObjectId bookingId);
}
