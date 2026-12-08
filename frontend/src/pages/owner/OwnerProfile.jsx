import React, { useEffect, useState } from 'react';
import { useAuth } from '../../context/AuthContext';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import { AlertCircle, CheckCircle2, User } from 'lucide-react';
import complaintService from '../../services/complaintService';
import FieldError from '../../components/common/FieldError';
import { isSriLankanPhone, isTrimmedRequired, validateTextLength, getApiFieldErrors, getApiErrorMessage } from '../../utils/validation';

const emptyForm = {
  fullName: '',
  email: '',
  phone: '',
  nicNumber: '',
  address: '',
};

export const OwnerProfile = () => {
  const { loadMyProfile, updateMyProfile } = useAuth();
  const [form, setForm] = useState(emptyForm);
  const [account, setAccount] = useState(null);
  const [verificationStatus, setVerificationStatus] = useState(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [warningExplanation, setWarningExplanation] = useState('');
  const [warning, setWarning] = useState(null);

  useEffect(() => {
    const loadProfile = async () => {
      try {
        const profile = await loadMyProfile();
        setAccount(profile.user);
        setVerificationStatus(profile.owner?.verificationStatus);
        setWarning(profile.owner?.complaintWarningAt ? profile.owner : null);
        setWarningExplanation(profile.owner?.complaintWarningExplanation || '');
        setForm({
          fullName: profile.user.fullName || '',
          email: profile.user.email || '',
          phone: profile.user.phone || '',
          nicNumber: profile.owner?.nicNumber || '',
          address: profile.owner?.address || '',
        });
      } catch (loadError) {
        setError(loadError.message || 'Unable to load your profile.');
      } finally {
        setLoading(false);
      }
    };
    loadProfile();
  }, [loadMyProfile]);

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (saving) return;
    setFieldErrors({});
    const nextErrors = {};
    if (!isTrimmedRequired(form.fullName)) nextErrors.fullName = 'Full name is required.';
    if (!isSriLankanPhone(form.phone)) nextErrors.phone = 'Enter a supported Sri Lankan phone number.';
    if (!isTrimmedRequired(form.address)) nextErrors.address = 'Address is required.';
    if (Object.keys(nextErrors).length) { setFieldErrors(nextErrors); setError('Please correct the highlighted fields.'); return; }
    setSaving(true);
    setError('');
    setSuccess('');
    try {
      const profile = await updateMyProfile({
        fullName: form.fullName,
        phone: form.phone,
        address: form.address,
      });
      setAccount(profile.user);
      setVerificationStatus(profile.owner?.verificationStatus);
      setForm({
        fullName: profile.user.fullName || '',
        email: profile.user.email || '',
        phone: profile.user.phone || '',
        nicNumber: profile.owner?.nicNumber || '',
        address: profile.owner?.address || '',
      });
      setSuccess('Profile updated.');
    } catch (saveError) {
      const mapped = getApiFieldErrors(saveError);
      setFieldErrors(mapped);
      setError(Object.keys(mapped).length ? 'Please correct the highlighted fields.' : getApiErrorMessage(saveError, 'Unable to update your profile.'));
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return <div className="py-16 text-center text-sm text-[#647168]">Loading profile…</div>;
  }

  return (
    <div className="space-y-6 pb-16 max-w-4xl mx-auto">
      <div>
        <h1 className="text-2xl font-black text-[#09251C] tracking-tight">
          House Owner Account Profile
        </h1>
        <p className="text-xs text-[#647168] mt-0.5">
          View your account status and update your name, phone number, and address.
        </p>
      </div>

      {error && (
        <div className="p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-start gap-2.5">
          <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
          <span>{error}</span>
        </div>
      )}
      {success && (
        <div className="p-3.5 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs flex items-center gap-2.5">
          <CheckCircle2 className="w-4 h-4 shrink-0" />
          <span>{success}</span>
        </div>
      )}

      {warning && (
        <div className="bg-white rounded-3xl p-6 border border-amber-200 shadow-xs space-y-3">
          <h3 className="text-sm font-bold text-amber-900">Complaint accountability warning</h3>
          <p className="text-xs text-[#647168]">{warning.complaintWarningReason}</p>
          {warning.complaintWarningExplanation ? (
            <p className="text-xs rounded-xl bg-emerald-50 border border-emerald-200 p-3 text-emerald-800">
              Submitted explanation: {warning.complaintWarningExplanation}
            </p>
          ) : (
            <form
              onSubmit={async (event) => {
                event.preventDefault();
                if (saving) return;
                setFieldErrors({});
                const explanationError = validateTextLength(warningExplanation, { required: true, min: 10, max: 2000, label: 'Warning explanation' });
                if (explanationError) { setFieldErrors({ warningExplanation: explanationError }); setError('Please correct the highlighted field.'); return; }
                setSaving(true);
                setError('');
                try {
                  await complaintService.submitWarningExplanation(warningExplanation);
                  setSuccess('Your warning explanation was submitted for admin review.');
                  setWarning({ ...warning, complaintWarningExplanation: warningExplanation });
                } catch (submitError) {
                  const mapped = getApiFieldErrors(submitError);
                  setFieldErrors(mapped);
                  setError(Object.keys(mapped).length ? 'Please correct the highlighted fields.' : getApiErrorMessage(submitError, 'Unable to submit your explanation.'));
                } finally {
                  setSaving(false);
                }
              }}
              className="space-y-2"
            >
              <label className="block text-xs font-bold text-[#09251C]">Owner explanation / appeal</label>
              <textarea
                required
                minLength={10}
                maxLength={3000}
                rows={4}
                value={warningExplanation}
                onChange={(event) => setWarningExplanation(event.target.value)}
                className="w-full rounded-xl border border-[#E8D8C5] px-3 py-2 text-xs"
              />
              <Button type="submit" variant="outline" size="sm" loading={saving}>
                Submit explanation
              </Button>
            </form>
          )}
        </div>
      )}

      <form onSubmit={handleSubmit} className="space-y-6">
        <div className="bg-white rounded-3xl p-6 sm:p-8 border border-[#E8D8C5] shadow-xs space-y-4">
          <div className="flex items-center justify-between pb-4 border-b border-[#E8D8C5]">
            <div className="flex items-center gap-3">
              {account?.profileImageUrl ? (
                <img
                  src={account.profileImageUrl}
                  alt={form.fullName}
                  className="w-12 h-12 rounded-full object-cover border"
                />
              ) : (
                <div className="w-12 h-12 rounded-full border bg-[#F8EADC] text-[#09251C] flex items-center justify-center">
                  <User className="w-5 h-5" />
                </div>
              )}
              <div>
                <h3 className="font-bold text-sm text-[#09251C]">{form.fullName}</h3>
                <div className="flex items-center gap-2 mt-0.5">
                  <Badge status={account?.status || 'Unknown'} />
                  {verificationStatus && <Badge status={verificationStatus} />}
                </div>
              </div>
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 text-xs">
            <div>
              <label htmlFor="owner-full-name" className="block font-bold text-[#09251C] mb-1">Full Name</label>
              <input
                id="owner-full-name"
                type="text"
                required
                minLength={2}
                maxLength={100}
                value={form.fullName}
                onChange={(event) => setForm({ ...form, fullName: event.target.value })}
                className="w-full px-3.5 py-2 text-xs rounded-xl border border-[#E8D8C5] focus:ring-1 focus:ring-[#09251C]"
              />
            </div>

            <div>
              <label htmlFor="owner-email" className="block font-bold text-[#09251C] mb-1">Email Address</label>
              <input
                id="owner-email"
                type="email"
                value={form.email}
                disabled
                className="w-full px-3.5 py-2 text-xs rounded-xl border border-[#E8D8C5] bg-gray-50 text-gray-500 cursor-not-allowed"
              />
            </div>

            <div>
              <label htmlFor="owner-phone" className="block font-bold text-[#09251C] mb-1">Mobile Phone Number</label>
              <input
                id="owner-phone"
                type="tel"
                required
                value={form.phone}
                onChange={(event) => setForm({ ...form, phone: event.target.value })}
                className="w-full px-3.5 py-2 text-xs rounded-xl border border-[#E8D8C5] focus:ring-1 focus:ring-[#09251C]"
              />
            </div>

            <div>
              <label htmlFor="owner-nic" className="block font-bold text-[#09251C] mb-1">NIC Reference</label>
              <input
                id="owner-nic"
                type="text"
                value={form.nicNumber}
                disabled
                className="w-full px-3.5 py-2 text-xs rounded-xl border border-[#E8D8C5] bg-gray-50 text-gray-500 cursor-not-allowed font-mono"
              />
            </div>

            <div className="sm:col-span-2">
              <label htmlFor="owner-address" className="block font-bold text-[#09251C] mb-1">Residential Address</label>
              <textarea
                id="owner-address"
                required
                maxLength={300}
                rows={3}
                value={form.address}
                onChange={(event) => setForm({ ...form, address: event.target.value })}
                className="w-full px-3.5 py-2 text-xs rounded-xl border border-[#E8D8C5] focus:ring-1 focus:ring-[#09251C]"
              />
            </div>
          </div>
        </div>

        <div className="flex justify-end">
          <Button type="submit" variant="primary" size="md" loading={saving}>
            Save profile
          </Button>
        </div>
      </form>
    </div>
  );
};

export default OwnerProfile;
