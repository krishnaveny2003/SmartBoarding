import React from 'react';
import { useNavigate } from 'react-router-dom';
import Button from '../../components/common/Button';
import { AlertCircle, Home } from 'lucide-react';

export const NotFound = () => {
  const navigate = useNavigate();

  return (
    <div className="min-h-[70vh] flex flex-col items-center justify-center text-center px-4">
      <div className="w-16 h-16 rounded-3xl bg-[#F3D2AF] text-[#A55704] flex items-center justify-center mb-4">
        <AlertCircle className="w-8 h-8" />
      </div>
      <h1 className="text-3xl font-extrabold text-[#09251C]">404 - Page Not Found</h1>
      <p className="text-xs text-[#647168] mt-2 max-w-sm">
        The page you are looking for does not exist or has been relocated to another university portal section.
      </p>
      <div className="mt-6 flex gap-3">
        <Button variant="primary" size="md" icon={Home} onClick={() => navigate('/')}>
          Return Home
        </Button>
      </div>
    </div>
  );
};

export default NotFound;
