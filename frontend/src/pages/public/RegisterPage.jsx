import React, { useState, useEffect } from 'react';
import { Link, useSearchParams, useLocation, useNavigate } from 'react-router-dom';
import {
  GraduationCap,
  Building,
  Home,
  CheckCircle2,
  Layers,
  ArrowRight,
  ShieldCheck,
} from 'lucide-react';
import StudentRegistrationForm from '../../components/forms/StudentRegistrationForm';
import OwnerRegistrationForm from '../../components/forms/OwnerRegistrationForm';
import BrandWordmark from '../../components/common/BrandWordmark';

export const RegisterPage = () => {
  const [searchParams, setSearchParams] = useSearchParams();
  const location = useLocation();
  const navigate = useNavigate();

  // Determine initial role from pathname or query param
  const getInitialRole = () => {
    if (location.pathname.includes('/student')) return 'student';
    if (location.pathname.includes('/owner')) return 'owner';

    const paramRole = searchParams.get('role') || searchParams.get('tab');
    if (paramRole === 'owner' || paramRole === 'student') {
      return paramRole;
    }
    return 'student';
  };

  const [activeRole, setActiveRole] = useState(getInitialRole());

  useEffect(() => {
    const role = getInitialRole();
    setActiveRole(role);
  }, [location.pathname, searchParams]);

  const handleRoleChange = (role) => {
    setActiveRole(role);
    setSearchParams({ role });
  };

  const roleMeta = {
    student: {
      title: 'University of Kelaniya Student Registration',
      subtitle: 'Create your undergraduate profile to discover and reserve verified boarding near University of Kelaniya campus (Dalugama, Kiribathgoda, Waragoda).',
      icon: GraduationCap,
      badge: 'For Kelaniya Undergraduates',
      color: 'bg-[#09251C]',
    },
    owner: {
      title: 'House Owner Registration',
      subtitle: 'Register your boarding property near University of Kelaniya, submit CEB electricity bill verification, and host student tenants.',
      icon: Building,
      badge: 'For Boarding Owners & Landlords',
      color: 'bg-[#09251C]',
    },
  };

  const currentMeta = roleMeta[activeRole] || roleMeta.student;

  return (
    <div className="min-h-screen py-10 px-4 sm:px-6 lg:px-8 bg-[#F8EADC]">
      <div className="max-w-4xl mx-auto space-y-6">
        {/* Top bar with back to home */}
        <div className="flex flex-col sm:flex-row items-center justify-between gap-4 pb-2 border-b border-[#E8D8C5]">
          <Link to="/" className="inline-flex items-center gap-2 group">
            <div className="w-9 h-9 rounded-xl bg-[#09251C] flex items-center justify-center text-white shadow-xs group-hover:scale-105 transition-transform">
              <Home className="w-4 h-4 text-[#A55704]" />
            </div>
            <div>
              <BrandWordmark className="text-xl" />
              <span className="text-[10px] ml-1.5 font-bold uppercase tracking-wider px-1.5 py-0.5 rounded-md bg-[#F8EADC] text-[#09251C]">
                LK
              </span>
            </div>
          </Link>

          <div className="flex items-center gap-3">
            <Link
              to="/login"
              className="text-xs font-bold text-[#09251C] hover:underline"
            >
              Already registered? Sign In
            </Link>
          </div>
        </div>

        {/* Header Title Section */}
        <div className="text-center max-w-2xl mx-auto pt-2 pb-2">
          <div className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-[#F8EADC] text-[#09251C] text-xs font-bold mb-2">
            <Layers className="w-3.5 h-3.5 text-[#A55704]" /> Role Selection
          </div>
          <h1 className="text-3xl sm:text-4xl font-extrabold text-[#09251C] tracking-tight">
            Create Your <BrandWordmark className="text-3xl sm:text-4xl align-baseline" /> Account
          </h1>
          <p className="text-xs sm:text-sm text-[#647168] mt-2">
            This platform is dedicated exclusively for <strong>University of Kelaniya</strong> students and verified accommodation owners.
          </p>
        </div>

        {/* 2-Role Interactive Segmented Switcher (Admin registers via hardcoded credentials) */}
        <div className="grid grid-cols-1 md:grid-cols-2 gap-3 p-1.5 bg-[#FFFDFC] rounded-3xl border border-[#E8D8C5] shadow-[0_10px_30px_rgba(9,37,28,.07)]">
          {/* 1. Student Role */}
          <button
            type="button"
            onClick={() => handleRoleChange('student')}
            className={`p-4 rounded-2xl text-left transition-all cursor-pointer relative ${
              activeRole === 'student'
                ? 'bg-[#09251C] text-white shadow-md'
                : 'bg-[#F8EADC] text-[#09251C] hover:bg-gray-100 border border-transparent'
            }`}
          >
            <div className="flex items-center justify-between mb-2">
              <div
                className={`w-10 h-10 rounded-xl flex items-center justify-center ${
                  activeRole === 'student'
                    ? 'bg-white/15 text-[#A55704]'
                    : 'bg-[#F8EADC] text-[#09251C]'
                }`}
              >
                <GraduationCap className="w-5 h-5" />
              </div>
              <span
                className={`text-[10px] font-bold px-2 py-0.5 rounded-full ${
                  activeRole === 'student'
                    ? 'bg-white/20 text-white'
                    : 'bg-emerald-50 text-emerald-700'
                }`}
              >
                Undergraduate
              </span>
            </div>
            <div className="font-extrabold text-sm sm:text-base">University of Kelaniya Student</div>
            <div
              className={`text-xs mt-1 leading-relaxed ${
                activeRole === 'student' ? 'text-white/80' : 'text-[#647168]'
              }`}
            >
              Search gender-compatible boarding in Dalugama & Kiribathgoda, reserve rooms, and calculate campus distance.
            </div>
          </button>

          {/* 2. House Owner Role */}
          <button
            type="button"
            onClick={() => handleRoleChange('owner')}
            className={`p-4 rounded-2xl text-left transition-all cursor-pointer relative ${
              activeRole === 'owner'
                ? 'bg-[#09251C] text-white shadow-md'
                : 'bg-[#F8EADC] text-[#09251C] hover:bg-gray-100 border border-transparent'
            }`}
          >
            <div className="flex items-center justify-between mb-2">
              <div
                className={`w-10 h-10 rounded-xl flex items-center justify-center ${
                  activeRole === 'owner'
                    ? 'bg-white/15 text-[#A55704]'
                    : 'bg-[#F8EADC] text-[#09251C]'
                }`}
              >
                <Building className="w-5 h-5" />
              </div>
              <span
                className={`text-[10px] font-bold px-2 py-0.5 rounded-full ${
                  activeRole === 'owner'
                    ? 'bg-white/20 text-white'
                    : 'bg-amber-50 text-amber-700'
                }`}
              >
                Host / Landlord
              </span>
            </div>
            <div className="font-extrabold text-sm sm:text-base">House / Boarding Owner</div>
            <div
              className={`text-xs mt-1 leading-relaxed ${
                activeRole === 'owner' ? 'text-white/80' : 'text-[#647168]'
              }`}
            >
              List boarding rooms near Kelaniya campus, upload CEB utility bill for verification, and receive bookings.
            </div>
          </button>
        </div>

        {/* Admin login hint */}
        <div className="flex items-center justify-between px-4 py-2.5 rounded-2xl bg-[#F8EADC]/80 border border-[#09251C]/15 text-xs text-[#09251C]">
          <div className="flex items-center gap-2">
            <ShieldCheck className="w-4 h-4 text-[#A55704]" />
            <span>Are you a <strong>System Administrator</strong>?</span>
          </div>
          <Link to="/login" className="font-bold underline hover:text-[#061913]">
            Sign in with Administrator Credentials →
          </Link>
        </div>

        {/* Registration Form Card */}
        <div className="bg-white rounded-3xl p-6 sm:p-10 border border-[#E8D8C5] shadow-xl">
          {/* Card Meta Banner */}
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-6 mb-6 border-b border-[#E8D8C5]">
            <div>
              <span className="text-[11px] font-bold uppercase tracking-wider text-[#A55704] bg-[#09251C] px-3 py-1 rounded-full">
                {currentMeta.badge}
              </span>
              <h2 className="text-2xl font-extrabold text-[#09251C] mt-2">
                {currentMeta.title}
              </h2>
              <p className="text-xs text-[#647168] mt-1 max-w-xl">
                {currentMeta.subtitle}
              </p>
            </div>

            <div className="hidden sm:flex items-center gap-2 px-3 py-1.5 rounded-xl bg-[#F8EADC] border border-[#E8D8C5] text-xs text-[#647168]">
              <span className="w-2 h-2 rounded-full bg-emerald-500" />
              <span>SSL 256-bit Encrypted</span>
            </div>
          </div>

          {/* Render Active Form */}
          {activeRole === 'student' && <StudentRegistrationForm />}
          {activeRole === 'owner' && <OwnerRegistrationForm />}

          {/* Footer note */}
          <div className="text-center text-xs text-[#647168] pt-8 border-t border-[#E8D8C5] mt-8 flex flex-col sm:flex-row items-center justify-between gap-3">
            <span>
              Already have an account?{' '}
              <Link to="/login" className="font-bold text-[#09251C] hover:underline">
                Sign In to Portal
              </Link>
            </span>
            <span className="text-[11px] text-gray-400">
              University of Kelaniya Student Boarding Network
            </span>
          </div>
        </div>
      </div>
    </div>
  );
};

export default RegisterPage;
