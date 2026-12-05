import React from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import Button from '../../components/common/Button';
import { ShieldAlert, ArrowRight } from 'lucide-react';

export const Unauthorized = () => {
  const navigate = useNavigate();
  const { user } = useAuth();

  const handleReturn = () => {
    if (!user) navigate('/login');
    else if (user.role === 'student') navigate('/student/dashboard');
    else if (user.role === 'owner') navigate('/owner/dashboard');
    else if (user.role === 'admin') navigate('/admin/dashboard');
    else navigate('/');
  };

  return (
    <div className="min-h-[70vh] flex flex-col items-center justify-center text-center px-4">
      <div className="w-16 h-16 rounded-3xl bg-rose-50 text-rose-600 flex items-center justify-center mb-4">
        <ShieldAlert className="w-8 h-8" />
      </div>
      <h1 className="text-3xl font-extrabold text-[#09251C]">Unauthorized Access</h1>
      <p className="text-xs text-[#647168] mt-2 max-w-md leading-relaxed">
        Your current account role (<strong>{user?.role || 'Guest'}</strong>) does not have permission to access this module.
      </p>
      <div className="mt-6">
        <Button variant="primary" size="md" icon={ArrowRight} onClick={handleReturn}>
          Back to Authorized Dashboard
        </Button>
      </div>
    </div>
  );
};

export default Unauthorized;
