import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import {
  GraduationCap,
  Eye,
  EyeOff,
  AlertCircle,
  User,
  ArrowRight,
  ArrowLeft,
  Lock,
} from 'lucide-react';
import Button from '../common/Button';
import OtpVerificationModal from '../common/OtpVerificationModal';
import FieldError from '../common/FieldError';
import {
  UNIVERSITY_STUDENT_EMAIL,
  isSriLankanPhone,
  isTrimmedRequired,
  passwordError,
  getApiFieldErrors,
  getApiErrorMessage,
} from '../../utils/validation';

export const StudentRegistrationForm = () => {
  const { registerStudent, verifyOtp, resendOtp } = useAuth();
  const navigate = useNavigate();

  // 3-Step Wizard state (S1: Personal, S2: Academic, S3: Account)
  const [currentStep, setCurrentStep] = useState(1);
  const [showOtpModal, setShowOtpModal] = useState(false);
  const [pendingEmail, setPendingEmail] = useState('');
  const [emailDeliveryRetry, setEmailDeliveryRetry] = useState(false);

  const [formData, setFormData] = useState({
    // Personal and academic details are stored with the student user account.
    fullName: '',
    gender: 'Male',
    phone: '',
    email: '',
    dob: '',
    currentAddress: '',
    emergencyContactName: '',
    emergencyContactPhone: '',

    // S2 - Academic Details
    university: 'University of Kelaniya',
    studentId: '',
    faculty: '',
    degree: '',
    academicYear: '',
    semester: '',

    // S3 - Account Setup
    username: '',
    password: '',
    confirmPassword: '',
    enable2FA: false,
    agreeTerms: false,
  });

  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [loading, setLoading] = useState(false);

  const handleNext = (e) => {
    e?.preventDefault();
    setError('');
    setFieldErrors({});

    if (currentStep === 1) {
      if (!isTrimmedRequired(formData.fullName) || !isTrimmedRequired(formData.email) || !isTrimmedRequired(formData.phone)) {
        setError('Please fill in your Full Name, Email, and Phone Number.');
        return;
      }
      if (!isSriLankanPhone(formData.phone)) {
        setFieldErrors({ phone: 'Enter a supported Sri Lankan phone number.' });
        setError('Check the highlighted field.');
        return;
      }
      if (formData.emergencyContactPhone && !isSriLankanPhone(formData.emergencyContactPhone)) {
        setFieldErrors({ emergencyContactPhone: 'Enter a supported Sri Lankan phone number.' });
        setError('Check the highlighted field.');
        return;
      }
      if (!UNIVERSITY_STUDENT_EMAIL.test(formData.email.trim())) {
        setError('Enter your University of Kelaniya student email, such as johnrem-ec22040@stu.kln.ac.lk.');
        return;
      }
      setCurrentStep(2);
    } else if (currentStep === 2) {
      if (![
        formData.university,
        formData.studentId,
        formData.faculty,
        formData.degree,
        formData.academicYear,
      ].every((value) => value.trim())) {
        setError('Please fill in your University, Student ID, Faculty, Degree, and Academic Year.');
        return;
      }
      setCurrentStep(3);
    }
  };

  const handleBack = () => {
    setError('');
    setCurrentStep((prev) => Math.max(1, prev - 1));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (loading) return;
    setError('');
    setFieldErrors({});

    if (formData.password !== formData.confirmPassword) {
      setError('Passwords do not match.');
      return;
    }
    const passwordValidation = passwordError(formData.password);
    if (passwordValidation) {
      setFieldErrors({ password: passwordValidation });
      setError('Check the highlighted field.');
      return;
    }
    if (!formData.agreeTerms) {
      setError('Please agree to the Terms & Conditions.');
      return;
    }
    if (!UNIVERSITY_STUDENT_EMAIL.test(formData.email.trim())) {
      setError('Enter your University of Kelaniya student email, such as johnrem-ec22040@stu.kln.ac.lk.');
      return;
    }

    setLoading(true);
    const universityEmail = formData.email.trim().toLowerCase();
    try {
      await registerStudent({
        fullName: formData.fullName,
        email: universityEmail,
        password: formData.password,
        phone: formData.phone,
        gender: formData.gender,
        studentId: formData.studentId,
        university: formData.university,
        faculty: formData.faculty,
        degree: formData.degree,
        academicYear: formData.academicYear,
        currentAddress: formData.currentAddress,
        emergencyContactName: formData.emergencyContactName,
        emergencyContactPhone: formData.emergencyContactPhone,
        username: formData.username,
        dateOfBirth: formData.dob || null,
        semester: formData.semester,
      });
      setPendingEmail(universityEmail);
      setEmailDeliveryRetry(false);
      setShowOtpModal(true);
    } catch (err) {
      if (err.response?.status === 503) {
        setPendingEmail(universityEmail);
        setEmailDeliveryRetry(true);
        setShowOtpModal(true);
      } else {
        const mapped = getApiFieldErrors(err);
        setFieldErrors(mapped);
        setError(Object.keys(mapped).length
          ? 'Please correct the highlighted fields.'
          : getApiErrorMessage(err, 'Registration failed.'));
      }
    } finally {
      setLoading(false);
    }
  };

  const handleVerifyOtpSuccess = async (otpCode) => {
    await verifyOtp(pendingEmail, otpCode);
    sessionStorage.removeItem('pendingRegistrationEmail');
    sessionStorage.removeItem('pendingRegistrationRole');
    setShowOtpModal(false);
    navigate('/student/dashboard');
  };

  const handleResendOtp = async () => {
    await resendOtp(pendingEmail);
  };

  return (
    <div className="space-y-6">
      {/* Progress Indicator */}
      <div className="py-2">
        <div className="flex items-center justify-between max-w-md mx-auto">
          {/* Step 1 */}
          <button
            type="button"
            onClick={() => setCurrentStep(1)}
            className="flex flex-col items-center gap-1 cursor-pointer"
          >
            <div
              className={`w-9 h-9 rounded-full flex items-center justify-center font-bold text-xs transition-all ${
                currentStep >= 1
                  ? 'bg-[#09251C] text-[#A55704] ring-4 ring-[#F8EADC]'
                  : 'bg-gray-100 text-gray-400'
              }`}
            >
              1
            </div>
            <span
              className={`text-[11px] font-bold ${
                currentStep === 1 ? 'text-[#09251C]' : 'text-gray-400'
              }`}
            >
              Personal Details
            </span>
          </button>

          <div
            className={`flex-1 h-0.5 mx-2 transition-colors ${
              currentStep >= 2 ? 'bg-[#09251C]' : 'bg-gray-200'
            }`}
          />

          {/* Step 2 */}
          <button
            type="button"
            onClick={() => {
              if (formData.fullName && formData.email) setCurrentStep(2);
            }}
            className="flex flex-col items-center gap-1 cursor-pointer"
          >
            <div
              className={`w-9 h-9 rounded-full flex items-center justify-center font-bold text-xs transition-all ${
                currentStep >= 2
                  ? 'bg-[#09251C] text-[#A55704] ring-4 ring-[#F8EADC]'
                  : 'bg-gray-100 text-gray-400'
              }`}
            >
              2
            </div>
            <span
              className={`text-[11px] font-bold ${
                currentStep === 2 ? 'text-[#09251C]' : 'text-gray-400'
              }`}
            >
              Academic Details
            </span>
          </button>

          <div
            className={`flex-1 h-0.5 mx-2 transition-colors ${
              currentStep >= 3 ? 'bg-[#09251C]' : 'bg-gray-200'
            }`}
          />

          {/* Step 3 */}
          <button
            type="button"
            onClick={() => {
              if (currentStep === 2) handleNext();
            }}
            className="flex flex-col items-center gap-1 cursor-pointer"
          >
            <div
              className={`w-9 h-9 rounded-full flex items-center justify-center font-bold text-xs transition-all ${
                currentStep >= 3
                  ? 'bg-[#09251C] text-[#A55704] ring-4 ring-[#F8EADC]'
                  : 'bg-gray-100 text-gray-400'
              }`}
            >
              3
            </div>
            <span
              className={`text-[11px] font-bold ${
                currentStep === 3 ? 'text-[#09251C]' : 'text-gray-400'
              }`}
            >
              Account Setup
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

      {/* ================= STEP 1: Personal Details (S1) ================= */}
      {currentStep === 1 && (
        <div className="space-y-4 animate-in fade-in duration-200">
          <div className="border-b border-gray-100 pb-2">
            <h3 className="text-sm font-bold text-[#09251C] flex items-center gap-2">
              <User className="w-4 h-4 text-[#A55704]" /> S1 — Student Personal Details
            </h3>
            <p className="text-[11px] text-[#647168]">
              Enter your basic contact and identity details
            </p>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">
                Full Name *
              </label>
              <input
                type="text"
                required
                value={formData.fullName}
                onChange={(e) => setFormData({ ...formData, fullName: e.target.value })}
                placeholder="e.g. A. B. Perera"
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
              />
            </div>

            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">
                Gender *
              </label>
              <div className="grid grid-cols-2 gap-2">
                <button
                  type="button"
                  onClick={() => setFormData({ ...formData, gender: 'Male' })}
                  className={`py-2 px-3 rounded-xl text-xs font-bold border transition-all cursor-pointer ${
                    formData.gender === 'Male'
                      ? 'bg-[#09251C] text-white border-[#09251C] shadow-xs'
                      : 'bg-[#F8EADC] text-[#647168] border-[#E8D8C5] hover:bg-gray-100'
                  }`}
                >
                  ♂ Male
                </button>
                <button
                  type="button"
                  onClick={() => setFormData({ ...formData, gender: 'Female' })}
                  className={`py-2 px-3 rounded-xl text-xs font-bold border transition-all cursor-pointer ${
                    formData.gender === 'Female'
                      ? 'bg-[#09251C] text-white border-[#09251C] shadow-xs'
                      : 'bg-[#F8EADC] text-[#647168] border-[#E8D8C5] hover:bg-gray-100'
                  }`}
                >
                  ♀ Female
                </button>
              </div>
            </div>

            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">
                Phone Number *
              </label>
              <input
                type="tel"
                required
                aria-invalid={Boolean(fieldErrors.phone)}
                aria-describedby={fieldErrors.phone ? 'student-phone-error' : undefined}
                value={formData.phone}
                onChange={(e) => setFormData({ ...formData, phone: e.target.value })}
                placeholder="e.g. +94 77 123 4567"
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
              />
              <FieldError id="student-phone-error" message={fieldErrors.phone} />
            </div>

            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">
                University of Kelaniya Student Email *
              </label>
              <input
                type="email"
                required
                value={formData.email}
                onChange={(e) => setFormData({ ...formData, email: e.target.value })}
                placeholder="e.g. johnrem-ec22040@stu.kln.ac.lk"
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
              />
              <p className="mt-1 text-[10px] text-[#647168]">
                We’ll send your verification code to this official student email address.
              </p>
            </div>

            <div className="sm:col-span-2">
              <label className="block text-xs font-bold text-[#09251C] mb-1">
                Date of Birth
              </label>
              <input
                type="date"
                value={formData.dob}
                onChange={(e) => setFormData({ ...formData, dob: e.target.value })}
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
              />
            </div>

            <div className="sm:col-span-2">
              <label className="block text-xs font-bold text-[#09251C] mb-1">
                Current Address
              </label>
              <input
                type="text"
                value={formData.currentAddress}
                onChange={(e) => setFormData({ ...formData, currentAddress: e.target.value })}
                placeholder="e.g. No. 15, Station Road"
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
              />
            </div>

            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">Emergency Contact Name</label>
              <input
                type="text"
                value={formData.emergencyContactName}
                onChange={(e) => setFormData({ ...formData, emergencyContactName: e.target.value })}
                placeholder="e.g. Parent / Guardian Name"
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
              />
            </div>

            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">Emergency Contact Phone</label>
              <input
                type="tel"
                aria-invalid={Boolean(fieldErrors.emergencyContactPhone)}
                aria-describedby={fieldErrors.emergencyContactPhone ? 'student-emergency-phone-error' : undefined}
                value={formData.emergencyContactPhone}
                onChange={(e) => setFormData({ ...formData, emergencyContactPhone: e.target.value })}
                placeholder="e.g. +94 77 123 4567"
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
              />
              <FieldError id="student-emergency-phone-error" message={fieldErrors.emergencyContactPhone} />
            </div>
          </div>

          <div className="pt-4 flex justify-end">
            <button
              type="button"
              onClick={handleNext}
              className="px-6 py-2.5 rounded-xl bg-[#09251C] text-white text-xs font-bold hover:bg-[#061913] transition-colors flex items-center gap-1.5 shadow-xs cursor-pointer"
            >
              Next: Academic Details <ArrowRight className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>
      )}

      {/* ================= STEP 2: Academic Details (S2) ================= */}
      {currentStep === 2 && (
        <div className="space-y-4 animate-in fade-in duration-200">
          <div className="border-b border-gray-100 pb-2">
            <h3 className="text-sm font-bold text-[#09251C] flex items-center gap-2">
              <GraduationCap className="w-4 h-4 text-[#A55704]" /> S2 — Student Academic Details
            </h3>
            <p className="text-[11px] text-[#647168]">
              Provide university credentials for campus distance calculation
            </p>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <div className="sm:col-span-2">
              <label className="block text-xs font-bold text-[#09251C] mb-1">
                University Name *
              </label>
              <input
                type="text"
                readOnly
                value="University of Kelaniya"
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-gray-100 font-bold text-[#09251C] cursor-not-allowed"
              />
              <span className="text-[10px] text-emerald-700 font-semibold mt-1 inline-block">
                Exclusive portal for University of Kelaniya undergraduates
              </span>
            </div>

            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">
                Student ID / Reg No *
              </label>
              <input
                type="text"
                required
                value={formData.studentId}
                onChange={(e) => setFormData({ ...formData, studentId: e.target.value })}
                placeholder="e.g. PS/2021/104 or CM/2022/89"
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
              />
            </div>

            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">Faculty *</label>
              <select
                required
                value={formData.faculty}
                onChange={(e) => setFormData({ ...formData, faculty: e.target.value })}
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
              >
                <option value="">Select your faculty</option>
                <option value="Faculty of Science">Faculty of Science</option>
                <option value="Faculty of Computing and Technology (FCT)">Faculty of Computing & Technology (FCT)</option>
                <option value="Faculty of Commerce and Management Studies">Faculty of Commerce & Management Studies</option>
                <option value="Faculty of Humanities">Faculty of Humanities</option>
                <option value="Faculty of Social Sciences">Faculty of Social Sciences</option>
                <option value="Faculty of Medicine (Ragama)">Faculty of Medicine (Ragama)</option>
                <option value="Faculty of Graduate Studies">Faculty of Graduate Studies</option>
              </select>
            </div>

            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">Degree Program *</label>
              <input
                type="text"
                required
                value={formData.degree}
                onChange={(e) => setFormData({ ...formData, degree: e.target.value })}
                placeholder="e.g. BSc (Hons) Computer Science"
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
              />
            </div>

            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">Academic Year *</label>
              <select
                required
                value={formData.academicYear}
                onChange={(e) => setFormData({ ...formData, academicYear: e.target.value })}
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
              >
                <option value="">Select your academic year</option>
                <option value="1st Year">1st Year</option>
                <option value="2nd Year">2nd Year</option>
                <option value="3rd Year">3rd Year</option>
                <option value="4th Year">4th Year</option>
              </select>
            </div>

            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">Semester</label>
              <select
                value={formData.semester}
                onChange={(e) => setFormData({ ...formData, semester: e.target.value })}
                className="w-full px-3.5 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
              >
                <option value="1st Semester">1st Semester</option>
                <option value="2nd Semester">2nd Semester</option>
              </select>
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

      {/* ================= STEP 3: Account Setup (S3) ================= */}
      {currentStep === 3 && (
        <form onSubmit={handleSubmit} className="space-y-4 animate-in fade-in duration-200">
          <div className="border-b border-gray-100 pb-2">
            <h3 className="text-sm font-bold text-[#09251C] flex items-center gap-2">
              <Lock className="w-4 h-4 text-[#A55704]" /> S3 — Student Account Setup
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
                placeholder="e.g. kelaniya_student"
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
                  aria-invalid={Boolean(fieldErrors.password)}
                  aria-describedby={fieldErrors.password ? 'student-password-error' : undefined}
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
              <FieldError id="student-password-error" message={fieldErrors.password} />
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

          <div className="pt-2 space-y-2">
            <label className="flex items-center gap-2 text-xs text-[#09251C] cursor-pointer">
              <input
                type="checkbox"
                checked={formData.enable2FA}
                onChange={(e) => setFormData({ ...formData, enable2FA: e.target.checked })}
                className="w-4 h-4 rounded text-[#09251C] border-gray-300 focus:ring-[#09251C]"
              />
              <span className="font-semibold">Enable Two-Factor Authentication</span>
            </label>

            <label className="flex items-center gap-2 text-xs text-[#09251C] cursor-pointer">
              <input
                type="checkbox"
                required
                checked={formData.agreeTerms}
                onChange={(e) => setFormData({ ...formData, agreeTerms: e.target.checked })}
                className="w-4 h-4 rounded text-[#09251C] border-gray-300 focus:ring-[#09251C]"
              />
              <span>
                I agree to <strong className="text-[#09251C]">Terms & Conditions</strong> and student boarding rules.
              </span>
            </label>
          </div>

          <div className="pt-4 flex justify-between items-center">
            <button
              type="button"
              onClick={handleBack}
              className="px-5 py-2.5 rounded-xl border border-[#E8D8C5] text-[#09251C] text-xs font-bold hover:bg-gray-100 transition-colors flex items-center gap-1.5 cursor-pointer"
            >
              <ArrowLeft className="w-3.5 h-3.5" /> Back
            </button>
            <Button
              type="submit"
              variant="primary"
              size="lg"
              className="font-bold shadow-sm"
              loading={loading}
            >
              Complete Registration & Enter Portal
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
        initialResendCooldown={emailDeliveryRetry ? 0 : 60}
        deliveryNotice={emailDeliveryRetry
          ? 'The account was created, but the first email could not be delivered. Check the email configuration, then resend the code here.'
          : ''}
        submitLabel="Verify & Continue"
      />
    </div>
  );
};

export default StudentRegistrationForm;
