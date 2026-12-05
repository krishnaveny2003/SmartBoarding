import React, { createContext, useContext, useState, useEffect } from 'react';
import authService from '../services/authService';
import userService from '../services/userService';
import { AUTH_SESSION_EXPIRED_EVENT } from '../services/api';

const AuthContext = createContext(null);

export const AuthProvider = ({ children }) => {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    // Restore authenticated session
    const currentUser = authService.getCurrentUser();
    if (currentUser) {
      setUser(currentUser);
    }
    setLoading(false);
  }, []);

  useEffect(() => {
    const handleSessionExpired = () => setUser(null);
    window.addEventListener(AUTH_SESSION_EXPIRED_EVENT, handleSessionExpired);
    return () => window.removeEventListener(AUTH_SESSION_EXPIRED_EVENT, handleSessionExpired);
  }, []);

  const login = async (email, password) => {
    setLoading(true);
    try {
      const loggedUser = await authService.login(email, password);
      setUser(loggedUser);
      return loggedUser;
    } finally {
      setLoading(false);
    }
  };

  const registerStudent = async (studentData) => {
    setLoading(true);
    try {
      const newUser = await authService.registerStudent(studentData);
      return newUser;
    } finally {
      setLoading(false);
    }
  };

  const registerOwner = async (ownerData) => {
    setLoading(true);
    try {
      const newUser = await authService.registerOwner(ownerData);
      return newUser;
    } finally {
      setLoading(false);
    }
  };

  const verifyOtp = async (email, otp) => {
    const verification = await authService.verifyOtp(email, otp);
    if (verification.paymentRequired) {
      return verification;
    }
    const activatedUser = await authService.activateVerifiedSession(
      verification.session || verification,
    );
    setUser(activatedUser);
    return verification;
  };

  const resendOtp = async (email) => {
    return await authService.resendOtp(email);
  };

  const forgotPassword = async (email) => {
    return await authService.forgotPassword(email);
  };

  const resetPassword = async (email, otp, newPassword) => {
    return await authService.resetPassword(email, otp, newPassword);
  };

  const loadMyProfile = async () => {
    return await userService.getMyProfile();
  };

  const updateMyProfile = async (profile) => {
    const updatedProfile = await userService.updateMyProfile(profile);
    const updatedUser = authService.updateStoredUser(updatedProfile.user);
    setUser(updatedUser);
    return updatedProfile;
  };

  const logout = async () => {
    try {
      await authService.logout();
    } finally {
      setUser(null);
    }
  };

  const value = {
    user,
    role: user?.role || null,
    isAuthenticated: !!user,
    loading,
    login,
    registerStudent,
    registerOwner,
    verifyOtp,
    resendOtp,
    forgotPassword,
    resetPassword,
    loadMyProfile,
    updateMyProfile,
    logout,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};

export default AuthContext;
