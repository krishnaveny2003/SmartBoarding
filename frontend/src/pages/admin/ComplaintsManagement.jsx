import React, { useState, useEffect } from 'react';
import complaintService from '../../services/complaintService';
import Badge from '../../components/common/Badge';
import Button from '../../components/common/Button';
import Modal from '../../components/common/Modal';
import EmptyState from '../../components/common/EmptyState';
import { MessageSquareWarning, CheckCircle, Search, Eye, AlertTriangle } from 'lucide-react';
import FieldError from '../../components/common/FieldError';
import { validateTextLength, getApiFieldErrors, getApiErrorMessage } from '../../utils/validation';

export const ComplaintsManagement = () => {
  const [complaints, setComplaints] = useState([]);
  const [statusFilter, setStatusFilter] = useState('All');
  const [loading, setLoading] = useState(true);

  // Resolution Modal State
  const [activeComplaint, setActiveComplaint] = useState(null);
  const [resolutionModalOpen, setResolutionModalOpen] = useState(false);
  const [targetStatus, setTargetStatus] = useState('Resolved');
  const [resolutionNotes, setResolutionNotes] = useState('');
  const [actionLoading, setActionLoading] = useState(false);
  const [evidenceUrls, setEvidenceUrls] = useState({});
  const [evidenceLoading, setEvidenceLoading] = useState(false);
  const [resolutionErrors, setResolutionErrors] = useState({});

  const loadComplaints = async () => {
    setLoading(true);
    try {
      const data = await complaintService.getComplaints();
      setComplaints(data);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadComplaints();
  }, []);

  useEffect(() => {
    if (!activeComplaint?.evidence?.length) {
      setEvidenceUrls({});
      return undefined;
    }
    let cancelled = false;
    const createdUrls = [];
    setEvidenceLoading(true);
    Promise.all(activeComplaint.evidence.map(async (evidence) => {
      const blob = await complaintService.downloadEvidence(activeComplaint.id, evidence.objectPath);
      const url = URL.createObjectURL(blob);
      createdUrls.push(url);
      return [evidence.objectPath, url];
    })).then((entries) => {
      if (!cancelled) setEvidenceUrls(Object.fromEntries(entries));
    }).catch((error) => {
      if (!cancelled) alert(error.message);
    }).finally(() => {
      if (!cancelled) setEvidenceLoading(false);
    });
    return () => {
      cancelled = true;
      createdUrls.forEach((url) => URL.revokeObjectURL(url));
    };
  }, [activeComplaint?.id]);

  const handleOpenResolution = (c) => {
    setActiveComplaint(c);
    setTargetStatus(c.status === 'Resolution Submitted' || c.status === 'Verification'
      ? 'Completed' : c.status === 'Reopened' ? 'Reopened' : 'Dismissed');
    setResolutionNotes(c.resolutionNotes || '');
    setResolutionModalOpen(true);
  };

  const handleSaveResolution = async (e) => {
    e.preventDefault();
    if (!activeComplaint || actionLoading) return;
    setResolutionErrors({});
    const notesError = validateTextLength(resolutionNotes, { required: true, min: 5, max: 3000, label: 'Resolution notes' });
    if (notesError) { setResolutionErrors({ resolutionNotes: notesError }); return; }

    setActionLoading(true);
    try {
      if (targetStatus === 'Completed') {
        await complaintService.approveResolution(activeComplaint.id, resolutionNotes);
      } else if (targetStatus === 'Dismissed') {
        await complaintService.rejectResolution(activeComplaint.id, resolutionNotes);
      } else if (targetStatus === 'Reopened') {
        await complaintService.reopenComplaint(activeComplaint.id, resolutionNotes);
      } else {
        await complaintService.updateComplaintStatus(activeComplaint.id, targetStatus, resolutionNotes);
      }
      setResolutionModalOpen(false);
      loadComplaints();
    } catch (err) {
      const mapped = getApiFieldErrors(err);
      setResolutionErrors(mapped);
      if (!Object.keys(mapped).length) setResolutionErrors({ general: getApiErrorMessage(err, 'Unable to save resolution.') });
    } finally {
      setActionLoading(false);
    }
  };

  const filtered = complaints.filter((c) => {
    if (statusFilter === 'All') return true;
    return c.status === statusFilter;
  });

  return (
    <div className="space-y-6 pb-16">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-[#09251C] tracking-tight">
            Complaints & Grievance Arbitration
          </h1>
          <p className="text-xs text-[#647168] mt-0.5">
            Resolve student maintenance disputes, noise issues, and property rule violations
          </p>
        </div>

        <div className="flex items-center gap-2">
          {['All', 'Submitted', 'Received', 'Processing', 'Resolution Submitted', 'Verification', 'Completed', 'Reopened', 'Dismissed'].map((status) => (
            <button
              key={status}
              type="button"
              onClick={() => setStatusFilter(status)}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold transition-all cursor-pointer ${
                statusFilter === status
                  ? 'bg-[#09251C] text-white shadow-xs'
                  : 'bg-white border border-[#E8D8C5] text-[#647168] hover:text-[#09251C]'
              }`}
            >
              {status}
            </button>
          ))}
        </div>
      </div>

      {loading ? (
        <div className="py-20 text-center text-xs text-[#647168]">Loading complaints...</div>
      ) : filtered.length === 0 ? (
        <EmptyState
          icon={CheckCircle}
          title={`No ${statusFilter === 'All' ? '' : statusFilter} complaints`}
          description="Student issue reports and grievances will appear here for administrative investigation."
        />
      ) : (
        <div className="bg-white rounded-3xl border border-[#E8D8C5] shadow-xs overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs border-collapse">
              <thead>
                <tr className="border-b border-[#E8D8C5] text-[#647168] font-bold uppercase text-[10px] tracking-wider bg-[#F8EADC]">
                  <th className="py-4 px-6">Grievance Ref</th>
                  <th className="py-4 px-6">Complainant</th>
                  <th className="py-4 px-6">Target Property</th>
                  <th className="py-4 px-6">Category</th>
                  <th className="py-4 px-6">Description</th>
                  <th className="py-4 px-6">Date</th>
                  <th className="py-4 px-6">Status</th>
                  <th className="py-4 px-6 text-right">Arbitration</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {filtered.map((c) => (
                  <tr key={c.id} className="hover:bg-gray-50/50">
                    <td className="py-4 px-6 font-mono font-bold text-[#09251C]">
                      {c.complaintNumber}
                    </td>
                    <td className="py-4 px-6">
                      <div className="font-semibold text-[#09251C]">{c.submittedBy}</div>
                      <div className="text-[10px] text-[#647168]">{c.studentEmail}</div>
                    </td>
                    <td className="py-4 px-6">
                      <div className="font-bold text-[#09251C]">{c.targetName}</div>
                      <div className="text-[10px] text-[#647168]">Owner: {c.ownerName}</div>
                    </td>
                    <td className="py-4 px-6 font-medium text-[#09251C]">{c.category}</td>
                    <td className="py-4 px-6 text-[#647168] max-w-xs truncate">{c.title}</td>
                    <td className="py-4 px-6 text-[#647168]">
                      {new Date(c.submittedAt).toLocaleDateString()}
                    </td>
                    <td className="py-4 px-6">
                      <Badge status={c.status} />
                    </td>
                    <td className="py-4 px-6 text-right">
                      <Button
                        variant="outline"
                        size="sm"
                        icon={Eye}
                        onClick={() => handleOpenResolution(c)}
                      >
                        Investigate
                      </Button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Resolution Modal */}
      {activeComplaint && (
        <Modal
          isOpen={resolutionModalOpen}
          onClose={() => {
            setResolutionModalOpen(false);
            setActiveComplaint(null);
          }}
          title={`Grievance Arbitration: ${activeComplaint.complaintNumber}`}
          subtitle={`Filed regarding ${activeComplaint.targetName}`}
          maxWidth="max-w-lg"
        >
          <form onSubmit={handleSaveResolution} className="space-y-4 text-xs">
            <div className="p-4 rounded-2xl bg-[#F8EADC] border border-[#E8D8C5] space-y-2">
              <div className="flex justify-between">
                <span className="text-[#647168]">Complainant:</span>
                <strong className="text-[#09251C]">{activeComplaint.submittedBy} ({activeComplaint.studentEmail})</strong>
              </div>
              <div className="flex justify-between">
                <span className="text-[#647168]">Category:</span>
                <strong className="text-[#09251C]">{activeComplaint.category}</strong>
              </div>
              <div>
                <span className="text-[#647168]">Issue Title:</span>
                <div className="font-bold text-[#09251C] mt-0.5">{activeComplaint.title}</div>
              </div>
              <div>
                <span className="text-[#647168]">Student Statement:</span>
                <p className="mt-1 leading-relaxed bg-white p-2.5 rounded-xl border border-gray-100">
                  {activeComplaint.description}
                </p>
              </div>
              {activeComplaint.evidence?.length > 0 && (
                <div>
                  <span className="text-[#647168]">Supporting evidence:</span>
                  {evidenceLoading && (
                    <p className="mt-2 text-[11px] text-[#647168]">Loading evidence images...</p>
                  )}
                  <div className="mt-2 grid grid-cols-2 gap-3 sm:grid-cols-3">
                    {activeComplaint.evidence.map((evidence, index) => (
                      <a
                        key={`${evidence.objectPath}-${index}`}
                        href={evidenceUrls[evidence.objectPath]}
                        target="_blank"
                        rel="noreferrer"
                        className="rounded-xl border border-[#E8D8C5] bg-white p-2 text-[11px] font-semibold text-[#09251C]"
                      >
                        {evidenceUrls[evidence.objectPath] ? (
                          <img
                            src={evidenceUrls[evidence.objectPath]}
                            alt={`Complaint evidence ${index + 1} from ${evidence.uploadedByRole}`}
                            className="mb-2 h-36 w-full rounded-lg border border-[#E8D8C5] object-cover"
                          />
                        ) : (
                          <div className="mb-2 flex h-36 items-center justify-center rounded-lg border border-[#E8D8C5] bg-gray-50 text-[#647168]">
                            Image unavailable
                          </div>
                        )}
                        Evidence {index + 1} ({evidence.uploadedByRole})
                      </a>
                    ))}
                  </div>
                </div>
              )}
            </div>

            <div>
              <label className="block font-bold text-[#09251C] mb-1">Update Status *</label>
              <select
                value={targetStatus}
                onChange={(e) => setTargetStatus(e.target.value)}
                className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] focus:ring-1 focus:ring-[#09251C]"
              >
                <option value="Completed">Approve Resolution</option>
                <option value="Dismissed">Dismissed</option>
                <option value="Reopened">Reopen Complaint</option>
              </select>
            </div>

            <div>
              <label className="block font-bold text-[#09251C] mb-1">
                Official Administrator Resolution Notes *
              </label>
              <textarea
                rows="4"
                required
                value={resolutionNotes}
                onChange={(e) => setResolutionNotes(e.target.value)}
                placeholder="State actions taken with the house owner, inspection outcomes, or student remediation..."
                className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] focus:ring-1 focus:ring-[#09251C]"
              />
            </div>

            <div className="flex justify-end gap-2 pt-2 border-t border-[#E8D8C5]">
              <Button variant="outline" size="sm" onClick={() => {
                setResolutionModalOpen(false);
                setActiveComplaint(null);
              }}>
                Cancel
              </Button>
              <Button type="submit" variant="primary" size="sm" loading={actionLoading}>
                Commit Resolution Decision
              </Button>
            </div>
          </form>
        </Modal>
      )}
    </div>
  );
};

export default ComplaintsManagement;
