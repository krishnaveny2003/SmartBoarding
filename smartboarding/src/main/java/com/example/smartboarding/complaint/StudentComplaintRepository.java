package com.example.smartboarding.complaint;

import java.util.List;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface StudentComplaintRepository extends MongoRepository<StudentComplaint, String> {
	List<StudentComplaint> findByStudentIdOrderBySubmittedAtDesc(ObjectId studentId);

	List<StudentComplaint> findByOwnerIdOrderBySubmittedAtDesc(ObjectId ownerId);

	List<StudentComplaint> findAllByOrderBySubmittedAtDesc();
}
