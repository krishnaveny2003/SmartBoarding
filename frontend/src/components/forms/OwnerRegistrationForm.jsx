import React, { useEffect, useRef, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import verificationService from '../../services/verificationService';
import paymentService from '../../services/paymentService';
import { PROPERTY_TYPES } from '../../constants';
import {
  clearOwnerRegistrationDraft,
  loadOwnerRegistrationDraft,
  saveOwnerRegistrationDraft,
} from '../../utils/ownerRegistrationDraft';
import {
  Building,
  Upload,
  ShieldCheck,
  CheckCircle2,
  AlertCircle,
  Eye,
  EyeOff,
  ArrowRight,
  ArrowLeft,
  Lock,
  User,
  ExternalLink,
  ChevronDown,
  ChevronUp,
} from 'lucide-react';
import Button from '../common/Button';
import OtpVerificationModal from '../common/OtpVerificationModal';

export const OwnerRegistrationForm = () => {
  const { registerOwner, verifyOtp, resendOtp } = useAuth();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const resumedEmail = searchParams.get('email') || '';
  const resumeAfterPayment = searchParams.get('payment') === 'success' && Boolean(resumedEmail);
  const defaultLatitude = 6.9744;
  const defaultLongitude = 79.9161;

  // 4-step wizard: personal details, property verification, account setup, review
  const [currentStep, setCurrentStep] = useState(resumeAfterPayment ? 2 : 1);
  const [showOtpModal, setShowOtpModal] = useState(false);
  const [pendingEmail, setPendingEmail] = useState(resumedEmail);
  const [emailDeliveryRetry, setEmailDeliveryRetry] = useState(false);
  const [accountCreated, setAccountCreated] = useState(resumeAfterPayment);

  const [formData, setFormData] = useState({
    // O1 - Personal Details
    fullName: '',
    phone: '',
    email: resumedEmail,
    nic: '',
    nicImageUrl: '',
    permanentAddress: '',

    // O2 - Property Verification
    propertyName: '',
    propertyType: '',
    accommodationGender: '',
    propertyAddress: '',
    propertyDescription: '',
    electricityBillNumber: '',
    documentUrl: '',
    houseDeedUrl: '',
    latitude: defaultLatitude,
    longitude: defaultLongitude,
    locationMap: '',

    // O3 - Account Setup
    username: '',
    password: '',
    confirmPassword: '',
    enable2FA: false,
    agreeTerms: false,

  });

  const [showPassword, setShowPassword] = useState(false);
  const [nicFilePreview, setNicFilePreview] = useState('');
  const [billFilePreview, setBillFilePreview] = useState('');
  const [deedFilePreview, setDeedFilePreview] = useState('');
  const [nicFile, setNicFile] = useState(null);
  const [billFile, setBillFile] = useState(null);
  const [deedFile, setDeedFile] = useState(null);
  const [showTermsExpanded, setShowTermsExpanded] = useState(false);
  const [verificationSubmissionError, setVerificationSubmissionError] = useState('');
  const uploadedEvidence = useRef({});
  const mapLatitude = Number(formData.latitude);
  const mapLongitude = Number(formData.longitude);
  const hasValidMapCoordinates = Number.isFinite(mapLatitude)
    && Number.isFinite(mapLongitude)
    && mapLatitude >= -90
    && mapLatitude <= 90
    && mapLongitude >= -180
    && mapLongitude <= 180;

  // File upload change handlers
  const handleFileUpload = (e, field, setPreview, setFile) => {
    const file = e.target.files?.[0];
    if (!file) return;
    if (file.size > 5 * 1024 * 1024
      || !['image/png', 'image/jpeg', 'image/webp'].includes(file.type)) {
      window.alert('Choose a PNG, JPEG, or WebP image no larger than 5 MB.');
      e.target.value = '';
      return;
    }
    setFile(file);
    const reader = new FileReader();
    reader.onload = () => {
      const result = reader.result;
      setPreview(result);
      setFormData((prev) => ({
        ...prev,
        [field]: result,
      }));
    };
    reader.readAsDataURL(file);
  };
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const [successNote, setSuccessNote] = useState(false);

  useEffect(() => {
    if (!resumeAfterPayment) return undefined;
    let active = true;
    const restoreDraftAndOpenOtp = async () => {
      try {
        const draft = await loadOwnerRegistrationDraft();
        if (!active) return;
        if (draft) {
          setFormData((previous) => ({
            ...previous,
            email: resumedEmail,
            electricityBillNumber: draft.electricityBillNumber || '',
          }));
          setBillFile(draft.billFile || null);
          setNicFile(draft.nicFile || null);
          setDeedFile(draft.deedFile || null);
          if (draft.billFile) setBillFilePreview(URL.createObjectURL(draft.billFile));
          if (draft.nicFile) setNicFilePreview(URL.createObjectURL(draft.nicFile));
          if (draft.deedFile) setDeedFilePreview(URL.createObjectURL(draft.deedFile));
        } else {
          setError('Payment is confirmed. Upload your verification documents after email verification.');
        }
      } catch (restoreError) {
        if (active) {
          setError(restoreError.message || 'Unable to restore the saved verification documents.');
        }
      } finally {
        if (active) setShowOtpModal(true);
      }
    };
    restoreDraftAndOpenOtp();
    return () => {
      active = false;
    };
  }, [resumeAfterPayment, resumedEmail]);

  const handleNext = () => {
    setError('');
    if (currentStep === 1) {
      if (!formData.fullName || !formData.phone || !formData.email || !formData.nic) {
        setError('Please complete Full Name, Phone, Email, and NIC Number.');
        return;
      }
      setCurrentStep(2);
    } else if (currentStep === 2) {
      if (
        !formData.propertyName ||
        !formData.accommodationGender ||
        !formData.propertyAddress ||
        !formData.propertyDescription.trim() ||
        !formData.electricityBillNumber ||
        !billFile
      ) {
        setError('Complete the property details and select a utility bill image before continuing.');
        return;
      }
      setCurrentStep(3);
    } else if (currentStep === 3) {
      if (!formData.username && !formData.email) {
        setError('Please enter a username.');
        return;
      }
      if (!formData.password || formData.password.length < 8) {
        setError('Password must be at least 8 characters long.');
        return;
      }
      if (formData.password !== formData.confirmPassword) {
        setError('Passwords do not match.');
        return;
      }
      if (!formData.agreeTerms) {
        setError('Please agree to Terms & Conditions.');
        return;
      }
      setCurrentStep(4);
    }
  };

  const handleBack = () => {
    setError('');
    setCurrentStep((prev) => Math.max(1, prev - 1));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    if (!billFile) {
      setCurrentStep(2);
      setError('Select a utility bill image before submitting your registration.');
      return;
    }

    setLoading(true);
    try {
      await saveOwnerRegistrationDraft({
        electricityBillNumber: formData.electricityBillNumber,
        billFile,
        nicFile,
        deedFile,
      });
      if (!accountCreated) {
        try {
          await registerOwner({
            fullName: formData.fullName,
            email: formData.email,
            password: formData.password,
            phone: formData.phone,
            nic: formData.nic,
            address: formData.permanentAddress || formData.propertyAddress,
            propertyName: formData.propertyName,
            propertyType: formData.propertyType,
            accommodationGender: formData.accommodationGender,
            propertyAddress: formData.propertyAddress,
            latitude: Number(formData.latitude),
            longitude: Number(formData.longitude),
            propertyDescription: formData.propertyDescription.trim(),
            distanceDisplay: formData.locationMap.trim(),
          });
        } catch (registrationError) {
          if (registrationError.response?.status !== 503) throw registrationError;
          setEmailDeliveryRetry(true);
        }
        setAccountCreated(true);
      }
      setPendingEmail(formData.email);
      sessionStorage.setItem('pendingRegistrationEmail', formData.email.trim());
      sessionStorage.setItem('pendingRegistrationRole', 'OWNER');
      const checkout = await paymentService.createRegistrationCheckout(
        formData.email.trim(),
        formData.password,
      );
      if (!checkout.checkoutUrl) {
        throw new Error('Stripe did not return an owner registration checkout URL.');
      }
      window.location.assign(checkout.checkoutUrl);
    } catch (err) {
      setError(err.message || 'Owner registration or payment checkout failed.');
    } finally {
      setLoading(false);
    }
  };

  const submitRegistrationEvidence = async () => {
    if (!billFile) {
      setVerificationSubmissionError('A utility bill image is required to submit verification.');
      return false;
    }

    setLoading(true);
    setVerificationSubmissionError('');
    try {
      const uploadIfNeeded = async (key, file, folder) => {
        if (!file) return '';
        if (!uploadedEvidence.current[key]) {
          const upload = await verificationService.uploadVerificationDocument(file, folder);
          if (!upload?.url) {
            throw new Error(`The server did not return a reference for the ${folder} document.`);
          }
          uploadedEvidence.current[key] = upload.url;
        }
        return uploadedEvidence.current[key];
      };

      const documentUrl = await uploadIfNeeded('utilityBill', billFile, 'utility-bills');
      const nicImageUrl = await uploadIfNeeded('nic', nicFile, 'nic');
      const houseDeedUrl = await uploadIfNeeded('houseDeed', deedFile, 'house-deeds');

      const result = await verificationService.submitVerification({
        electricityAccount: formData.electricityBillNumber,
        documentUrl,
        nicImageUrl,
        houseDeedUrl,
      });
      if (!result?.id) {
        throw new Error('The server did not confirm the verification submission.');
      }
      await clearOwnerRegistrationDraft();
      uploadedEvidence.current = {};
      return true;
    } catch (err) {
      setVerificationSubmissionError(err.message || 'Unable to submit your verification documents.');
      return false;
    } finally {
      setLoading(false);
    }
  };

  const handleVerifyOtpSuccess = async (otpCode) => {
    const verification = await verifyOtp(pendingEmail, otpCode);
    if (verification.paymentRequired) {
      navigate(`/registration-payment?email=${encodeURIComponent(pendingEmail)}`);
      return;
    }
    sessionStorage.removeItem('pendingRegistrationEmail');
    sessionStorage.removeItem('pendingRegistrationRole');
    setShowOtpModal(false);
    setSuccessNote(true);
    if (!billFile) {
      navigate('/owner/verification');
      return;
    }
    if (!(await submitRegistrationEvidence())) return;
    setTimeout(() => {
      navigate('/owner/verification');
    }, 2000);
  };

  const handleResendOtp = async () => {
    await resendOtp(pendingEmail);
  };

  if (successNote) {
    return (
      <div className="text-center py-12 px-4 space-y-4 animate-in fade-in duration-300">
        <div className="w-16 h-16 rounded-full bg-emerald-100 text-emerald-700 flex items-center justify-center mx-auto animate-bounce">
          <CheckCircle2 className="w-8 h-8" />
        </div>
        <h3 className="text-xl font-extrabold text-[#09251C]">
        {verificationSubmissionError ? 'Email verified; verification submission failed' : 'Registration submitted'}
        </h3>
        <div className="inline-flex items-center gap-2 px-3 py-1.5 rounded-full bg-[#F8EADC] text-[#09251C] text-xs font-bold border border-[#09251C]/20">
          <CheckCircle2 className="w-4 h-4 text-[#A55704]" />
          {verificationSubmissionError ? 'Owner verification not submitted' : 'Owner verification pending review'}
        </div>
        <p className="text-xs text-[#647168] max-w-md mx-auto leading-relaxed">
          {verificationSubmissionError
            ? 'Your email is verified, but the verification request was not confirmed. Retry submission without re-uploading files that already reached the server.'
            : 'Your email is verified and your utility bill has been submitted for owner verification.'}
        </p>
        {verificationSubmissionError && (
          <div className="max-w-md mx-auto space-y-3">
            <p className="text-xs text-rose-700">{verificationSubmissionError}</p>
            <Button
              type="button"
              variant="accent"
              size="sm"
              loading={loading}
              disabled={loading}
              onClick={async () => {
                if (await submitRegistrationEvidence()) {
                  navigate('/owner/verification');
                }
              }}
            >
              Retry verification submission
            </Button>
          </div>
        )}
        <p className="text-[11px] text-emerald-800 font-semibold">
          {!verificationSubmissionError && 'Redirecting to your verification dashboard...'}
        </p>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      {/* 4-Step Progress Indicator */}
      <div className="py-2">
        <div className="flex items-center justify-between max-w-lg mx-auto">
          {/* Step 1 */}
          <button
            type="button"
            onClick={() => setCurrentStep(1)}
            className="flex flex-col items-center gap-1 cursor-pointer"
          >
            <div
              className={`w-8 h-8 rounded-full flex items-center justify-center font-bold text-xs transition-all ${
                currentStep >= 1
                  ? 'bg-[#09251C] text-[#A55704] ring-4 ring-[#F8EADC]'
                  : 'bg-gray-100 text-gray-400'
              }`}
            >
              1
            </div>
            <span
              className={`text-[10px] font-bold ${
                currentStep === 1 ? 'text-[#09251C]' : 'text-gray-400'
              }`}
            >
              Personal
            </span>
          </button>

          <div
            className={`flex-1 h-0.5 mx-1.5 transition-colors ${
              currentStep >= 2 ? 'bg-[#09251C]' : 'bg-gray-200'
            }`}
          />

          {/* Step 2 */}
          <button
            type="button"
            onClick={() => {
              if (formData.fullName && formData.phone) setCurrentStep(2);
            }}
            className="flex flex-col items-center gap-1 cursor-pointer"
          >
            <div
              className={`w-8 h-8 rounded-full flex items-center justify-center font-bold text-xs transition-all ${
                currentStep >= 2
                  ? 'bg-[#09251C] text-[#A55704] ring-4 ring-[#F8EADC]'
                  : 'bg-gray-100 text-gray-400'
              }`}
            >
              2
            </div>
            <span
              className={`text-[10px] font-bold ${
                currentStep === 2 ? 'text-[#09251C]' : 'text-gray-400'
              }`}
            >
              Property
            </span>
          </button>

          <div
            className={`flex-1 h-0.5 mx-1.5 transition-colors ${
              currentStep >= 3 ? 'bg-[#09251C]' : 'bg-gray-200'
            }`}
          />

          {/* Step 3 */}
          <button
            type="button"
            onClick={() => {
              if (formData.fullName && formData.propertyName) setCurrentStep(3);
            }}
            className="flex flex-col items-center gap-1 cursor-pointer"
          >
            <div
              className={`w-8 h-8 rounded-full flex items-center justify-center font-bold text-xs transition-all ${
                currentStep >= 3
                  ? 'bg-[#09251C] text-[#A55704] ring-4 ring-[#F8EADC]'
                  : 'bg-gray-100 text-gray-400'
              }`}
            >
              3
            </div>
            <span
              className={`text-[10px] font-bold ${
                currentStep === 3 ? 'text-[#09251C]' : 'text-gray-400'
              }`}
            >
              Account
            </span>
          </button>

          <div
            className={`flex-1 h-0.5 mx-1.5 transition-colors ${
              currentStep >= 4 ? 'bg-[#09251C]' : 'bg-gray-200'
            }`}
          />

          {/* Step 4 */}
          <button
            type="button"
            onClick={() => {
              if (formData.username && formData.password) setCurrentStep(4);
            }}
            className="flex flex-col items-center gap-1 cursor-pointer"
          >
            <div
              className={`w-8 h-8 rounded-full flex items-center justify-center font-bold text-xs transition-all ${
                currentStep >= 4
                  ? 'bg-[#09251C] text-[#A55704] ring-4 ring-[#F8EADC]'
                  : 'bg-gray-100 text-gray-400'
              }`}
            >
              4
            </div>
            <span
              className={`text-[10px] font-bold ${
                currentStep === 4 ? 'text-[#09251C]' : 'text-gray-400'
              }`}
            >
              Submit
            </span>
          </button>
        </div>
      </div>

      {error && (
        <div className="p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-start gap-2.5">
          <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
          <span>{error}</span>
        </div>
      )}

      {/* ================= STEP 1: Personal Details (O1) ================= */}
      {currentStep === 1 && (
        <div className="space-y-4 animate-in fade-in duration-200">
          <div className="border-b border-gray-100 pb-2">
            <h3 className="text-sm font-bold text-[#09251C] flex items-center gap-2">
              <User className="w-4 h-4 text-[#A55704]" /> O1 — Owner Personal Details
            </h3>
            <p className="text-[11px] text-[#647168]">
              Contact information of the boarding owner or authorized caretaker
            </p>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">Full Name *</label>
              <input
                type="text"
                required
                value={formData.fullName}
                onChange={(e) => setFormData({ ...formData, fullName: e.target.value })}
                placeholder="Enter the cardholder name"
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
              />
            </div>

            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">Phone Number *</label>
              <input
                type="tel"
                required
                value={formData.phone}
                onChange={(e) => setFormData({ ...formData, phone: e.target.value })}
                placeholder="e.g. +94 77 789 1234"
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
              />
            </div>

            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">Email Address *</label>
              <input
                type="email"
                required
                value={formData.email}
                onChange={(e) => setFormData({ ...formData, email: e.target.value })}
                placeholder="e.g. sunil.w@gmail.com"
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
              />
            </div>

            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">NIC Number *</label>
              <input
                type="text"
                required
                value={formData.nic}
                onChange={(e) => setFormData({ ...formData, nic: e.target.value })}
                placeholder="e.g. 196818203491 or 681823491V"
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
              />
            </div>

            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">
                NIC Card Image (optional)
              </label>
              <label className="flex items-center gap-2 p-2.5 rounded-xl border border-dashed border-[#09251C]/30 bg-[#F8EADC]/30 text-xs text-[#09251C] font-semibold cursor-pointer hover:bg-[#F8EADC]/50 transition-all">
                <Upload className="w-4 h-4 text-[#09251C] shrink-0" />
                <span className="truncate">
                  {nicFilePreview ? 'NIC image selected' : 'Select NIC image'}
                </span>
                <input
                  type="file"
                  accept="image/png,image/jpeg,image/webp"
                  className="hidden"
                  onChange={(e) => handleFileUpload(e, 'nicImageUrl', setNicFilePreview, setNicFile)}
                />
              </label>
            </div>

            <div className="sm:col-span-2">
              <label className="block text-xs font-bold text-[#09251C] mb-1">
                Permanent Address *
              </label>
              <textarea
                rows="2"
                required
                value={formData.permanentAddress}
                onChange={(e) => setFormData({ ...formData, permanentAddress: e.target.value })}
                placeholder="e.g. No. 18, Temple Road, Dalugama, Kelaniya"
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
              />
            </div>

            <div className="sm:col-span-2 p-3.5 rounded-xl bg-amber-50/60 border border-amber-200 text-xs text-[#09251C]">
              <div className="font-bold text-[#09251C] flex items-center gap-1.5 mb-1">
                <ShieldCheck className="w-4 h-4 text-[#A55704]" /> Verification Notice
              </div>
              <p className="text-[11px] text-[#647168]">
                Email verification activates your account.                 Your utility bill is submitted for verification after email confirmation. NIC and house deed images are included when selected.
              </p>
            </div>
          </div>

          <div className="pt-4 flex justify-end">
            <button
              type="button"
              onClick={handleNext}
              className="px-6 py-2.5 rounded-xl bg-[#09251C] text-white text-xs font-bold hover:bg-[#061913] transition-colors flex items-center gap-1.5 shadow-xs cursor-pointer"
            >
              Next: Property Verification <ArrowRight className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>
      )}

      {/* ================= STEP 2: Property Verification (O2) ================= */}
      {currentStep === 2 && (
        <div className="space-y-4 animate-in fade-in duration-200">
          <div className="border-b border-gray-100 pb-2">
            <h3 className="text-sm font-bold text-[#09251C] flex items-center gap-2">
              <Building className="w-4 h-4 text-[#A55704]" /> O2 — Property Verification
            </h3>
            <p className="text-[11px] text-[#647168]">
              Boarding details and verification images. Utility bill evidence is required.
            </p>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">Property Name *</label>
              <input
                type="text"
                required
                value={formData.propertyName}
                onChange={(e) => setFormData({ ...formData, propertyName: e.target.value })}
                placeholder="e.g. Green View Student Lodge"
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
              />
            </div>

            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">Property Type</label>
              <select
                value={formData.propertyType}
                onChange={(e) => setFormData({ ...formData, propertyType: e.target.value })}
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
              >
                <option value="">Select a property type</option>
                {PROPERTY_TYPES.map((type) => (
                  <option key={type.value} value={type.value}>{type.label}</option>
                ))}
              </select>
            </div>

            {/* Accommodation gender option */}
            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">
                Accommodation Gender Category *
              </label>
              <div className="grid grid-cols-2 gap-2">
                <button
                  type="button"
                  onClick={() => setFormData({ ...formData, accommodationGender: 'Boys' })}
                  className={`py-2 px-3 rounded-xl text-xs font-bold border transition-all cursor-pointer ${
                    formData.accommodationGender === 'Boys'
                      ? 'bg-[#09251C] text-white border-[#09251C] shadow-xs'
                      : 'bg-[#F8EADC] text-[#647168] border-[#E8D8C5] hover:bg-gray-100'
                  }`}
                >
                  Boys Accommodation
                </button>
                <button
                  type="button"
                  onClick={() => setFormData({ ...formData, accommodationGender: 'Girls' })}
                  className={`py-2 px-3 rounded-xl text-xs font-bold border transition-all cursor-pointer ${
                    formData.accommodationGender === 'Girls'
                      ? 'bg-[#09251C] text-white border-[#09251C] shadow-xs'
                      : 'bg-[#F8EADC] text-[#647168] border-[#E8D8C5] hover:bg-gray-100'
                  }`}
                >
                  Girls Accommodation
                </button>
              </div>
            </div>

            <div className="sm:col-span-2">
              <label className="block text-xs font-bold text-[#09251C] mb-1">
                Property Address *
              </label>
              <input
                type="text"
                required
                value={formData.propertyAddress}
                onChange={(e) => setFormData({ ...formData, propertyAddress: e.target.value })}
                placeholder="e.g. No. 42/3, Kandy Road, Dalugama, Kelaniya"
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
              />
            </div>

            <div className="sm:col-span-2">
              <label className="block text-xs font-bold text-[#09251C] mb-1">Property Description *</label>
              <textarea
                required
                maxLength={5000}
                rows={3}
                value={formData.propertyDescription}
                onChange={(e) => setFormData({ ...formData, propertyDescription: e.target.value })}
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
              />
            </div>

            <div className="sm:col-span-2">
              <label className="block text-xs font-bold text-[#09251C] mb-1">
                Electricity Bill Number (CEB / LECO) *
              </label>
              <input
                type="text"
                required
                value={formData.electricityBillNumber}
                onChange={(e) => setFormData({ ...formData, electricityBillNumber: e.target.value })}
                placeholder="e.g. CEB-4812-902341 or LECO-08412-A"
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
              />
            </div>

            {/* Bill upload preview */}
            <div className="sm:col-span-2 space-y-2">
              <label className="block text-xs font-bold text-[#09251C]">
                Electricity Bill Image *
              </label>
              <label className="block p-4 rounded-xl border-2 border-dashed border-[#09251C]/30 bg-[#F8EADC]/30 text-center hover:bg-[#F8EADC]/50 transition-colors cursor-pointer">
                <div className="flex items-center justify-center gap-2 text-xs font-bold text-[#09251C]">
                  <Upload className="w-4 h-4 text-[#09251C]" />
                  <span>Choose Utility Bill Image (PNG, JPG, WebP)</span>
                </div>
                <p className="text-[10px] text-[#647168] mt-1">Required for owner verification. Maximum 5 MB.</p>
                <input
                  type="file"
                  accept="image/png,image/jpeg,image/webp"
                  className="hidden"
                  onChange={(e) => handleFileUpload(e, 'documentUrl', setBillFilePreview, setBillFile)}
                />
              </label>

              {billFilePreview && (
                <div className="flex items-center gap-3 p-2.5 rounded-xl bg-white border border-[#E8D8C5]">
                  <img
                    src={billFilePreview}
                    alt="Bill preview"
                    className="w-12 h-12 object-cover rounded-lg border"
                  />
                  <div className="text-xs">
                    <div className="font-bold text-[#09251C]">Utility bill selected</div>
                    <div className="text-[10px] text-[#647168] font-semibold">
                      Submitted after email verification
                    </div>
                  </div>
                </div>
              )}
            </div>

            {/* House Deed Document Upload (Admin eyes only) */}
            <div className="sm:col-span-2 space-y-2">
              <div className="flex items-center justify-between">
                <label className="block text-xs font-bold text-[#09251C]">
                  House Deed / Title Image (optional)
                </label>
                <span className="text-[10px] font-bold text-amber-800 bg-amber-100 px-2.5 py-0.5 rounded-full">
                  Private verification evidence
                </span>
              </div>

              {/* Privacy Warning Alert */}
              <div className="p-3 rounded-xl bg-amber-50/90 border border-amber-200/90 flex items-start gap-2.5 text-xs text-amber-950">
                <ShieldCheck className="w-4 h-4 text-amber-700 shrink-0 mt-0.5" />
                <div className="leading-relaxed">
                  If selected, this image will be uploaded privately with your owner verification evidence.
                </div>
              </div>

              {/* Deed Upload Box */}
              <label className="block p-4 rounded-xl border-2 border-dashed border-[#09251C]/30 bg-[#F8EADC]/30 text-center hover:bg-[#F8EADC]/50 transition-colors cursor-pointer">
                <div className="flex items-center justify-center gap-2 text-xs font-bold text-[#09251C]">
                  <Upload className="w-4 h-4 text-[#09251C]" />
                  <span>Choose House Deed / Title Image (PNG, JPG, WebP)</span>
                </div>
                <p className="text-[10px] text-[#647168] mt-1">
                  Official Land Registry title deed, deed of transfer, or municipal assessment notice
                </p>
                <input
                  type="file"
                  accept="image/png,image/jpeg,image/webp"
                  className="hidden"
                  onChange={(e) => handleFileUpload(e, 'houseDeedUrl', setDeedFilePreview, setDeedFile)}
                />
              </label>

              {/* Deed Preview */}
              {deedFilePreview && (
                <div className="flex items-center justify-between p-2.5 rounded-xl bg-white border border-[#E8D8C5] shadow-2xs">
                  <div className="flex items-center gap-3">
                    <img
                      src={deedFilePreview}
                      alt="House deed preview"
                      className="w-12 h-12 object-cover rounded-lg border border-amber-200"
                    />
                    <div className="text-xs">
                      <div className="font-bold text-[#09251C] flex items-center gap-1.5">
                        <span>House deed image selected for private upload</span>
                      </div>
                      <div className="text-[10px] text-[#647168] font-semibold mt-0.5">
                        Submitted after email verification
                      </div>
                    </div>
                  </div>
                </div>
              )}
            </div>

            {/* Free Maps Service - OpenStreetMap */}
            <div className="sm:col-span-2 space-y-2">
              <div className="flex items-center justify-between">
                <label className="block text-xs font-bold text-[#09251C]">
                  Property Location on Map (OpenStreetMap Free Service) *
                </label>
                <a
                  href={hasValidMapCoordinates
                    ? `https://www.openstreetmap.org/?mlat=${mapLatitude}&mlon=${mapLongitude}#map=16/${mapLatitude}/${mapLongitude}`
                    : undefined}
                  aria-disabled={!hasValidMapCoordinates}
                  target="_blank"
                  rel="noreferrer"
                  className={`text-[11px] font-semibold hover:underline flex items-center gap-1 ${
                    hasValidMapCoordinates ? 'text-[#09251C]' : 'text-gray-400 pointer-events-none'
                  }`}
                >
                  <ExternalLink className="w-3 h-3" /> View in OpenStreetMap
                </a>
              </div>

              {/* Live OpenStreetMap iframe preview */}
              <div className="rounded-2xl overflow-hidden border border-[#E8D8C5] bg-gray-100 shadow-inner relative h-60">
                {hasValidMapCoordinates ? (
                  <iframe
                    title="Property Location OpenStreetMap"
                    width="100%"
                    height="100%"
                    frameBorder="0"
                    scrolling="no"
                    marginHeight="0"
                    marginWidth="0"
                    src={`https://www.openstreetmap.org/export/embed.html?bbox=${mapLongitude - 0.008}%2C${mapLatitude - 0.006}%2C${mapLongitude + 0.008}%2C${mapLatitude + 0.006}&layer=mapnik&marker=${mapLatitude}%2C${mapLongitude}`}
                    className="w-full h-full"
                  />
                ) : (
                  <div className="w-full h-full flex items-center justify-center text-xs text-[#647168]">
                    Enter valid latitude and longitude to preview the map.
                  </div>
                )}
              </div>

              {/* Quick University of Kelaniya Area Presets */}
              <div className="flex flex-wrap items-center gap-1.5 pt-1">
                <span className="text-[11px] text-[#647168] font-medium">Quick Pin Presets (Kelaniya):</span>
                {[
                  { label: '🏫 Kelaniya Main Campus', lat: 6.9744, lng: 79.9161, desc: 'Dalugama, 300m to Kelaniya Main Gate' },
                  { label: '📍 Dalugama Junction', lat: 6.9712, lng: 79.9142, desc: 'Dalugama Junction, 500m to University' },
                  { label: '🛍️ Kiribathgoda Town', lat: 6.9805, lng: 79.9272, desc: 'Kiribathgoda Town, 1.2km to Campus' },
                  { label: '🌿 Wedamulla', lat: 6.9690, lng: 79.9080, desc: 'Wedamulla, 800m to Science Faculty' },
                ].map((preset) => (
                  <button
                    key={preset.label}
                    type="button"
                    onClick={() => setFormData({ ...formData, latitude: preset.lat, longitude: preset.lng, locationMap: preset.desc })}
                    className={`px-2.5 py-1 text-[11px] rounded-lg border transition-all cursor-pointer ${
                      formData.latitude === preset.lat && formData.longitude === preset.lng
                        ? 'bg-[#09251C] text-[#A55704] border-[#09251C] font-bold shadow-2xs'
                        : 'bg-white text-[#09251C] border-gray-200 hover:bg-gray-50'
                    }`}
                  >
                    {preset.label}
                  </button>
                ))}
              </div>

              {/* Coordinates and Proximity fields */}
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-2 pt-1">
                <div>
                  <label className="block text-[11px] font-semibold text-[#647168] mb-1">Latitude</label>
                  <input
                    type="number"
                    step="0.0001"
                    value={formData.latitude}
                    onChange={(e) => setFormData({ ...formData, latitude: parseFloat(e.target.value) || 6.9744 })}
                    className="w-full px-3 py-1.5 text-xs rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#09251C]"
                  />
                </div>
                <div>
                  <label className="block text-[11px] font-semibold text-[#647168] mb-1">Longitude</label>
                  <input
                    type="number"
                    step="0.0001"
                    value={formData.longitude}
                    onChange={(e) => setFormData({ ...formData, longitude: parseFloat(e.target.value) || 79.9161 })}
                    className="w-full px-3 py-1.5 text-xs rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#09251C]"
                  />
                </div>
                <div>
                  <label className="block text-[11px] font-semibold text-[#647168] mb-1">Campus Proximity Note</label>
                  <input
                    type="text"
                    value={formData.locationMap}
                    onChange={(e) => setFormData({ ...formData, locationMap: e.target.value })}
                    placeholder="e.g. Dalugama, 600m to University"
                    className="w-full px-3 py-1.5 text-xs rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#09251C]"
                  />
                </div>
              </div>
            </div>
          </div>

          <div className="pt-4 flex justify-between">
            <button
              type="button"
              onClick={handleBack}
              className="px-5 py-2.5 rounded-xl border border-[#E8D8C5] text-[#09251C] text-xs font-bold hover:bg-gray-100 transition-colors flex items-center gap-1.5 cursor-pointer"
            >
              <ArrowLeft className="w-3.5 h-3.5" /> Back
            </button>
            <button
              type="button"
              onClick={handleNext}
              className="px-6 py-2.5 rounded-xl bg-[#09251C] text-white text-xs font-bold hover:bg-[#061913] transition-colors flex items-center gap-1.5 shadow-xs cursor-pointer"
            >
              Next: Account Setup <ArrowRight className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>
      )}

      {/* ================= STEP 3: Account Setup (O3) ================= */}
      {currentStep === 3 && (
        <div className="space-y-4 animate-in fade-in duration-200">
          <div className="border-b border-gray-100 pb-2">
            <h3 className="text-sm font-bold text-[#09251C] flex items-center gap-2">
              <Lock className="w-4 h-4 text-[#A55704]" /> O3 — Owner Account Setup
            </h3>
            <p className="text-[11px] text-[#647168]">
              Set your login credentials
            </p>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">Username *</label>
              <input
                type="text"
                required
                value={formData.username || formData.email.split('@')[0]}
                onChange={(e) => setFormData({ ...formData, username: e.target.value })}
                placeholder="e.g. sunil_host"
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
              />
            </div>

            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">Email Address</label>
              <input
                type="email"
                disabled
                value={formData.email}
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-gray-100 text-gray-600"
              />
            </div>

            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">Password *</label>
              <div className="relative">
                <input
                  type={showPassword ? 'text' : 'password'}
                  required
                  value={formData.password}
                  onChange={(e) => setFormData({ ...formData, password: e.target.value })}
                  placeholder="At least 8 characters"
                  className="w-full px-3.5 py-2.5 pr-10 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
                />
                <button
                  type="button"
                  onClick={() => setShowPassword(!showPassword)}
                  className="absolute inset-y-0 right-0 pr-3 flex items-center text-gray-400 hover:text-gray-600"
                >
                  {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                </button>
              </div>
            </div>

            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">Confirm Password *</label>
              <input
                type={showPassword ? 'text' : 'password'}
                required
                value={formData.confirmPassword}
                onChange={(e) => setFormData({ ...formData, confirmPassword: e.target.value })}
                placeholder="Re-enter password"
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
              />
            </div>
          </div>

          {/* Terms and Conditions Section */}
          <div className="pt-2 space-y-3">
            <div className="rounded-2xl border border-[#E8D8C5] bg-[#F8EADC] p-3.5 space-y-2">
              <div
                onClick={() => setShowTermsExpanded(!showTermsExpanded)}
                className="flex items-center justify-between cursor-pointer select-none"
              >
                <div className="flex items-center gap-2">
                  <ShieldCheck className="w-4 h-4 text-[#09251C]" />
                  <span className="text-xs font-bold text-[#09251C]">
                    Terms & Conditions (University of Kelaniya Boarding Standards)
                  </span>
                </div>
                <button
                  type="button"
                  onClick={(e) => {
                    e.stopPropagation();
                    setShowTermsExpanded(!showTermsExpanded);
                  }}
                  className="text-gray-400 hover:text-gray-600 cursor-pointer"
                >
                  {showTermsExpanded ? <ChevronUp className="w-4 h-4" /> : <ChevronDown className="w-4 h-4" />}
                </button>
              </div>

              {showTermsExpanded ? (
                <div className="text-[11px] text-[#647168] space-y-2 pt-2 border-t border-[#E8D8C5] leading-relaxed animate-in fade-in duration-200">
                  <div>
                    <strong className="text-[#09251C]">1. Document handling:</strong> Utility bill evidence is required. Selected NIC and house deed images are uploaded privately after email verification.
                  </div>
                  <div>
                    <strong className="text-[#09251C]">2. Student Safety & Security:</strong> Owners agree to maintain secure locks, adequate lighting, functional ventilation, potable water supply, and clean sanitation facilities for university students at all times.
                  </div>
                  <div>
                    <strong className="text-[#09251C]">3. Transparent Rent & Refundable Deposit:</strong> Owners agree not to impose unlawful price escalations during the academic semester. Security deposits must be refunded within 14 days of tenure completion minus genuine damages.
                  </div>
                  <div>
                    <strong className="text-[#09251C]">4. Code of Conduct:</strong> Unannounced room entries without 24 hours prior notice are prohibited except in verifiable emergencies. Discrimination based on ethnicity or religion is strictly prohibited on the platform.
                  </div>
                </div>
              ) : (
                <p className="text-[11px] text-[#647168]">
                  Includes account and property-owner conduct terms. Click to view full terms.
                </p>
              )}
            </div>

            <div className="space-y-2">
              <label className="flex items-center gap-2 text-xs text-[#09251C] cursor-pointer">
                <input
                  type="checkbox"
                  checked={formData.enable2FA}
                  onChange={(e) => setFormData({ ...formData, enable2FA: e.target.checked })}
                  className="w-4 h-4 rounded text-[#09251C] border-gray-300 focus:ring-[#09251C]"
                />
                <span className="font-semibold">Enable Two-Factor Authentication</span>
              </label>

              <label className="flex items-start gap-2 text-xs text-[#09251C] cursor-pointer">
                <input
                  type="checkbox"
                  required
                  checked={formData.agreeTerms}
                  onChange={(e) => setFormData({ ...formData, agreeTerms: e.target.checked })}
                  className="w-4 h-4 rounded text-[#09251C] border-gray-300 focus:ring-[#09251C] mt-0.5 shrink-0"
                />
                <span>
                  I have read and agree to the <strong className="text-[#09251C]">Terms & Conditions</strong> and the landlord code of conduct.
                </span>
              </label>
            </div>
          </div>

          <div className="pt-4 flex justify-between items-center">
            <button
              type="button"
              onClick={handleBack}
              className="px-5 py-2.5 rounded-xl border border-[#E8D8C5] text-[#09251C] text-xs font-bold hover:bg-gray-100 transition-colors flex items-center gap-1.5 cursor-pointer"
            >
              <ArrowLeft className="w-3.5 h-3.5" /> Back: Property Details
            </button>
            <button
              type="button"
              onClick={handleNext}
              className="px-6 py-2.5 rounded-xl bg-[#09251C] text-white text-xs font-bold hover:bg-[#061913] transition-colors flex items-center gap-1.5 shadow-xs cursor-pointer"
            >
              Review Registration <ArrowRight className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>
      )}

      {/* ================= STEP 4: Review and Submit (O4) ================= */}
      {currentStep === 4 && (
        <form onSubmit={handleSubmit} className="space-y-5 animate-in fade-in duration-200">
          <div className="border-b border-gray-100 pb-2">
            <h3 className="text-sm font-bold text-[#09251C] flex items-center gap-2">
              <CheckCircle2 className="w-4 h-4 text-[#A55704]" /> O4 — Review and Submit
            </h3>
            <p className="text-[11px] text-[#647168]">
              Continue to Stripe Checkout, then verify your email and submit your documents for administrator review.
            </p>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
            <div className="rounded-xl border border-[#E8D8C5] bg-[#F8EADC] p-3">
              <span className="block text-[#647168]">Owner</span>
              <strong className="text-[#09251C]">{formData.fullName}</strong>
            </div>
            <div className="rounded-xl border border-[#E8D8C5] bg-[#F8EADC] p-3">
              <span className="block text-[#647168]">Email</span>
              <strong className="text-[#09251C]">{formData.email}</strong>
            </div>
            <div className="rounded-xl border border-[#E8D8C5] bg-[#F8EADC] p-3 sm:col-span-2">
              <span className="block text-[#647168]">Property</span>
              <strong className="text-[#09251C]">{formData.propertyName}</strong>
              <span className="block text-[#647168]">{formData.propertyAddress}</span>
            </div>
          </div>

          <p className="rounded-xl bg-amber-50 border border-amber-200 p-3 text-[11px] text-amber-950">
            Pay the one-time LKR 250 owner registration fee through Stripe Checkout. After payment, verify your email and your selected utility bill, NIC, and house deed will be submitted for administrator review.
          </p>

          <div className="pt-4 flex justify-between items-center">
            <button
              type="button"
              onClick={handleBack}
              className="px-5 py-2.5 rounded-xl border border-[#E8D8C5] text-[#09251C] text-xs font-bold hover:bg-gray-100 transition-colors flex items-center gap-1.5 cursor-pointer"
            >
              <ArrowLeft className="w-3.5 h-3.5" /> Back: Account Setup
            </button>
            <Button
              type="submit"
              variant="accent"
              size="lg"
              className="font-bold shadow-sm"
              loading={loading}
              icon={Lock}
            >
              Continue to Payment
            </Button>
          </div>
        </form>
      )}
      {/* OTP Verification Modal */}
      <OtpVerificationModal
        isOpen={showOtpModal}
        email={pendingEmail}
        onVerifySuccess={handleVerifyOtpSuccess}
        onResend={handleResendOtp}
        onClose={() => setShowOtpModal(false)}
        initialResendCooldown={resumeAfterPayment || emailDeliveryRetry ? 0 : 60}
        deliveryNotice={emailDeliveryRetry
          ? 'The account was created, but the first email could not be delivered. Check the email configuration, then resend the code here.'
          : ''}
      />
    </div>
  );
};

export default OwnerRegistrationForm;
