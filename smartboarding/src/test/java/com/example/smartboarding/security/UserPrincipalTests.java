package com.example.smartboarding.security;

import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.user.UserStatus;

class UserPrincipalTests {
	@Test
	void pendingOrUnverifiedAccountsCannotAuthenticate() {
		var user = new User();
		user.setRole(UserRole.STUDENT);
		user.setStatus(UserStatus.PENDING_VERIFICATION);
		user.setEmailVerified(false);

		assertFalse(new UserPrincipal(user).isEnabled());
	}

	@Test
	void suspendedAccountsAreLockedEvenIfTheirEmailWasVerified() {
		var user = new User();
		user.setRole(UserRole.OWNER);
		user.setStatus(UserStatus.SUSPENDED);
		user.setEmailVerified(true);

		var principal = new UserPrincipal(user);

		assertFalse(principal.isEnabled());
		assertFalse(principal.isAccountNonLocked());
	}
}
