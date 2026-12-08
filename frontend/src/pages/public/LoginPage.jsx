import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { Eye, EyeOff, Lock, Mail, Home, AlertCircle, CheckCircle2, KeyRound } from 'lucide-react';
import Modal from '../../components/common/Modal';
import Button from '../../components/common/Button';
import BrandWordmark from '../../components/common/BrandWordmark';
import FieldError from '../../components/common/FieldError';
import { isEmail, isTrimmedRequired, passwordError, getApiFieldErrors, getApiErrorMessage } from '../../utils/validation';

export const LoginPage = () => {
  const { login, forgotPassword, resetPassword } = useAuth();
  const navigate = useNavigate();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [rememberMe, setRememberMe] = useState(false);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const [fieldErrors, setFieldErrors] = useState({});

  // Forgot password flow state
  // step 1: enter email, step 2: enter OTP & new password, step 3: success
  const [forgotPasswordOpen, setForgotPasswordOpen] = useState(false);
  const [forgotStep, setForgotStep] = useState(1);
  const [forgotEmail, setForgotEmail] = useState('');
  const [resetOtp, setResetOtp] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmNewPassword, setConfirmNewPassword] = useState('');
  const [showNewPassword, setShowNewPassword] = useState(false);
  const [forgotLoading, setForgotLoading] = useState(false);
  const [forgotError, setForgotError] = useState('');
  const [forgotSuccessMsg, setForgotSuccessMsg] = useState('');

  const redirectByRole = (userRole) => {
    const role = (userRole || '').toLowerCase();
    if (role === 'student') navigate('/student/dashboard');
    else if (role === 'owner') navigate('/owner/dashboard');
    else if (role === 'admin') navigate('/admin/dashboard');
    else navigate('/');
  };

  const handleLogin = async (e) => {
    e.preventDefault();
    setError('');
    setFieldErrors({});
    if (loading) return;

    if (!isTrimmedRequired(email) || !isTrimmedRequired(password)) {
      setError('Please provide both your email address and password.');
      return;
    }
    if (!isEmail(email)) {
      setFieldErrors({ email: 'Enter a valid email address.' });
      setError('Please correct the highlighted field.');
      return;
    }

    setLoading(true);
    try {
      const user = await login(email, password);
      redirectByRole(user.role);
    } catch (err) {
      const mapped = getApiFieldErrors(err);
      setFieldErrors(mapped);
      setError(Object.keys(mapped).length
        ? 'Please correct the highlighted fields.'
        : getApiErrorMessage(err, 'Login failed. Please check your credentials.'));
    } finally {
      setLoading(false);
    }
  };

  const handleRequestResetOtp = async (e) => {
    e.preventDefault();
    setForgotError('');
    if (!forgotEmail) {
      setForgotError('Please enter your registered email address.');
      return;
    }

    setForgotLoading(true);
    try {
      await forgotPassword(forgotEmail);
      setForgotStep(2);
      setForgotSuccessMsg(`Verification code has been sent to ${forgotEmail}.`);
    } catch (err) {
      setForgotError(err.message || 'Failed to dispatch reset code. Please check the email entered.');
    } finally {
      setForgotLoading(false);
    }
  };

  const handleResetPassword = async (e) => {
    e.preventDefault();
    setForgotError('');

    if (!resetOtp || resetOtp.trim().length !== 6) {
      setForgotError('Please enter the 6-digit OTP code sent to your email.');
      return;
    }
    if (!newPassword || newPassword.length < 8) {
      setForgotError(passwordError(newPassword));
      return;
    }
    if (newPassword !== confirmNewPassword) {
      setForgotError('Passwords do not match. Please re-enter.');
      return;
    }

    setForgotLoading(true);
    try {
      await resetPassword(forgotEmail, resetOtp.trim(), newPassword);
      setForgotStep(3);
      setForgotSuccessMsg('Your password has been successfully updated! You can now log in.');
    } catch (err) {
      setForgotError(err.message || 'Password reset failed. Invalid or expired OTP.');
    } finally {
      setForgotLoading(false);
    }
  };

  const resetForgotPasswordModal = () => {
    setForgotPasswordOpen(false);
    setForgotStep(1);
    setForgotEmail('');
    setResetOtp('');
    setNewPassword('');
    setConfirmNewPassword('');
    setForgotError('');
    setForgotSuccessMsg('');
  };

  return (
    <div className="min-h-[85vh] flex items-center justify-center py-12 px-4 sm:px-6 lg:px-8 bg-[#F8EADC]">
      <div className="max-w-md w-full space-y-8 bg-[#FFFDFC] p-6 sm:p-10 rounded-3xl border border-[#E8D8C5] shadow-[0_20px_48px_rgba(9,37,28,.12)]">
        {/* Top Header */}
        <div className="text-center">
          <Link to="/" className="inline-flex items-center gap-2 mb-3">
            <div className="w-10 h-10 rounded-xl bg-[#09251C] flex items-center justify-center text-white shadow-xs">
              <Home className="w-5 h-5 text-[#A55704]" />
            </div>
            <BrandWordmark className="text-2xl" />
          </Link>
          <h2 className="text-2xl font-extrabold text-[#09251C]">Welcome Back</h2>
          <p className="text-xs text-[#647168] mt-1">
            Sign in to access your University of Kelaniya student, owner, or admin portal
          </p>
        </div>

        {/* Error message */}
        {error && (
          <div className="p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-start gap-2.5">
            <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
            <span>{error}</span>
          </div>
        )}

        {/* Login Form */}
        <form onSubmit={handleLogin} className="space-y-4">
          <div>
            <label className="block text-xs font-bold text-[#09251C] mb-1">
              Email Address
            </label>
            <div className="relative">
              <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-[#647168]">
                <Mail className="w-4 h-4" />
              </div>
              <input
                type="email"
                aria-invalid={Boolean(fieldErrors.email)}
                aria-describedby={fieldErrors.email ? 'login-email-error' : undefined}
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="student@kln.ac.lk, owner@gmail.com, or admin@stayhub.lk"
                className="w-full pl-10 pr-4 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C] focus:border-transparent transition-all"
              />
            </div>
            <FieldError id="login-email-error" message={fieldErrors.email} />
          </div>

          <div>
            <label className="block text-xs font-bold text-[#09251C] mb-1">
              Password
            </label>
            <div className="relative">
              <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-[#647168]">
                <Lock className="w-4 h-4" />
              </div>
              <input
                type={showPassword ? 'text' : 'password'}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="••••••••"
                className="w-full pl-10 pr-10 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C] focus:border-transparent transition-all"
              />
              <button
                type="button"
                onClick={() => setShowPassword(!showPassword)}
                className="absolute inset-y-0 right-0 pr-3.5 flex items-center text-[#647168] hover:text-[#09251C]"
              >
                {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
              </button>
            </div>
          </div>

          <div className="flex items-center justify-between text-xs pt-1">
            <label className="flex items-center gap-2 cursor-pointer text-[#647168]">
              <input
                type="checkbox"
                checked={rememberMe}
                onChange={(e) => setRememberMe(e.target.checked)}
                className="w-4 h-4 rounded text-[#09251C] border-gray-300 focus:ring-[#09251C]"
              />
              <span>Remember me</span>
            </label>
            <button
              type="button"
              onClick={() => setForgotPasswordOpen(true)}
              className="font-bold text-[#09251C] hover:underline"
            >
              Forgot password?
            </button>
          </div>

          <Button
            type="submit"
            variant="primary"
            size="lg"
            className="w-full font-bold shadow-sm cursor-pointer"
            loading={loading}
          >
            Sign In to <BrandWordmark className="text-2xl align-baseline" />
          </Button>
        </form>

        {/* Register footer link */}
        <div className="text-center text-xs text-[#647168] pt-2 border-t border-[#E8D8C5]">
          Don't have an account yet?{' '}
          <Link to="/register" className="font-bold text-[#09251C] hover:underline">
            Register here
          </Link>
        </div>
      </div>

      {/* Forgot password modal */}
      <Modal
        isOpen={forgotPasswordOpen}
        onClose={resetForgotPasswordModal}
        title={
          forgotStep === 1
            ? "Forgot Password"
            : forgotStep === 2
            ? "Enter Verification OTP & New Password"
            : "Password Reset Complete"
        }
        subtitle={
          forgotStep === 1
            ? "Enter your registered email address to receive a 6-digit reset code via email."
            : forgotStep === 2
            ? `We sent a 6-digit code to ${forgotEmail}. Verify and set your new password.`
            : "Your account credentials have been securely updated."
        }
        maxWidth="max-w-md"
      >
        {forgotError && (
          <div className="mb-4 p-3 rounded-xl bg-red-50 border border-red-200 flex items-center gap-2 text-red-700 text-xs font-semibold">
            <AlertCircle className="w-4 h-4 shrink-0" />
            <span>{forgotError}</span>
          </div>
        )}

        {forgotSuccessMsg && forgotStep !== 3 && (
          <div className="mb-4 p-3 rounded-xl bg-emerald-50 border border-emerald-200 flex items-center gap-2 text-emerald-800 text-xs font-semibold">
            <CheckCircle2 className="w-4 h-4 shrink-0" />
            <span>{forgotSuccessMsg}</span>
          </div>
        )}

        {/* Step 1: Input Email */}
        {forgotStep === 1 && (
          <form onSubmit={handleRequestResetOtp} className="space-y-4">
            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">
                Registered Email Address
              </label>
              <div className="relative">
                <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-gray-400">
                  <Mail className="w-4 h-4" />
                </div>
                <input
                  type="email"
                  required
                  value={forgotEmail}
                  onChange={(e) => setForgotEmail(e.target.value)}
                  placeholder="student@kln.ac.lk or owner@gmail.com"
                  className="w-full pl-10 pr-3.5 py-2.5 text-xs rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
                />
              </div>
            </div>

            <div className="flex justify-end gap-2 pt-2">
              <Button
                variant="outline"
                size="sm"
                type="button"
                onClick={resetForgotPasswordModal}
              >
                Cancel
              </Button>
              <Button type="submit" variant="primary" size="sm" loading={forgotLoading}>
                Send Verification OTP
              </Button>
            </div>
          </form>
        )}

        {/* Step 2: Input OTP & New Password */}
        {forgotStep === 2 && (
          <form onSubmit={handleResetPassword} className="space-y-4">
            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">
                6-Digit Email OTP Code
              </label>
              <input
                type="text"
                required
                maxLength={6}
                value={resetOtp}
                onChange={(e) => setResetOtp(e.target.value.replace(/\D/g, ''))}
                placeholder="123456"
                className="w-full px-3.5 py-2.5 text-center font-mono tracking-widest text-lg font-bold rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
                autoFocus
              />
            </div>

            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">
                New Password
              </label>
              <div className="relative">
                <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-gray-400">
                  <Lock className="w-4 h-4" />
                </div>
                <input
                  type={showNewPassword ? 'text' : 'password'}
                  required
                  minLength={6}
                  value={newPassword}
                  onChange={(e) => setNewPassword(e.target.value)}
                  placeholder="Minimum 6 characters"
                  className="w-full pl-10 pr-10 py-2.5 text-xs rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
                />
                <button
                  type="button"
                  onClick={() => setShowNewPassword(!showNewPassword)}
                  className="absolute inset-y-0 right-0 pr-3.5 flex items-center text-gray-400 hover:text-gray-700"
                >
                  {showNewPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                </button>
              </div>
            </div>

            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">
                Confirm New Password
              </label>
              <div className="relative">
                <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-gray-400">
                  <KeyRound className="w-4 h-4" />
                </div>
                <input
                  type={showNewPassword ? 'text' : 'password'}
                  required
                  value={confirmNewPassword}
                  onChange={(e) => setConfirmNewPassword(e.target.value)}
                  placeholder="Repeat new password"
                  className="w-full pl-10 pr-3.5 py-2.5 text-xs rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
                />
              </div>
            </div>

            <div className="flex items-center justify-between pt-2">
              <button
                type="button"
                onClick={() => setForgotStep(1)}
                className="text-xs text-gray-500 hover:text-gray-800 underline"
              >
                Change Email
              </button>
              <div className="flex gap-2">
                <Button
                  variant="outline"
                  size="sm"
                  type="button"
                  onClick={resetForgotPasswordModal}
                >
                  Cancel
                </Button>
                <Button type="submit" variant="primary" size="sm" loading={forgotLoading}>
                  Update Password
                </Button>
              </div>
            </div>
          </form>
        )}

        {/* Step 3: Success Confirmation */}
        {forgotStep === 3 && (
          <div className="text-center py-6 space-y-4">
            <div className="w-14 h-14 rounded-full bg-emerald-100 text-emerald-700 flex items-center justify-center mx-auto">
              <CheckCircle2 className="w-8 h-8" />
            </div>
            <div>
              <h4 className="text-base font-bold text-[#09251C]">Password Reset Successful!</h4>
              <p className="text-xs text-gray-500 mt-1 max-w-xs mx-auto">
                Your new password has been applied. You can now log into your account.
              </p>
            </div>
            <Button
              type="button"
              variant="primary"
              size="md"
              className="w-full justify-center"
              onClick={() => {
                resetForgotPasswordModal();
                setEmail(forgotEmail);
              }}
            >
              Back to Login
            </Button>
          </div>
        )}
      </Modal>
    </div>
  );
};

export default LoginPage;
