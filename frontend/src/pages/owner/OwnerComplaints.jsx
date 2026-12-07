import React, { useState, useEffect } from 'react';
import { useAuth } from '../../context/AuthContext';
import complaintService from '../../services/complaintService';
import Badge from '../../components/common/Badge';
import EmptyState from '../../components/common/EmptyState';
import Button from '../../components/common/Button';
import { MessageSquareWarning, ShieldCheck, CheckCircle } from 'lucide-react';

export const OwnerComplaints = () => {
  const { user } = useAuth();
  const [complaints, setComplaints] = useState([]);
  const [loading, setLoading] = useState(true);
  const [actionLoading, setActionLoading] = useState('');
  const downloadEvidence = async (complaintId, evidence) => {
    try {
      const blob = await complaintService.downloadEvidence(complaintId, evidence.objectPath);
      const url = URL.createObjectURL(blob);
      window.open(url, '_blank', 'noopener,noreferrer');
      setTimeout(() => URL.revokeObjectURL(url), 30000);
    } catch (error) {
      alert(error.message);
    }
  };

  useEffect(() => {
    const loadComplaints = async () => {
      setLoading(true);
      try {
        const data = await complaintService.getComplaints();
        setComplaints(data);
      } finally {
        setLoading(false);
      }
    };
    loadComplaints();
  }, [user]);

  const reload = async () => setComplaints(await complaintService.getComplaints());

  const handleAction = async (complaintId, action) => {
    setActionLoading(complaintId);
    try {
      if (action === 'acknowledge') await complaintService.acknowledgeComplaint(complaintId);
      if (action === 'processing') {
        const notes = window.prompt('Add investigation notes.') || '';
        await complaintService.startProcessing(complaintId, notes);
      }
      if (action === 'resolution') {
        const notes = window.prompt('Describe the corrective action taken.') || '';
        if (notes.trim().length < 5) throw new Error('Resolution explanation must be at least 5 characters.');
        await complaintService.submitResolution(complaintId, notes);
      }
      await reload();
    } catch (error) {
      alert(error.message);
    } finally {
      setActionLoading('');
    }
  };

  const uploadEvidence = async (complaintId, file) => {
    if (!file) return;
    setActionLoading(complaintId);
    try {
      await complaintService.uploadEvidence(complaintId, file);
      await reload();
    } catch (error) {
      alert(error.message);
    } finally {
      setActionLoading('');
    }
  };

  return (
    <div className="space-y-6 pb-16 max-w-4xl mx-auto">
      <div>
        <h1 className="text-2xl font-black text-[#09251C] tracking-tight">
          Property Complaints & Grievance Notices
        </h1>
        <p className="text-xs text-[#647168] mt-0.5">
          Review student issue reports and administrative remediation requirements
        </p>
      </div>

      {loading ? (
        <div className="py-20 text-center text-xs text-[#647168]">Loading complaints...</div>
      ) : complaints.length === 0 ? (
        <EmptyState
          icon={CheckCircle}
          title="Clean record — No complaints reported"
          description="None of your boarding properties currently have active student grievances."
        />
      ) : (
        <div className="space-y-4">
          {complaints.map((c) => (
            <div key={c.id} className="bg-white rounded-3xl p-6 border border-[#E8D8C5] shadow-xs space-y-3">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <span className="font-mono text-xs font-bold text-[#647168]">{c.complaintNumber}</span>
                  <span className="text-xs font-bold px-2.5 py-0.5 rounded-md bg-[#F8EADC] border border-[#E8D8C5] text-[#09251C]">
                    {c.category}
                  </span>
                </div>
                <Badge status={c.status} />
              </div>

              <div>
                <h4 className="text-sm font-bold text-[#09251C]">{c.title}</h4>
                <p className="text-xs text-[#647168] mt-1 leading-relaxed">{c.description}</p>
              </div>

              {c.resolutionNotes && (
                <div className="p-3.5 rounded-2xl bg-emerald-50 border border-emerald-200 text-xs text-emerald-900">
                  <strong>Administrator Resolution:</strong> {c.resolutionNotes}
                </div>
              )}

              {c.investigationNotes && (
                <div className="p-3.5 rounded-2xl bg-[#F8EADC] border border-[#E8D8C5] text-xs text-[#09251C]">
                  <strong>Investigation Notes:</strong> {c.investigationNotes}
                </div>
              )}

              {c.evidence?.length > 0 && (
                <div className="flex flex-wrap gap-2">
                  {c.evidence.map((evidence, index) => (
                    <button
                      type="button"
                      key={`${evidence.objectPath}-${index}`}
                      onClick={() => downloadEvidence(c.id, evidence)}
                      className="rounded-lg border border-[#E8D8C5] bg-white px-2.5 py-1.5 text-[11px] font-semibold text-[#09251C]"
                    >
                      View evidence {index + 1}
                    </button>
                  ))}
                </div>
              )}

              <div className="flex flex-wrap gap-2">
                {['Submitted', 'Received'].includes(c.status) && (
                  <Button variant="outline" size="sm" loading={actionLoading === c.id}
                    onClick={() => handleAction(c.id, 'acknowledge')}>
                    Acknowledge
                  </Button>
                )}
                {['Submitted', 'Received', 'Processing', 'Reopened'].includes(c.status) && (
                  <Button variant="outline" size="sm" loading={actionLoading === c.id}
                    onClick={() => handleAction(c.id, 'processing')}>
                    Start Processing
                  </Button>
                )}
                {['Processing', 'Reopened'].includes(c.status) && (
                  <>
                    <label className="inline-flex items-center rounded-xl border border-[#E8D8C5] px-3 py-1.5 text-xs font-bold text-[#09251C] cursor-pointer">
                      Upload Evidence
                      <input
                        type="file"
                        accept="image/jpeg,image/png,image/webp"
                        className="hidden"
                        onChange={(event) => uploadEvidence(c.id, event.target.files?.[0])}
                      />
                    </label>
                    <Button variant="primary" size="sm" loading={actionLoading === c.id}
                      onClick={() => handleAction(c.id, 'resolution')}>
                      Submit Resolution
                    </Button>
                  </>
                )}
                {c.status === 'Resolution Submitted' && (
                  <Button variant="outline" size="sm" disabled>
                    Resolution Submitted
                  </Button>
                )}
              </div>

              <div className="pt-2 border-t border-gray-100 flex items-center justify-between text-[11px] text-[#647168]">
                <span>Filed by student: <strong>{c.submittedBy}</strong></span>
                <span>Date: {new Date(c.submittedAt).toLocaleDateString()}</span>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};

export default OwnerComplaints;
