import React, { useState, useEffect } from 'react';
import { useAuth } from '../../context/AuthContext';
import verificationService from '../../services/verificationService';
import Badge from '../../components/common/Badge';
import Button from '../../components/common/Button';
import Modal from '../../components/common/Modal';
import FieldError from '../../components/common/FieldError';
import { validateFile, validateTextLength, getApiFieldErrors, getApiErrorMessage } from '../../utils/validation';
import {
  ShieldCheck,
  FileText,
  Upload,
  CheckCircle,
  AlertCircle,
  RotateCcw,
} from 'lucide-react';

export const OwnerVerification = () => {
  const { user } = useAuth();
  const [verification, setVerification] = useState(null);
  const [loadError, setLoadError] = useState('');
  const [evidenceUrls, setEvidenceUrls] = useState({});
  const [evidenceError, setEvidenceError] = useState('');

  const [resubmitModalOpen, setResubmitModalOpen] = useState(false);
  const [electricityAccount, setElectricityAccount] = useState('');
  const [newDocumentFile, setNewDocumentFile] = useState(null);
  const [newNicFile, setNewNicFile] = useState(null);
  const [newDeedFile, setNewDeedFile] = useState(null);
  const [newDocumentPreview, setNewDocumentPreview] = useState(null);
  const [newNicPreview, setNewNicPreview] = useState(null);
  const [newDeedPreview, setNewDeedPreview] = useState(null);
  const [submitting, setSubmitting] = useState(false);
  const [successMessage, setSuccessMessage] = useState('');
  const [formErrors, setFormErrors] = useState({});

  useEffect(() => {
    if (!user?.id) {
      setVerification(null);
      return undefined;
    }

    let active = true;
    verificationService.getVerificationByOwnerId(user.id)
      .then((data) => {
        if (!active) return;
        setVerification(data);
        setElectricityAccount(data?.electricityAccount || '');
        setLoadError('');
      })
      .catch((error) => {
        if (active) setLoadError(error.message);
      });

    return () => {
      active = false;
    };
  }, [user?.id]);

  useEffect(() => {
    let active = true;
    const objectUrls = [];
    setEvidenceUrls({});
    setEvidenceError('');

    const files = [
      ['bill', verification?.documentUrl],
      ['nic', verification?.nicImageUrl],
      ['deed', verification?.houseDeedUrl],
    ].filter(([, fileId]) => fileId);

    Promise.all(files.map(async ([name, fileId]) => {
      try {
        const blob = await verificationService.getVerificationFile(fileId);
        const url = URL.createObjectURL(blob);
        objectUrls.push(url);
        return [name, url, null];
      } catch (error) {
        return [name, null, error.message];
      }
    })).then((results) => {
      if (!active) return;
      setEvidenceUrls(Object.fromEntries(results.filter(([, url]) => url)));
      if (results.some(([, , error]) => error)) {
        setEvidenceError('One or more private evidence images could not be loaded.');
      }
    });

    return () => {
      active = false;
      objectUrls.forEach((url) => URL.revokeObjectURL(url));
    };
  }, [verification?.documentUrl, verification?.nicImageUrl, verification?.houseDeedUrl]);

  useEffect(() => {
    if (!newDocumentFile) {
      setNewDocumentPreview(null);
      return undefined;
    }
    const objectUrl = URL.createObjectURL(newDocumentFile);
    setNewDocumentPreview(objectUrl);
    return () => URL.revokeObjectURL(objectUrl);
  }, [newDocumentFile]);

  useEffect(() => {
    if (!newNicFile) {
      setNewNicPreview(null);
      return undefined;
    }
    const objectUrl = URL.createObjectURL(newNicFile);
    setNewNicPreview(objectUrl);
    return () => URL.revokeObjectURL(objectUrl);
  }, [newNicFile]);

  useEffect(() => {
    if (!newDeedFile) {
      setNewDeedPreview(null);
      return undefined;
    }
    const objectUrl = URL.createObjectURL(newDeedFile);
    setNewDeedPreview(objectUrl);
    return () => URL.revokeObjectURL(objectUrl);
  }, [newDeedFile]);

  const handleEvidenceChange = (e, setFile) => {
    const file = e.target.files[0];
    if (!file) return;
    const fileError = validateFile(file);
    if (fileError) {
      setFormErrors((previous) => ({ ...previous, document: fileError }));
      e.target.value = '';
      return;
    }
    setFile(file);
  };

  const handleResubmit = async (e) => {
    e.preventDefault();
    if (submitting) return;
    setFormErrors({});
    const accountError = validateTextLength(electricityAccount, { required: true, max: 80, label: 'Electricity account number' });
    if (accountError) { setFormErrors({ electricityAccount: accountError }); return; }
    if (!newDocumentFile) {
      setFormErrors({ document: 'Select a new utility bill image before submitting.' });
      return;
    }
    const isPendingUpdate = verification?.status === 'Pending';
    setSubmitting(true);
    try {
      const uploadRes = await verificationService.uploadVerificationDocument(newDocumentFile, 'utility-bills');
      if (!uploadRes?.url) {
        throw new Error('The server did not return the uploaded document reference.');
      }
      const nicUpload = newNicFile
        ? await verificationService.uploadVerificationDocument(newNicFile, 'nic')
        : null;
      const deedUpload = newDeedFile
        ? await verificationService.uploadVerificationDocument(newDeedFile, 'house-deeds')
        : null;
      if ((newNicFile && !nicUpload?.url) || (newDeedFile && !deedUpload?.url)) {
        throw new Error('The server did not return a reference for each uploaded image.');
      }

      const result = await verificationService.submitVerification({
        electricityAccount,
        documentUrl: uploadRes.url,
        ...(nicUpload?.url ? { nicImageUrl: nicUpload.url } : {}),
        ...(deedUpload?.url ? { houseDeedUrl: deedUpload.url } : {}),
      });

      setVerification(result);
      setSuccessMessage(isPendingUpdate
        ? 'Verification updated successfully. It remains pending administrator review.'
        : `Verification ${verification ? 'resubmitted' : 'submitted'} successfully. Status updated to Pending Review.`);
      setTimeout(() => {
        setResubmitModalOpen(false);
        setSuccessMessage('');
        setNewDocumentFile(null);
        setNewNicFile(null);
        setNewDeedFile(null);
      }, 1500);
    } catch (err) {
      const mapped = getApiFieldErrors(err);
      setFormErrors(mapped);
      if (!Object.keys(mapped).length) setLoadError(getApiErrorMessage(err, 'Unable to resubmit verification.'));
    } finally {
      setSubmitting(false);
    }
  };

  const status = verification?.status || user?.verificationStatus || 'Not submitted';
  const canResubmit = status === 'Not submitted'
    || status === 'Pending'
    || status === 'Rejected'
    || status === 'Correction Requested';

  return (
    <div className="space-y-6 pb-16 max-w-5xl mx-auto">
      <div>
        <h1 className="text-2xl font-black text-[#09251C] tracking-tight">
          House Owner Verification Status
        </h1>
        <p className="text-xs text-[#647168] mt-0.5">
          CEB/LECO utility bill validation and administrative compliance record
        </p>
      </div>

      {loadError && (
        <div className="rounded-xl border border-rose-200 bg-rose-50 p-3 text-sm text-rose-700">
          Unable to load verification status: {loadError}
        </div>
      )}

      {/* Legal & Compliance Disclaimer Box */}
      <div className="p-4 rounded-2xl bg-[#F8EADC]/50 border border-[#09251C]/20 text-xs text-[#09251C] leading-relaxed flex items-start gap-3">
        <ShieldCheck className="w-5 h-5 text-[#09251C] shrink-0 mt-0.5" />
        <div>
          <strong>Administrative Review Policy:</strong> Platform verification is an administrative review of submitted electricity utility records and owner identity to deter false listings. It does not constitute a formal legal guarantee of property ownership or title deed under Sri Lankan land law.
        </div>
      </div>

      {/* Main Status Card */}
      <div className="bg-white rounded-3xl p-6 sm:p-8 border border-[#E8D8C5] shadow-xs space-y-6">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between pb-6 border-b border-[#E8D8C5] gap-4">
          <div className="space-y-1">
            <span className="text-[10px] uppercase font-bold text-[#647168]">Current Verification State</span>
            <div className="flex items-center gap-3">
              <Badge status={status} className="text-sm px-3 py-1" />
              <span className="text-xs text-[#647168]">
                Submitted: {verification?.submittedAt ? new Date(verification.submittedAt).toLocaleDateString() : 'Not submitted'}
              </span>
            </div>
          </div>

          {canResubmit && (
            <Button
              variant="accent"
              size="sm"
              icon={RotateCcw}
              onClick={() => setResubmitModalOpen(true)}
            >
              {status === 'Pending' ? 'Update Submission' : verification ? 'Resubmit Evidence' : 'Submit Evidence'}
            </Button>
          )}
        </div>

        {/* Admin Review Notes (Crucial if Rejected or Correction Requested) */}
        {(status === 'Correction Requested' || status === 'Rejected') && (
          <div className="p-4 rounded-2xl bg-amber-50 border border-amber-200 text-xs text-amber-950 space-y-1.5">
            <div className="flex items-center gap-2 font-bold text-sm text-amber-900">
              <AlertCircle className="w-4 h-4 text-amber-600" />
              Administrator Review Note:
            </div>
            <p className="leading-relaxed bg-white/70 p-3 rounded-xl border border-amber-200/50">
              {verification?.reviewNotes || 'No review note is available.'}
            </p>
            <div className="text-[10px] text-amber-800">
              Reviewed by: {verification?.reviewedBy || 'Not available'} • {verification?.reviewedAt ? new Date(verification.reviewedAt).toLocaleDateString() : 'Not available'}
            </div>
          </div>
        )}

        {status === 'Approved' && (
          <div className="p-4 rounded-2xl bg-emerald-50 border border-emerald-200 text-xs text-emerald-950 flex items-center gap-3">
            <CheckCircle className="w-5 h-5 text-emerald-600 shrink-0" />
            <div>
              <strong>Owner verification approved:</strong> Your submitted utility evidence has passed administrative review.
            </div>
          </div>
        )}

        {/* Verification Details Breakdown */}
        <div className="grid grid-cols-1 md:grid-cols-2 gap-6 text-xs">
          {/* Owner details */}
          <div className="space-y-3 bg-[#F8EADC] p-5 rounded-2xl border border-[#E8D8C5]">
            <h4 className="font-bold text-[#09251C] uppercase text-[11px] tracking-wider">
              Owner Identification
            </h4>

            <div className="space-y-2">
              <div className="flex justify-between">
                <span className="text-[#647168]">Full Name:</span>
                <span className="font-semibold text-[#09251C]">{verification?.ownerName || user?.fullName}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-[#647168]">NIC Reference:</span>
                <span className="font-mono font-bold text-[#09251C]">{verification?.nic || user?.nic || 'Not provided'}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-[#647168]">Phone Number:</span>
                <span className="font-semibold text-[#09251C]">{verification?.ownerPhone || user?.phone}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-[#647168]">Email:</span>
                <span className="font-semibold text-[#09251C]">{verification?.ownerEmail || user?.email}</span>
              </div>
            </div>
          </div>

          {/* Utility Evidence */}
          <div className="space-y-3 bg-[#F8EADC] p-5 rounded-2xl border border-[#E8D8C5]">
            <h4 className="font-bold text-[#09251C] uppercase text-[11px] tracking-wider">
              Electricity Utility Evidence
            </h4>

            <div className="space-y-2">
              <div className="flex justify-between">
                <span className="text-[#647168]">CEB / LECO Account:</span>
                <span className="font-mono font-bold text-[#09251C]">
                  {verification?.electricityAccount || user?.electricityAccount || 'Not provided'}
                </span>
              </div>
              <div className="flex justify-between">
                <span className="text-[#647168]">Boarding Address:</span>
                <span className="font-semibold text-[#09251C] text-right max-w-[200px]">
                  {verification?.propertyAddress || user?.address}
                </span>
              </div>
              <div className="flex justify-between">
                <span className="text-[#647168]">Review Decision:</span>
                <Badge status={status} />
              </div>
            </div>
          </div>
        </div>

        {/* Uploaded Evidence Photo Previews */}
        <div className="grid grid-cols-1 md:grid-cols-2 gap-6 pt-2">
          {/* CEB Bill Preview */}
          <div className="space-y-2">
            <h4 className="text-xs font-bold text-[#09251C] uppercase tracking-wider">
              Electricity Bill Evidence
            </h4>
            <div className="relative h-60 rounded-2xl overflow-hidden border border-[#E8D8C5] bg-gray-100 shadow-2xs">
              {evidenceUrls.bill ? (
                <>
                  <img
                    src={evidenceUrls.bill}
                    alt="CEB Bill Evidence"
                    className="w-full h-full object-cover"
                  />
                  <div className="absolute bottom-2 right-2 px-2.5 py-1 rounded-md bg-black/60 text-white text-[10px] font-semibold backdrop-blur-xs flex items-center gap-1">
                    <FileText className="w-3.5 h-3.5" /> CEB / LECO Bill Preview
                  </div>
                </>
              ) : evidenceError ? (
                <div className="w-full h-full flex items-center justify-center text-xs text-rose-700">
                  Unable to load the private utility bill image.
                </div>
              ) : (
                <div className="w-full h-full flex items-center justify-center text-xs text-[#647168]">
                  {verification?.documentUrl ? 'Loading private utility bill...' : 'No utility bill has been submitted.'}
                </div>
              )}
            </div>
          </div>

          <div className="space-y-2">
            <h4 className="text-xs font-bold text-[#09251C] uppercase tracking-wider">
              NIC Identity Evidence
            </h4>
            <div className="relative h-60 rounded-2xl overflow-hidden border border-[#E8D8C5] bg-gray-100 shadow-2xs">
              {evidenceUrls.nic ? (
                <img
                  src={evidenceUrls.nic}
                  alt="Owner NIC evidence"
                  className="w-full h-full object-contain"
                />
              ) : (
                <div className="w-full h-full flex items-center justify-center text-xs text-[#647168]">
                  {verification?.nicImageUrl ? 'Loading private NIC image...' : 'No NIC image has been submitted.'}
                </div>
              )}
            </div>
          </div>

          <div className="space-y-2">
            <h4 className="text-xs font-bold text-[#09251C] uppercase tracking-wider">
              House Deed / Title Evidence
            </h4>
            <div className="relative h-60 rounded-2xl overflow-hidden border border-[#E8D8C5] bg-gray-100 shadow-2xs">
              {evidenceUrls.deed ? (
                <img
                  src={evidenceUrls.deed}
                  alt="House deed evidence"
                  className="w-full h-full object-contain"
                />
              ) : (
                <div className="w-full h-full flex items-center justify-center text-xs text-[#647168]">
                  {verification?.houseDeedUrl ? 'Loading private house deed image...' : 'No house deed image has been submitted.'}
                </div>
              )}
            </div>
          </div>
        </div>
      </div>

      {/* Resubmission Modal */}
      <Modal
        isOpen={resubmitModalOpen}
        onClose={() => setResubmitModalOpen(false)}
        title={status === 'Pending'
          ? 'Update Pending Verification'
          : verification ? 'Resubmit Verification Evidence' : 'Submit Verification Evidence'}
        subtitle={status === 'Pending'
          ? 'Replace your utility bill or account number while this request remains pending review'
          : 'Upload a clear photograph of your current electricity utility bill'}
        maxWidth="max-w-md"
      >
        {successMessage ? (
          <div className="text-center py-6 space-y-2 text-xs">
            <CheckCircle className="w-10 h-10 text-emerald-600 mx-auto" />
            <h4 className="font-bold text-[#09251C] text-sm">Resubmission Queued</h4>
            <p className="text-[#647168]">{successMessage}</p>
          </div>
        ) : (
          <form onSubmit={handleResubmit} className="space-y-4 text-xs">
            <div>
              <label className="block font-bold text-[#09251C] mb-1">
                CEB or LECO Account Number *
              </label>
              <input
                type="text"
                required
                value={electricityAccount}
                onChange={(e) => setElectricityAccount(e.target.value)}
                placeholder="e.g. CEB-4812-902341"
                className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] focus:ring-1 focus:ring-[#09251C]"
              />
            </div>

            <div>
              <label className="block font-bold text-[#09251C] mb-1">
                Upload New Utility Bill Photograph *
              </label>
              <div className="p-4 rounded-xl border-2 border-dashed border-[#E8D8C5] text-center hover:bg-gray-50">
                <input
                  type="file"
                  id="new-bill"
                  accept="image/png,image/jpeg,image/webp"
                  aria-required="true"
                  onChange={(e) => handleEvidenceChange(e, setNewDocumentFile)}
                  className="hidden"
                />
                <label htmlFor="new-bill" className="cursor-pointer space-y-1 block">
                  <Upload className="w-6 h-6 text-[#09251C] mx-auto" />
                  <div className="font-bold text-[#09251C]">Choose file to upload</div>
                  <div className="text-[10px] text-[#647168]">PNG, JPG, or WebP up to 5 MB</div>
                </label>
              </div>

              {newDocumentPreview && (
                <div className="mt-2 flex items-center gap-2 p-2 bg-gray-50 rounded-lg border">
                  <img src={newDocumentPreview} alt="Preview" className="w-10 h-10 object-cover rounded" />
                  <span className="text-[11px] text-emerald-700 font-semibold">New bill photo selected</span>
                </div>
              )}
            </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block font-bold text-[#09251C] mb-1">
                    Replace NIC Image (optional)
                  </label>
                  <input
                    type="file"
                    accept="image/png,image/jpeg,image/webp"
                    onChange={(e) => handleEvidenceChange(e, setNewNicFile)}
                    className="block w-full text-[10px] text-[#647168]"
                  />
                  {newNicPreview && (
                    <img src={newNicPreview} alt="New NIC preview" className="mt-2 h-16 w-full object-contain rounded border" />
                  )}
                </div>
                <div>
                  <label className="block font-bold text-[#09251C] mb-1">
                    Replace House Deed Image (optional)
                  </label>
                  <input
                    type="file"
                    accept="image/png,image/jpeg,image/webp"
                    onChange={(e) => handleEvidenceChange(e, setNewDeedFile)}
                    className="block w-full text-[10px] text-[#647168]"
                  />
                  {newDeedPreview && (
                    <img src={newDeedPreview} alt="New house deed preview" className="mt-2 h-16 w-full object-contain rounded border" />
                  )}
                </div>
              </div>

            <div className="flex justify-end gap-2 pt-2 border-t border-[#E8D8C5]">
              <Button
                variant="outline"
                size="sm"
                onClick={() => setResubmitModalOpen(false)}
                disabled={submitting}
              >
                Cancel
              </Button>
              <Button type="submit" variant="primary" size="sm" loading={submitting}>
                {status === 'Pending' ? 'Save Pending Update' : 'Submit to Administrator'}
              </Button>
            </div>
          </form>
        )}
      </Modal>
    </div>
  );
};

export default OwnerVerification;
