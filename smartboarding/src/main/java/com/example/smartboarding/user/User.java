package com.example.smartboarding.user;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.example.smartboarding.payment.PaymentStatus;
import com.example.smartboarding.user.UserGender;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "users")
public class User {
	@Id
	private String id;
	private String fullName;
	private String email;
	private String password;
	private String phone;
	private UserRole role;
	private UserGender gender;
	private String username;
	private LocalDate dateOfBirth;
	private String studentId;
	private String universityName;
	private String faculty;
	private String degreeProgram;
	private String academicYear;
	private String semester;
	private String district;
	private String city;
	private String currentAddress;
	private String emergencyContactName;
	private String emergencyContactPhone;
	private String profileImageUrl;
	private UserStatus status;
	private boolean emailVerified;
	private Instant emailVerifiedAt;
	private PaymentStatus paymentStatus;
	private List<String> paymentHistory = new ArrayList<>();
	private Instant subscriptionExpiresAt;
	private Instant createdAt;
	private Instant updatedAt;
	private String suspensionReason;
	private Instant suspendedAt;
	private Instant suspensionUntil;

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getFullName() {
		return fullName;
	}

	public void setFullName(String fullName) {
		this.fullName = fullName;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public String getPhone() {
		return phone;
	}

	public void setPhone(String phone) {
		this.phone = phone;
	}

	public UserRole getRole() {
		return role;
	}

	public void setRole(UserRole role) {
		this.role = role;
	}

	public UserGender getGender() {
		return gender;
	}

	public void setGender(UserGender gender) {
		this.gender = gender;
	}

	public String getUsername() {
		return username;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	public LocalDate getDateOfBirth() {
		return dateOfBirth;
	}

	public void setDateOfBirth(LocalDate dateOfBirth) {
		this.dateOfBirth = dateOfBirth;
	}

	public String getStudentId() {
		return studentId;
	}

	public void setStudentId(String studentId) {
		this.studentId = studentId;
	}

	public String getUniversityName() {
		return universityName;
	}

	public void setUniversityName(String universityName) {
		this.universityName = universityName;
	}

	public String getFaculty() {
		return faculty;
	}

	public void setFaculty(String faculty) {
		this.faculty = faculty;
	}

	public String getDegreeProgram() {
		return degreeProgram;
	}

	public void setDegreeProgram(String degreeProgram) {
		this.degreeProgram = degreeProgram;
	}

	public String getAcademicYear() {
		return academicYear;
	}

	public void setAcademicYear(String academicYear) {
		this.academicYear = academicYear;
	}

	public String getSemester() {
		return semester;
	}

	public void setSemester(String semester) {
		this.semester = semester;
	}

	public String getDistrict() {
		return district;
	}

	public void setDistrict(String district) {
		this.district = district;
	}

	public String getCity() {
		return city;
	}

	public void setCity(String city) {
		this.city = city;
	}

	public String getCurrentAddress() {
		return currentAddress;
	}

	public void setCurrentAddress(String currentAddress) {
		this.currentAddress = currentAddress;
	}

	public String getEmergencyContactName() {
		return emergencyContactName;
	}

	public void setEmergencyContactName(String emergencyContactName) {
		this.emergencyContactName = emergencyContactName;
	}

	public String getEmergencyContactPhone() {
		return emergencyContactPhone;
	}

	public void setEmergencyContactPhone(String emergencyContactPhone) {
		this.emergencyContactPhone = emergencyContactPhone;
	}

	public String getProfileImageUrl() {
		return profileImageUrl;
	}

	public void setProfileImageUrl(String profileImageUrl) {
		this.profileImageUrl = profileImageUrl;
	}

	public UserStatus getStatus() {
		return status;
	}

	public void setStatus(UserStatus status) {
		this.status = status;
	}

	public boolean isEmailVerified() {
		return emailVerified;
	}

	public void setEmailVerified(boolean emailVerified) {
		this.emailVerified = emailVerified;
	}

	public Instant getEmailVerifiedAt() {
		return emailVerifiedAt;
	}

	public void setEmailVerifiedAt(Instant emailVerifiedAt) {
		this.emailVerifiedAt = emailVerifiedAt;
	}

	public PaymentStatus getPaymentStatus() {
		return paymentStatus;
	}

	public void setPaymentStatus(PaymentStatus paymentStatus) {
		this.paymentStatus = paymentStatus;
	}

	public List<String> getPaymentHistory() {
		return paymentHistory;
	}

	public void setPaymentHistory(List<String> paymentHistory) {
		this.paymentHistory = paymentHistory == null ? new ArrayList<>() : new ArrayList<>(paymentHistory);
	}

	public Instant getSubscriptionExpiresAt() {
		return subscriptionExpiresAt;
	}

	public void setSubscriptionExpiresAt(Instant subscriptionExpiresAt) {
		this.subscriptionExpiresAt = subscriptionExpiresAt;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(Instant createdAt) {
		this.createdAt = createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(Instant updatedAt) {
		this.updatedAt = updatedAt;
	}

	public String getSuspensionReason() { return suspensionReason; }
	public void setSuspensionReason(String suspensionReason) { this.suspensionReason = suspensionReason; }
	public Instant getSuspendedAt() { return suspendedAt; }
	public void setSuspendedAt(Instant suspendedAt) { this.suspendedAt = suspendedAt; }
	public Instant getSuspensionUntil() { return suspensionUntil; }
	public void setSuspensionUntil(Instant suspensionUntil) { this.suspensionUntil = suspensionUntil; }
}
