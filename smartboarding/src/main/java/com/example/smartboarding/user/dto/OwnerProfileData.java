package com.example.smartboarding.user.dto;

import com.example.smartboarding.owner.OwnerProfile;
import com.example.smartboarding.owner.OwnerVerificationStatus;

public record OwnerProfileData(
		String nicNumber,
		String address,
		OwnerVerificationStatus verificationStatus) {

	public static OwnerProfileData from(OwnerProfile profile) {
		return new OwnerProfileData(profile.getNicNumber(), profile.getAddress(), profile.getVerificationStatus());
	}
}
