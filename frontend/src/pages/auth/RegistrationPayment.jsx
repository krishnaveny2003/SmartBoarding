import React, { useState } from 'react';
import { Link, useLocation, useSearchParams } from 'react-router-dom';
import { AlertCircle, CreditCard, ShieldCheck } from 'lucide-react';
import Button from '../../components/common/Button';
import paymentService from '../../services/paymentService';

export const RegistrationPayment = () => {
  const [searchParams] = useSearchParams();
  const location = useLocation();
  const [email, setEmail] = useState(
    searchParams.get('email') || sessionStorage.getItem('pendingRegistrationEmail') || '',
  );
  const [password, setPassword] = useState('');
  const [error, setError] = useState(location.state?.error || '');
  const [loading, setLoading] = useState(false);
  const wasCancelled = searchParams.get('payment') === 'cancelled';
  const isOwnerRegistration = sessionStorage.getItem('pendingRegistrationRole') === 'OWNER';

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError('');
    setLoading(true);
    try {
      sessionStorage.setItem('pendingRegistrationEmail', email.trim());
      const checkout = await paymentService.createRegistrationCheckout(email.trim(), password);
      if (!checkout.checkoutUrl) {
        throw new Error('Stripe did not return a registration checkout URL.');
      }
      window.location.assign(checkout.checkoutUrl);
    } catch (checkoutError) {
      setError(checkoutError.message || 'Unable to start registration payment.');
      setLoading(false);
    }
  };

  if (!isOwnerRegistration) {
    return (
      <main className="min-h-screen bg-[#F8EADC] px-4 py-12 flex items-center justify-center">
        <section className="w-full max-w-lg rounded-3xl border border-[#E8D8C5] bg-white p-7 sm:p-9 text-center shadow-sm">
          <h1 className="text-2xl font-black text-[#09251C]">Student registration is free</h1>
          <p className="mt-2 text-sm text-[#647168]">
            Verify your email to activate your student account. No registration payment is required.
          </p>
          <Link to="/login" className="mt-6 inline-flex rounded-xl bg-[#09251C] px-5 py-3 text-sm font-bold text-white">
            Go to sign in
          </Link>
        </section>
      </main>
    );
  }

  return (
    <main className="min-h-screen bg-[#F8EADC] px-4 py-12 flex items-center justify-center">
      <section className="w-full max-w-lg rounded-3xl border border-[#E8D8C5] bg-white p-7 sm:p-9 shadow-sm">
        <div className="mx-auto mb-5 flex h-14 w-14 items-center justify-center rounded-2xl bg-[#F8EADC] text-[#09251C]">
          {wasCancelled ? <AlertCircle className="h-7 w-7" /> : <CreditCard className="h-7 w-7" />}
        </div>
        <h1 className="text-center text-2xl font-black text-[#09251C]">
          {wasCancelled
            ? 'Payment was cancelled'
            : `Complete ${isOwnerRegistration ? 'owner' : 'student'} registration`}
        </h1>
        <p className="mt-2 text-center text-sm text-[#647168]">
          {wasCancelled
            ? 'Your account remains pending. Retry securely through Stripe Checkout when ready.'
            : `Complete the LKR 250 ${isOwnerRegistration ? 'owner' : 'student'} registration fee through Stripe Checkout.`}
        </p>

        {error && (
          <div role="alert" className="mt-5 flex gap-2 rounded-xl border border-rose-200 bg-rose-50 p-3 text-sm text-rose-800">
            <AlertCircle className="h-4 w-4 shrink-0" />
            <span>{error}</span>
          </div>
        )}

        <div className="mt-6 rounded-2xl bg-[#F8EADC] p-4 text-sm">
          <div className="flex items-center justify-between">
            <span className="text-[#647168]">{isOwnerRegistration ? 'Owner registration fee' : 'Student registration fee'}</span>
            <strong className="text-[#09251C]">LKR 250.00</strong>
          </div>
          <p className="mt-2 flex items-center gap-1.5 text-xs text-[#647168]">
            <ShieldCheck className="h-3.5 w-3.5 text-[#09251C]" />
            Card details are entered only on Stripe's hosted checkout page.
          </p>
        </div>

        <form onSubmit={handleSubmit} className="mt-6 space-y-4">
          <label className="block text-xs font-bold text-[#09251C]">
            Registration email
            <input
              type="email"
              required
              autoComplete="email"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              className="mt-1.5 w-full rounded-xl border border-[#E8D8C5] bg-white px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-[#09251C]"
            />
          </label>
          <label className="block text-xs font-bold text-[#09251C]">
            Registration password
            <input
              type="password"
              required
              autoComplete="current-password"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              className="mt-1.5 w-full rounded-xl border border-[#E8D8C5] bg-white px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-[#09251C]"
            />
          </label>
          <Button type="submit" disabled={loading} className="w-full justify-center">
            {loading ? 'Connecting to Stripe...' : 'Continue to Stripe Checkout'}
          </Button>
        </form>

        <p className="mt-5 text-center text-xs text-[#647168]">
          Already completed payment? <Link to="/login" className="font-bold text-[#09251C] hover:underline">Sign in</Link>
        </p>
      </section>
    </main>
  );
};

export default RegistrationPayment;
