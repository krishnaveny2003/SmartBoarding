package com.example.smartboarding.user.dto;

import com.example.smartboarding.student.StudentProfile;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserGender;

public record StudentProfileData(
		String studentId,
		String universityName,
		String faculty,
		String degreeProgram,
		String academicYear,
		UserGender gender,
		String currentAddress,
		String emergencyContactName,
		String emergencyContactPhone,
		String username,
		java.time.LocalDate dateOfBirth,
		String district,
		String city,
		String semester) {

	public static StudentProfileData from(StudentProfile profile) {
		return new StudentProfileData(
				profile.getStudentId(),
				profile.getUniversityName(),
				profile.getFaculty(),
				profile.getDegreeProgram(),
				profile.getAcademicYear(),
				profile.getGender(),
				profile.getCurrentAddress(),
				profile.getEmergencyContactName(),
				profile.getEmergencyContactPhone(),
				null,
				null,
				null,
				null,
				null);
	}

	public static StudentProfileData from(User user) {
		return new StudentProfileData(
				user.getStudentId(),
				user.getUniversityName(),
				user.getFaculty(),
				user.getDegreeProgram(),
				user.getAcademicYear(),
				user.getGender(),
				user.getCurrentAddress(),
				user.getEmergencyContactName(),
				user.getEmergencyContactPhone(),
				user.getUsername(),
				user.getDateOfBirth(),
				user.getDistrict(),
				user.getCity(),
				user.getSemester());
	}
}
