import React from 'react';
import { Routes, Route, Navigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

// Layouts
import PublicLayout from '../layouts/PublicLayout';
import StudentLayout from '../layouts/StudentLayout';
import OwnerLayout from '../layouts/OwnerLayout';
import AdminLayout from '../layouts/AdminLayout';

// Public Pages
import LandingPage from '../pages/public/LandingPage';
import LoginPage from '../pages/public/LoginPage';
import RegisterPage from '../pages/public/RegisterPage';
import Unauthorized from '../pages/public/Unauthorized';
import NotFound from '../pages/public/NotFound';
import RegistrationPayment from '../pages/auth/RegistrationPayment';
import RegistrationPaymentSuccess from '../pages/auth/RegistrationPaymentSuccess';

// Student Pages
import StudentDashboard from '../pages/student/StudentDashboard';
import FindBoarding from '../pages/student/FindBoarding';
import PropertyDetails from '../pages/student/PropertyDetails';
import PropertyComparison from '../pages/student/PropertyComparison';
import Favorites from '../pages/student/Favorites';
import BookingManagement from '../pages/student/BookingManagement';
import PaymentInterface from '../pages/student/PaymentInterface';
import ReviewsAndComplaints from '../pages/student/ReviewsAndComplaints';
import Notifications from '../pages/student/Notifications';
import AiBoardingAssistant from '../pages/student/AiBoardingAssistant';

// House Owner Pages
import OwnerDashboard from '../pages/owner/OwnerDashboard';
import PropertyManagement from '../pages/owner/PropertyManagement';
import RoomsAvailability from '../pages/owner/RoomsAvailability';
import BookingRequests from '../pages/owner/BookingRequests';
import OwnerPayments from '../pages/owner/OwnerPayments';
import OwnerVerification from '../pages/owner/OwnerVerification';
import OwnerComplaints from '../pages/owner/OwnerComplaints';
import OwnerProfile from '../pages/owner/OwnerProfile';

// Administrator Pages
import AdminDashboard from '../pages/admin/AdminDashboard';
import StudentManagement from '../pages/admin/StudentManagement';
import OwnerManagement from '../pages/admin/OwnerManagement';
import VerificationManagement from '../pages/admin/VerificationManagement';
import PropertyAdminManagement from '../pages/admin/PropertyAdminManagement';
import BookingPaymentMonitoring from '../pages/admin/BookingPaymentMonitoring';
import ComplaintsManagement from '../pages/admin/ComplaintsManagement';
import AuditLogs from '../pages/admin/AuditLogs';
import AdminSettings from '../pages/admin/AdminSettings';

// Route Guard Component
const ProtectedRoute = ({ allowedRoles, children }) => {
  const { isAuthenticated, user, loading } = useAuth();

  if (loading) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-[#F8EADC]">
        <div className="w-8 h-8 border-3 border-[#09251C] border-t-transparent rounded-full animate-spin" />
      </div>
    );
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  if (allowedRoles && user && !allowedRoles.includes(user.role)) {
    return <Navigate to="/unauthorized" replace />;
  }

  return children;
};

export const AppRoutes = () => {
  return (
    <Routes>
      {/* 1. Public Routes */}
      <Route element={<PublicLayout />}>
        <Route path="/" element={<LandingPage />} />
        <Route path="/unauthorized" element={<Unauthorized />} />
      </Route>

      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />
      <Route path="/register/student" element={<RegisterPage />} />
      <Route path="/register/owner" element={<RegisterPage />} />
      <Route path="/register/admin" element={<Navigate to="/login" replace />} />
      <Route path="/registration-payment" element={<RegistrationPayment />} />
      <Route path="/registration-payment/success" element={<RegistrationPaymentSuccess />} />

      {/* 2. Student Portal Routes */}
      <Route
        path="/student"
        element={
          <ProtectedRoute allowedRoles={['student', 'admin']}>
            <StudentLayout />
          </ProtectedRoute>
        }
      >
        <Route index element={<Navigate to="/student/dashboard" replace />} />
        <Route path="dashboard" element={<StudentDashboard />} />
        <Route path="find" element={<FindBoarding />} />
        <Route path="properties/:id" element={<PropertyDetails />} />
        <Route path="compare" element={<PropertyComparison />} />
        <Route path="favorites" element={<Favorites />} />
        <Route path="bookings" element={<BookingManagement />} />
        <Route path="payments" element={<PaymentInterface />} />
        <Route path="reviews-complaints" element={<ReviewsAndComplaints />} />
        <Route path="notifications" element={<Notifications />} />
        <Route path="ai-assistant" element={<AiBoardingAssistant />} />
      </Route>

      {/* 3. House Owner Portal Routes */}
      <Route
        path="/owner"
        element={
          <ProtectedRoute allowedRoles={['owner', 'admin']}>
            <OwnerLayout />
          </ProtectedRoute>
        }
      >
        <Route index element={<Navigate to="/owner/dashboard" replace />} />
        <Route path="dashboard" element={<OwnerDashboard />} />
        <Route path="properties" element={<PropertyManagement />} />
        <Route path="properties/new" element={<PropertyManagement />} />
        <Route path="rooms" element={<RoomsAvailability />} />
        <Route path="booking-requests" element={<BookingRequests />} />
        <Route path="payments" element={<OwnerPayments />} />
        <Route path="verification" element={<OwnerVerification />} />
        <Route path="notifications" element={<Notifications />} />
        <Route path="complaints" element={<OwnerComplaints />} />
        <Route path="profile" element={<OwnerProfile />} />
      </Route>

      {/* 4. Administrator Portal Routes */}
      <Route
        path="/admin"
        element={
          <ProtectedRoute allowedRoles={['admin']}>
            <AdminLayout />
          </ProtectedRoute>
        }
      >
        <Route index element={<Navigate to="/admin/dashboard" replace />} />
        <Route path="dashboard" element={<AdminDashboard />} />
        <Route path="students" element={<StudentManagement />} />
        <Route path="owners" element={<OwnerManagement />} />
        <Route path="verification" element={<VerificationManagement />} />
        <Route path="properties" element={<PropertyAdminManagement />} />
        <Route path="monitoring" element={<BookingPaymentMonitoring />} />
        <Route path="complaints" element={<ComplaintsManagement />} />
        <Route path="audit-logs" element={<AuditLogs />} />
        <Route path="notifications" element={<Notifications />} />
        <Route path="settings" element={<AdminSettings />} />
      </Route>

      {/* 5. Fallback 404 Route */}
      <Route
        path="*"
        element={
          <PublicLayout>
            <NotFound />
          </PublicLayout>
        }
      />
    </Routes>
  );
};

export default AppRoutes;
