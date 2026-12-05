package com.example.smartboarding.student;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRepository;

@Component
public class StudentProfileMigration implements ApplicationRunner {
	private static final Logger LOGGER = LoggerFactory.getLogger(StudentProfileMigration.class);

	private final StudentProfileRepository studentProfileRepository;
	private final UserRepository userRepository;

	public StudentProfileMigration(
			StudentProfileRepository studentProfileRepository,
			UserRepository userRepository) {
		this.studentProfileRepository = studentProfileRepository;
		this.userRepository = userRepository;
	}

	@Override
	public void run(ApplicationArguments args) {
		var migrated = 0;
		for (var profile : studentProfileRepository.findAll()) {
			if (profile.getUserId() == null) {
				LOGGER.warn("Skipping legacy student profile without a user reference.");
				continue;
			}
			var user = userRepository.findById(profile.getUserId().toHexString()).orElse(null);
			if (user == null) {
				LOGGER.warn("Skipping legacy student profile whose user record is missing.");
				continue;
			}
			if (copyMissingStudentDetails(profile, user)) {
				userRepository.save(user);
				migrated++;
			}
		}
		if (migrated > 0) {
			LOGGER.info("Migrated student details into {} user records.", migrated);
		}
	}

	private static boolean copyMissingStudentDetails(StudentProfile profile, User user) {
		var changed = false;
		if (isBlank(user.getStudentId()) && hasText(profile.getStudentId())) {
			user.setStudentId(profile.getStudentId());
			changed = true;
		}
		if (isBlank(user.getUniversityName()) && hasText(profile.getUniversityName())) {
			user.setUniversityName(profile.getUniversityName());
			changed = true;
		}
		if (isBlank(user.getFaculty()) && hasText(profile.getFaculty())) {
			user.setFaculty(profile.getFaculty());
			changed = true;
		}
		if (isBlank(user.getDegreeProgram()) && hasText(profile.getDegreeProgram())) {
			user.setDegreeProgram(profile.getDegreeProgram());
			changed = true;
		}
		if (isBlank(user.getAcademicYear()) && hasText(profile.getAcademicYear())) {
			user.setAcademicYear(profile.getAcademicYear());
			changed = true;
		}
		if (user.getGender() == null && profile.getGender() != null) {
			user.setGender(profile.getGender());
			changed = true;
		}
		if (isBlank(user.getCurrentAddress()) && hasText(profile.getCurrentAddress())) {
			user.setCurrentAddress(profile.getCurrentAddress());
			changed = true;
		}
		if (isBlank(user.getEmergencyContactName()) && hasText(profile.getEmergencyContactName())) {
			user.setEmergencyContactName(profile.getEmergencyContactName());
			changed = true;
		}
		if (isBlank(user.getEmergencyContactPhone()) && hasText(profile.getEmergencyContactPhone())) {
			user.setEmergencyContactPhone(profile.getEmergencyContactPhone());
			changed = true;
		}
		return changed;
	}

	private static boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	private static boolean hasText(String value) {
		return value != null && !value.isBlank();
	}
}
