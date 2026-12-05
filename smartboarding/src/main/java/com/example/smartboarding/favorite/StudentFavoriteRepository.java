package com.example.smartboarding.favorite;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface StudentFavoriteRepository extends MongoRepository<StudentFavorite, ObjectId> {
}
