import React, { useEffect, useState } from 'react';
import { Mail, ShieldCheck, RefreshCw, AlertCircle, CheckCircle2 } from 'lucide-react';
import Button from './Button';

export const OtpVerificationModal = ({
  isOpen,
  email,
  onVerifySuccess,
  onResend,
  onClose,
  initialResendCooldown = 60,
  deliveryNotice = '',
  submitLabel = 'Confirm & Activate Account',
}) => {
  const [otp, setOtp] = useState(['', '', '', '', '', '']);
  const [loading, setLoading] = useState(false);
  const [resending, setResending] = useState(false);
  const [error, setError] = useState('');
  const [successMsg, setSuccessMsg] = useState('');
  const [resendCooldown, setResendCooldown] = useState(initialResendCooldown);

  useEffect(() => {
    if (isOpen) setResendCooldown(initialResendCooldown);
  }, [isOpen, initialResendCooldown]);

  useEffect(() => {
    let timer;
    if (resendCooldown > 0) {
      timer = setInterval(() => {
        setResendCooldown((prev) => prev - 1);
      }, 1000);
    }
    return () => clearInterval(timer);
  }, [resendCooldown]);

  if (!isOpen) return null;

  const handleChange = (index, value) => {
    if (value.length > 1) {
      // Handle paste
      const digits = value.replace(/\D/g, '').slice(0, 6).split('');
      const newOtp = [...otp];
      digits.forEach((digit, i) => {
        newOtp[i] = digit;
      });
      setOtp(newOtp);
      const nextIndex = Math.min(digits.length, 5);
      document.getElementById(`otp-input-${nextIndex}`)?.focus();
      return;
    }

    if (!/^\d*$/.test(value)) return;

    const newOtp = [...otp];
    newOtp[index] = value;
    setOtp(newOtp);

    // Auto-focus next input
    if (value && index < 5) {
      document.getElementById(`otp-input-${index + 1}`)?.focus();
    }
  };

  const handleKeyDown = (index, e) => {
    if (e.key === 'Backspace' && !otp[index] && index > 0) {
      document.getElementById(`otp-input-${index - 1}`)?.focus();
    }
  };

  const handleVerify = async (e) => {
    e?.preventDefault();
    const fullOtp = otp.join('');
    if (fullOtp.length !== 6) {
      setError('Please enter the full 6-digit verification code.');
      return;
    }

    setLoading(true);
    setError('');
    setSuccessMsg('');

    try {
      await onVerifySuccess(fullOtp);
    } catch (err) {
      setError(err.message || 'Invalid or expired OTP code.');
    } finally {
      setLoading(false);
    }
  };

  const handleResendCode = async () => {
    if (resendCooldown > 0 || resending) return;
    setError('');
    setSuccessMsg('');
    setResending(true);
    setResendCooldown(60);
    try {
      await onResend();
      setSuccessMsg('A fresh verification code has been dispatched to your email.');
    } catch (err) {
      setError(err.message || 'Failed to resend verification code.');
    } finally {
      setResending(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-[#09251C]/70 backdrop-blur-sm">
      <div className="bg-[#FFFDFC] rounded-3xl max-w-md w-full p-6 sm:p-8 shadow-[0_24px_64px_rgba(9,37,28,.28)] border border-[#E8D8C5] relative">
        <div className="text-center space-y-3">
          <div className="w-14 h-14 rounded-2xl bg-[#F3D2AF] text-[#09251C] flex items-center justify-center mx-auto">
            <Mail className="w-7 h-7 text-[#09251C]" />
          </div>

          <h3 className="text-xl font-black text-[#09251C]">Verify Your Email</h3>
          <p className="text-xs text-[#647168] leading-relaxed max-w-xs mx-auto">
            We sent a 6-digit confirmation OTP code to <br />
            <span className="font-bold text-[#09251C]">{email}</span>
          </p>
        </div>

        {error && (
          <div className="mt-4 p-3 rounded-xl bg-red-50 border border-red-200 flex items-center gap-2 text-red-700 text-xs font-semibold">
            <AlertCircle className="w-4 h-4 shrink-0" />
            <span>{error}</span>
          </div>
        )}

        {successMsg && (
          <div className="mt-4 p-3 rounded-xl bg-emerald-50 border border-emerald-200 flex items-center gap-2 text-emerald-800 text-xs font-semibold">
            <CheckCircle2 className="w-4 h-4 shrink-0" />
            <span>{successMsg}</span>
          </div>
        )}

        {deliveryNotice && (
          <div className="mt-4 p-3 rounded-xl bg-amber-50 border border-amber-200 text-amber-900 text-xs">
            {deliveryNotice}
          </div>
        )}

        {/* 6-box OTP Input */}
        <form onSubmit={handleVerify} className="mt-6 space-y-6">
          <div className="flex justify-center gap-2 sm:gap-3">
            {otp.map((digit, index) => (
              <input
                key={index}
                id={`otp-input-${index}`}
                type="text"
                inputMode="numeric"
                maxLength={1}
                value={digit}
                onChange={(e) => handleChange(index, e.target.value)}
                onKeyDown={(e) => handleKeyDown(index, e)}
                className="w-11 h-14 sm:w-12 sm:h-14 text-center text-xl font-black text-[#09251C] bg-[#F8EADC] border-2 border-[#E8D8C5] rounded-xl focus:border-[#09251C] focus:bg-white focus:outline-none transition-all"
                autoFocus={index === 0}
              />
            ))}
          </div>

          <div className="flex items-center justify-between text-xs text-gray-500 pt-1">
            <span>Didn't receive the email?</span>
            <button
              type="button"
              disabled={resendCooldown > 0 || resending}
              onClick={handleResendCode}
              className={`font-bold transition-colors flex items-center gap-1 ${
                resendCooldown > 0
                  ? 'text-gray-400 cursor-not-allowed'
                  : 'text-[#09251C] hover:text-[#A55704] cursor-pointer'
              }`}
            >
              <RefreshCw className={`w-3.5 h-3.5 ${resending || resendCooldown > 0 ? 'animate-spin' : ''}`} />
              {resending ? 'Sending...' : resendCooldown > 0 ? `Resend in ${resendCooldown}s` : 'Resend Code'}
            </button>
          </div>

          <div className="space-y-2">
            <Button
              type="submit"
              disabled={loading || otp.join('').length !== 6}
              className="w-full justify-center py-3.5 font-bold shadow-lg"
            >
              {loading ? (
                <div className="flex items-center gap-2">
                  <div className="w-4 h-4 border-2 border-white/30 border-t-white rounded-full animate-spin" />
                  <span>Verifying Code...</span>
                </div>
              ) : (
                <div className="flex items-center gap-2">
                  <ShieldCheck className="w-4 h-4 text-[#A55704]" />
                  <span>{submitLabel}</span>
                </div>
              )}
            </Button>

            {onClose && (
              <button
                type="button"
                onClick={onClose}
                className="w-full text-center py-2 text-xs font-semibold text-gray-400 hover:text-gray-600 cursor-pointer"
              >
                Cancel registration
              </button>
            )}
          </div>
        </form>
      </div>
    </div>
  );
};

export default OtpVerificationModal;
