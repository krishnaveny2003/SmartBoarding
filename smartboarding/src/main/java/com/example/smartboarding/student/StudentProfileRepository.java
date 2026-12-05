package com.example.smartboarding.student;

import java.util.Optional;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface StudentProfileRepository extends MongoRepository<StudentProfile, String> {
	Optional<StudentProfile> findByUserId(ObjectId userId);
}
