import React, { useState, useEffect } from 'react';
import verificationService from '../../services/verificationService';
import Badge from '../../components/common/Badge';
import Button from '../../components/common/Button';
import Modal from '../../components/common/Modal';
import EmptyState from '../../components/common/EmptyState';
import {
  ShieldCheck,
  CheckCircle,
  XCircle,
  RotateCcw,
  FileText,
  Eye,
  ExternalLink,
} from 'lucide-react';

export const VerificationManagement = () => {
  const [queue, setQueue] = useState([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [filter, setFilter] = useState('All');

  // Review Detail Modal
  const [activeItem, setActiveItem] = useState(null);
  const [reviewModalOpen, setReviewModalOpen] = useState(false);
  const [evidenceUrls, setEvidenceUrls] = useState({});
  const [evidenceError, setEvidenceError] = useState('');

  // Review Decision State
  const [reviewNotes, setReviewNotes] = useState('');
  const [actionLoading, setActionLoading] = useState(false);

  const loadQueue = async () => {
    setLoading(true);
    try {
      const data = await verificationService.getVerificationQueue();
      setQueue(Array.isArray(data) ? data : []);
      setLoadError('');
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadQueue();
  }, []);

  useEffect(() => {
    let active = true;
    const objectUrls = [];

    if (!activeItem) {
      return () => {
        active = false;
      };
    }

    const files = [
      ['nic', activeItem.nicImageUrl],
      ['document', activeItem.documentUrl],
      ['deed', activeItem.houseDeedUrl],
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
      if (!active) {
        objectUrls.forEach((url) => URL.revokeObjectURL(url));
        return;
      }
      setEvidenceUrls(Object.fromEntries(results.filter(([, url]) => url).map(([name, url]) => [name, url])));
      const failures = results.filter(([, , error]) => error);
      if (failures.length) setEvidenceError('One or more private evidence files could not be loaded.');
    });

    return () => {
      active = false;
      objectUrls.forEach((url) => URL.revokeObjectURL(url));
    };
  }, [activeItem?.id]);

  const handleOpenReview = (item) => {
    setActiveItem(item);
    setReviewNotes(item.status === 'Pending' ? '' : item.reviewNotes || '');
    setEvidenceUrls({});
    setEvidenceError('');
    setReviewModalOpen(true);
  };

  const handleCloseReview = () => {
    setReviewModalOpen(false);
    setActiveItem(null);
    setEvidenceUrls({});
    setEvidenceError('');
  };

  const handleExecuteDecision = async (actionToExecute) => {
    if (!activeItem) return;
    if (activeItem.status !== 'Pending') return;
    if (!reviewNotes.trim()) {
      window.alert('Enter review notes before making a decision.');
      return;
    }
    if (!activeItem.documentUrl || !evidenceUrls.document
      || (activeItem.nicImageUrl && !evidenceUrls.nic)
      || (activeItem.houseDeedUrl && !evidenceUrls.deed)) {
      window.alert('Wait for all submitted evidence to load before making a decision.');
      return;
    }
    setActionLoading(true);

    try {
      const updatedRecord = await verificationService.reviewVerification(
        activeItem.id,
        actionToExecute,
        reviewNotes.trim()
      );
      if (!updatedRecord?.id) {
        throw new Error('The server did not return the updated verification record.');
      }
      setQueue((currentQueue) => currentQueue.map((item) => (
        item.id === updatedRecord.id ? updatedRecord : item
      )));
      handleCloseReview();
    } catch (error) {
      window.alert(error.message || 'Unable to save the verification decision.');
    } finally {
      setActionLoading(false);
    }
  };

  const filteredQueue = queue.filter((item) => {
    if (filter === 'All') return true;
    return item.status === filter;
  });

  return (
    <div className="space-y-6 pb-16">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-[#09251C] tracking-tight">
            Owner Verification Center
          </h1>
          <p className="text-xs text-[#647168] mt-0.5">
            Review owner utility evidence, record decisions, or request clarifications
          </p>
        </div>

        {loadError && (
          <div className="rounded-xl border border-rose-200 bg-rose-50 p-3 text-sm text-rose-700">
            Unable to load verification requests: {loadError}
          </div>
        )}

        <div className="flex items-center gap-2">
          {['All', 'Pending', 'Approved', 'Correction Requested', 'Rejected'].map((status) => (
            <button
              key={status}
              type="button"
              onClick={() => setFilter(status)}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold transition-all cursor-pointer ${
                filter === status
                  ? 'bg-[#09251C] text-white shadow-xs'
                  : 'bg-white border border-[#E8D8C5] text-[#647168] hover:text-[#09251C]'
              }`}
            >
              {status}
            </button>
          ))}
          <Button
            type="button"
            variant="outline"
            size="sm"
            icon={RotateCcw}
            loading={loading}
            disabled={loading}
            onClick={loadQueue}
          >
            Refresh
          </Button>
        </div>
      </div>

      {/* Verification Queue Table */}
      {loading ? (
        <div className="py-20 text-center text-xs text-[#647168]">Loading verification queue...</div>
      ) : filteredQueue.length === 0 ? (
        <EmptyState
          icon={ShieldCheck}
          title={`No ${filter === 'All' ? '' : filter} verifications in queue`}
          description="Submissions will appear here as house owners complete registration or update utility documents."
        />
      ) : (
        <div className="bg-white rounded-3xl border border-[#E8D8C5] shadow-xs overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs border-collapse">
              <thead>
                <tr className="border-b border-[#E8D8C5] text-[#647168] font-bold uppercase text-[10px] tracking-wider bg-[#F8EADC]">
                  <th className="py-4 px-6">Owner Name</th>
                  <th className="py-4 px-6">Property Address</th>
                  <th className="py-4 px-6">CEB / Utility Meter</th>
                  <th className="py-4 px-6">Submission Date</th>
                  <th className="py-4 px-6">Status</th>
                  <th className="py-4 px-6 text-right">Administrative Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {filteredQueue.map((item) => (
                  <tr key={item.id} className="hover:bg-gray-50/50">
                    <td className="py-4 px-6">
                      <div className="font-bold text-[#09251C]">{item.ownerName || 'Owner account unavailable'}</div>
                      <div className="text-[11px] text-[#647168]">
                        {item.ownerPhone || 'No contact details'} • NIC: {item.nic || 'Unavailable'}
                      </div>
                    </td>
                    <td className="py-4 px-6 text-[#647168] max-w-xs truncate">
                      {item.propertyAddress}
                    </td>
                    <td className="py-4 px-6 font-mono font-bold text-[#09251C]">
                      {item.electricityAccount || 'CEB-Pending'}
                    </td>
                    <td className="py-4 px-6 text-[#647168]">
                      {item.submittedAt ? new Date(item.submittedAt).toLocaleDateString() : 'Recent'}
                    </td>
                    <td className="py-4 px-6">
                      <Badge status={item.status} />
                    </td>
                    <td className="py-4 px-6 text-right">
                      <div className="flex items-center justify-end gap-2">
                        <Button
                          variant="outline"
                          size="sm"
                          icon={Eye}
                          disabled={item.ownerAvailable === false}
                          title={item.ownerAvailable === false
                            ? 'The owner account is missing; this submission is read-only.'
                            : undefined}
                          onClick={() => handleOpenReview(item)}
                        >
                          {item.ownerAvailable === false
                            ? 'Owner unavailable'
                            : item.status === 'Pending' ? 'Inspect & Decide' : 'Review Details'}
                        </Button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Comprehensive Verification Detail & Decision Modal */}
      {activeItem && (
        <Modal
          isOpen={reviewModalOpen}
          onClose={handleCloseReview}
          title={`Utility Verification Inspection: ${activeItem.ownerName}`}
          subtitle={`CEB Account: ${activeItem.electricityAccount}`}
          maxWidth="max-w-2xl"
        >
          <div className="space-y-5 text-xs">
            {/* Top Owner Info Grid */}
            <div className="grid grid-cols-2 gap-3 p-4 rounded-2xl bg-[#F8EADC] border border-[#E8D8C5]">
              <div>
                <span className="text-[#647168]">Owner Name:</span>
                <div className="font-bold text-[#09251C]">{activeItem.ownerName}</div>
              </div>
              <div>
                <span className="text-[#647168]">NIC Number:</span>
                <div className="font-mono font-bold text-[#09251C]">{activeItem.nic}</div>
              </div>
              <div>
                <span className="text-[#647168]">Contact Mobile:</span>
                <div className="font-bold text-[#09251C]">{activeItem.ownerPhone}</div>
              </div>
              <div>
                <span className="text-[#647168]">Email:</span>
                <div className="font-semibold text-[#09251C]">{activeItem.ownerEmail}</div>
              </div>
              <div className="col-span-2">
                <span className="text-[#647168]">Boarding Address:</span>
                <div className="font-bold text-[#09251C]">{activeItem.propertyAddress}</div>
              </div>
            </div>

            {/* Owner NIC Card Evidence */}
            <div className="space-y-2">
              <div className="flex items-center justify-between">
                <span className="font-bold text-[#09251C] uppercase text-[10px] tracking-wider">
                  Owner National Identity Card (NIC) Evidence
                </span>
                <div className="flex items-center gap-2">
                  {activeItem.nicImageUrl && evidenceUrls.nic && (
                    <a
                      href={evidenceUrls.nic}
                      target="_blank"
                      rel="noreferrer"
                      className="text-[10px] font-bold text-[#09251C] hover:underline flex items-center gap-1"
                    >
                      <ExternalLink className="w-3 h-3" /> View Original
                    </a>
                  )}
                </div>
              </div>

              <div className="relative h-48 rounded-2xl overflow-hidden border border-[#E8D8C5] bg-gray-100 shadow-xs">
                {evidenceUrls.nic ? (
                  <img
                    src={evidenceUrls.nic}
                    alt="NIC evidence"
                    className="w-full h-full object-cover"
                  />
                ) : (
                  <div className="h-full flex items-center justify-center text-xs text-[#647168]">
                    {activeItem.nicImageUrl ? 'Loading private identity document...' : 'No identity document has been submitted.'}
                  </div>
                )}
                <div className="absolute bottom-2 right-2 px-2.5 py-1 rounded-md bg-black/60 text-white text-[10px] font-semibold backdrop-blur-xs flex items-center gap-1">
                  <FileText className="w-3.5 h-3.5" /> NIC Identity Document
                </div>
              </div>
            </div>

            <div className="space-y-2">
              <div className="flex items-center justify-between">
                <span className="font-bold text-[#09251C] uppercase text-[10px] tracking-wider">
                  House Deed / Title Evidence
                </span>
                {activeItem.houseDeedUrl && evidenceUrls.deed && (
                  <a
                    href={evidenceUrls.deed}
                    target="_blank"
                    rel="noreferrer"
                    className="text-[10px] font-bold text-[#09251C] hover:underline flex items-center gap-1"
                  >
                    <ExternalLink className="w-3 h-3" /> View Original
                  </a>
                )}
              </div>
              <div className="relative h-48 rounded-2xl overflow-hidden border border-[#E8D8C5] bg-gray-100 shadow-xs">
                {evidenceUrls.deed ? (
                  <img
                    src={evidenceUrls.deed}
                    alt="House deed evidence"
                    className="w-full h-full object-contain"
                  />
                ) : (
                  <div className="h-full flex items-center justify-center text-xs text-[#647168]">
                    {activeItem.houseDeedUrl ? 'Loading private house deed image...' : 'No house deed image has been submitted.'}
                  </div>
                )}
              </div>
            </div>

            {/* Electricity Bill Document Photo Evidence */}
            <div className="space-y-2">
              <div className="flex items-center justify-between">
                <span className="font-bold text-[#09251C] uppercase text-[10px] tracking-wider">
                  CEB / LECO Utility Bill Evidence
                </span>
                <div className="flex items-center gap-2">
                  <span className="text-[10px] text-emerald-800 font-semibold bg-emerald-50 px-2 py-0.5 rounded-full">
                    Private Evidence
                  </span>
                  {activeItem.documentUrl && evidenceUrls.document && (
                    <a
                      href={evidenceUrls.document}
                      target="_blank"
                      rel="noreferrer"
                      className="text-[10px] font-bold text-[#09251C] hover:underline flex items-center gap-1"
                    >
                      <ExternalLink className="w-3 h-3" /> View Original
                    </a>
                  )}
                </div>
              </div>

              <div className="relative h-64 rounded-2xl overflow-hidden border border-[#E8D8C5] bg-gray-100 shadow-xs">
                {evidenceUrls.document ? (
                  <img
                    src={evidenceUrls.document}
                    alt="Bill evidence"
                    className="w-full h-full object-cover"
                  />
                ) : (
                  <div className="h-full flex items-center justify-center text-xs text-[#647168]">
                    {activeItem.documentUrl ? 'Loading private utility bill...' : 'No utility bill has been submitted.'}
                  </div>
                )}
                <div className="absolute bottom-2 right-2 px-2.5 py-1 rounded-md bg-black/60 text-white text-[10px] font-semibold backdrop-blur-xs flex items-center gap-1">
                  <FileText className="w-3.5 h-3.5" /> CEB Utility Evidence
                </div>
              </div>
            </div>

            {/* Administrator Review Note Input */}
            <div className="space-y-1.5">
              <label className="block font-bold text-[#09251C]">
                Administrator Decision Rationale / Notes *
              </label>
              <textarea
                rows="3"
                maxLength={1000}
                value={reviewNotes}
                onChange={(e) => setReviewNotes(e.target.value)}
                disabled={activeItem.status !== 'Pending'}
                placeholder="Enter the specific evidence and rationale for your decision..."
                className="w-full px-3.5 py-2 text-xs rounded-xl border border-[#E8D8C5] focus:ring-1 focus:ring-[#09251C]"
              />
            </div>
            {evidenceError && (
              <p className="text-xs text-rose-700">
                {evidenceError} Do not approve until the evidence is available for inspection.
              </p>
            )}

            {/* Decision Actions Bar (Approve, Request Correction, Reject) */}
            <div className="pt-3 border-t border-[#E8D8C5] flex flex-wrap items-center justify-between gap-3">
              <Button
                variant="outline"
                size="sm"
                onClick={handleCloseReview}
              >
                Close
              </Button>

              {activeItem.status === 'Pending' && (
                <div className="flex items-center gap-2">
                <Button
                  variant="dangerOutline"
                  size="sm"
                  icon={XCircle}
                  loading={actionLoading}
                  disabled={actionLoading || !evidenceUrls.document
                    || (activeItem.nicImageUrl && !evidenceUrls.nic)
                    || (activeItem.houseDeedUrl && !evidenceUrls.deed)}
                  onClick={() => handleExecuteDecision('Rejected')}
                >
                  Reject
                </Button>

                <Button
                  variant="outline"
                  size="sm"
                  icon={RotateCcw}
                  loading={actionLoading}
                  disabled={actionLoading || !evidenceUrls.document
                    || (activeItem.nicImageUrl && !evidenceUrls.nic)
                    || (activeItem.houseDeedUrl && !evidenceUrls.deed)}
                  onClick={() => handleExecuteDecision('Correction Requested')}
                >
                  Request Correction
                </Button>

                <Button
                  variant="primary"
                  size="sm"
                  icon={CheckCircle}
                  loading={actionLoading}
                  disabled={actionLoading || !evidenceUrls.document
                    || (activeItem.nicImageUrl && !evidenceUrls.nic)
                    || (activeItem.houseDeedUrl && !evidenceUrls.deed)}
                  onClick={() => handleExecuteDecision('Approved')}
                >
                  Approve Verification
                </Button>
                </div>
              )}
            </div>
          </div>
        </Modal>
      )}

    </div>
  );
};

export default VerificationManagement;
