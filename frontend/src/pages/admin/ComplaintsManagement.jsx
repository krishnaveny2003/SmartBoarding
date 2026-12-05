import React, { useState, useEffect } from 'react';
import complaintService from '../../services/complaintService';
import Badge from '../../components/common/Badge';
import Button from '../../components/common/Button';
import Modal from '../../components/common/Modal';
import EmptyState from '../../components/common/EmptyState';
import { MessageSquareWarning, CheckCircle, Search, Eye, AlertTriangle } from 'lucide-react';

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

  const handleOpenResolution = (c) => {
    setActiveComplaint(c);
    setTargetStatus(c.status === 'Submitted' ? 'Under Investigation' : 'Resolved');
    setResolutionNotes(c.resolutionNotes || '');
    setResolutionModalOpen(true);
  };

  const handleSaveResolution = async (e) => {
    e.preventDefault();
    if (!activeComplaint) return;

    setActionLoading(true);
    try {
      await complaintService.updateComplaintStatus(
        activeComplaint.id,
        targetStatus,
        resolutionNotes,
        'Dilshan Samarajeewa (Chief Administrator)'
      );
      setResolutionModalOpen(false);
      loadComplaints();
    } catch (err) {
      alert(err.message);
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
          {['All', 'Submitted', 'Under Investigation', 'Resolved', 'Dismissed'].map((status) => (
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
          onClose={() => setResolutionModalOpen(false)}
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
            </div>

            <div>
              <label className="block font-bold text-[#09251C] mb-1">Update Status *</label>
              <select
                value={targetStatus}
                onChange={(e) => setTargetStatus(e.target.value)}
                className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] focus:ring-1 focus:ring-[#09251C]"
              >
                <option value="Under Investigation">Under Investigation</option>
                <option value="Resolved">Resolved</option>
                <option value="Dismissed">Dismissed</option>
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
              <Button variant="outline" size="sm" onClick={() => setResolutionModalOpen(false)}>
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
