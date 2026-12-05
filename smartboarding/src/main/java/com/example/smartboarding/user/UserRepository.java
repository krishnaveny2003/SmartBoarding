package com.example.smartboarding.user;

import java.util.Optional;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface UserRepository extends MongoRepository<User, String> {
	Optional<User> findByEmailIgnoreCase(String email);

	boolean existsByEmailIgnoreCase(String email);

	List<User> findByRole(UserRole role);

	long countByRole(UserRole role);

	long countByStatus(UserStatus status);

	List<User> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
