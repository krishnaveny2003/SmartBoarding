package com.example.smartboarding.user.dto;

import com.example.smartboarding.owner.OwnerProfile;
import com.example.smartboarding.owner.OwnerVerificationStatus;
import java.time.Instant;

public record OwnerProfileData(
		String nicNumber,
		String address,
		OwnerVerificationStatus verificationStatus,
		Instant complaintWarningAt,
		String complaintWarningReason,
		String complaintWarningExplanation,
		Instant complaintWarningExplanationAt) {

	public OwnerProfileData(String nicNumber, String address, OwnerVerificationStatus verificationStatus) {
		this(nicNumber, address, verificationStatus, null, null, null, null);
	}

	public static OwnerProfileData from(OwnerProfile profile) {
		return new OwnerProfileData(profile.getNicNumber(), profile.getAddress(), profile.getVerificationStatus(),
				profile.getComplaintWarningAt(), profile.getComplaintWarningReason(),
				profile.getComplaintWarningExplanation(), profile.getComplaintWarningExplanationAt());
	}
}
