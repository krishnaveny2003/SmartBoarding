package com.example.smartboarding.comparison;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface StudentComparisonRepository extends MongoRepository<StudentComparison, ObjectId> {
}
