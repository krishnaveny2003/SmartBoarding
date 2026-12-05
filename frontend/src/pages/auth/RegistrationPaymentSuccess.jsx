import React, { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { AlertCircle, CheckCircle2, Clock } from 'lucide-react';
import Button from '../../components/common/Button';
import paymentService from '../../services/paymentService';

export const RegistrationPaymentSuccess = () => {
  const [searchParams] = useSearchParams();
  const sessionId = searchParams.get('session_id');
  const [status, setStatus] = useState('PENDING');
  const [paymentReference, setPaymentReference] = useState('');
  const [registrationRole, setRegistrationRole] = useState('');
  const [registrationEmail, setRegistrationEmail] = useState('');
  const [emailVerified, setEmailVerified] = useState(false);
  const [error, setError] = useState('');
  const [checking, setChecking] = useState(true);

  useEffect(() => {
    let active = true;
    const verify = async () => {
      if (!sessionId) {
        setError('The Stripe checkout session reference is missing.');
        setChecking(false);
        return;
      }
      try {
        for (let attempt = 0; attempt < 5; attempt += 1) {
          const result = await paymentService.getRegistrationPaymentStatus(sessionId);
          if (!active) return;
          setStatus(result.status);
          setPaymentReference(result.paymentReference || '');
          setRegistrationRole(result.registrationRole || '');
          setRegistrationEmail(result.email || '');
          setEmailVerified(Boolean(result.emailVerified));
          if (result.status !== 'PENDING') break;
          await new Promise((resolve) => setTimeout(resolve, 1500));
        }
      } catch (verificationError) {
        if (active) setError(verificationError.message || 'Payment status could not be verified.');
      } finally {
        if (active) setChecking(false);
      }
    };
    verify();
    return () => {
      active = false;
    };
  }, [sessionId]);

  const paid = status === 'PAID';
  const cancelled = status === 'CANCELLED' || status === 'FAILED';
  const ownerNeedsOtp = paid && registrationRole === 'OWNER' && !emailVerified;

  useEffect(() => {
    if (!paid) return;
    sessionStorage.setItem('pendingRegistrationEmail', registrationEmail);
    sessionStorage.setItem('pendingRegistrationRole', registrationRole);
    if (!ownerNeedsOtp) {
      sessionStorage.removeItem('pendingRegistrationEmail');
      sessionStorage.removeItem('pendingRegistrationRole');
    }
  }, [paid, registrationEmail, registrationRole, ownerNeedsOtp]);

  return (
    <main className="min-h-screen bg-[#F8EADC] px-4 py-12 flex items-center justify-center">
      <section className="w-full max-w-lg rounded-3xl border border-[#E8D8C5] bg-white p-7 sm:p-9 text-center shadow-sm">
        <div className="mx-auto mb-5 flex h-14 w-14 items-center justify-center rounded-2xl bg-[#F8EADC] text-[#09251C]">
          {paid
            ? <CheckCircle2 className="h-7 w-7" />
            : cancelled
              ? <AlertCircle className="h-7 w-7 text-rose-600" />
              : <Clock className="h-7 w-7" />}
        </div>
        <h1 className="text-2xl font-black text-[#09251C]">
          {paid ? 'Registration payment confirmed' : cancelled ? 'Registration payment not completed' : 'Verifying your payment'}
        </h1>
        <p className="mt-2 text-sm text-[#647168]">
          {paid
            ? ownerNeedsOtp
              ? 'Your owner registration fee is confirmed. Verify your email, then submit your documents for administrator review.'
              : 'Your registration payment is confirmed. You can now sign in.'
            : cancelled
              ? 'Your account has not been activated. You can retry the registration payment.'
              : checking
                ? 'Stripe is confirming the payment securely. This page never activates an account on its own.'
                : 'Payment confirmation is still pending. Your account remains inactive until Stripe confirms it.'}
        </p>
        {error && <p role="alert" className="mt-4 text-sm text-rose-700">{error}</p>}
        {paid && paymentReference && (
          <p className="mt-4 text-xs text-[#647168]">
            Payment reference: <strong className="font-mono text-[#09251C]">{paymentReference}</strong>
          </p>
        )}
        <div className="mt-6 flex justify-center gap-3">
          {paid ? (
            <Button
              onClick={() => {
                if (ownerNeedsOtp && registrationEmail) {
                  window.location.assign(
                    `/register/owner?payment=success&email=${encodeURIComponent(registrationEmail)}`,
                  );
                } else {
                  window.location.assign('/login');
                }
              }}
            >
              {ownerNeedsOtp ? 'Continue to email verification' : 'Continue to sign in'}
            </Button>
          ) : cancelled ? (
            <Button onClick={() => { window.location.assign('/registration-payment?payment=cancelled'); }}>
              Retry payment
            </Button>
          ) : (
            <Button variant="outline" onClick={() => window.location.reload()} disabled={checking}>
              Check again
            </Button>
          )}
        </div>
      </section>
    </main>
  );
};

export default RegistrationPaymentSuccess;
