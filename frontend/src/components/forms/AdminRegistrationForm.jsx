import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { AlertCircle, ArrowRight, Lock, ShieldCheck } from 'lucide-react';
import Button from '../common/Button';
import FieldError from '../common/FieldError';
import { isEmail, isTrimmedRequired, getApiFieldErrors, getApiErrorMessage } from '../../utils/validation';

export const AdminRegistrationForm = () => {
  const { login, logout } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const [fieldErrors, setFieldErrors] = useState({});

  const handleSignIn = async (event) => {
    event.preventDefault();
    if (loading) return;
    setError('');
    setFieldErrors({});
    if (!isTrimmedRequired(email) || !isTrimmedRequired(password)) {
      setError('Please provide both your email address and password.');
      return;
    }
    if (!isEmail(email)) {
      setFieldErrors({ email: 'Enter a valid email address.' });
      setError('Check the highlighted field.');
      return;
    }
    setLoading(true);
    try {
      const user = await login(email, password);
      if (user.role !== 'admin') {
        await logout();
        throw new Error('This account is not authorized for administrator access.');
      }
      navigate('/admin/dashboard');
    } catch (signInError) {
      const mapped = getApiFieldErrors(signInError);
      setFieldErrors(mapped);
      setError(Object.keys(mapped).length ? 'Check the highlighted fields.' : getApiErrorMessage(signInError, 'Administrator sign-in failed.'));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="p-4 rounded-2xl bg-[#F8EADC]/70 border border-[#09251C]/20 flex items-start gap-3">
        <div className="w-10 h-10 rounded-xl bg-[#09251C] text-white flex items-center justify-center shrink-0">
          <ShieldCheck className="w-5 h-5 text-[#A55704]" />
        </div>
        <div className="space-y-1">
          <div className="font-bold text-sm text-[#09251C]">Administrator sign-in</div>
          <p className="text-xs text-[#647168] leading-relaxed">
            Administrator accounts are provisioned through the secure backend process. Sign in with your assigned email and password.
          </p>
        </div>
      </div>

      {error && (
        <div className="p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-start gap-2.5">
          <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
          <span>{error}</span>
        </div>
      )}

      <form onSubmit={handleSignIn} className="space-y-4">
        <div>
          <label htmlFor="admin-email" className="block text-xs font-bold text-[#09251C] mb-1">
            Administrator email
          </label>
          <input
            id="admin-email"
            type="email"
            autoComplete="username"
            required
            value={email}
            onChange={(event) => setEmail(event.target.value)}
            className="w-full px-3.5 py-2.5 text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
          />
          <FieldError id="admin-email-error" message={fieldErrors.email} />
        </div>

        <div>
          <label htmlFor="admin-password" className="block text-xs font-bold text-[#09251C] mb-1">
            Password
          </label>
          <div className="relative">
            <Lock className="w-4 h-4 text-[#647168] absolute left-3 top-3" />
            <input
              id="admin-password"
              type="password"
              autoComplete="current-password"
              required
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              className="w-full pl-9 pr-3.5 py-2.5 text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
            />
          </div>
        </div>

        <Button
          type="submit"
          variant="primary"
          size="lg"
          className="w-full justify-center font-bold"
          loading={loading}
        >
          <span>Sign in securely</span>
          <ArrowRight className="w-4 h-4" />
        </Button>
      </form>
    </div>
  );
};

export default AdminRegistrationForm;
