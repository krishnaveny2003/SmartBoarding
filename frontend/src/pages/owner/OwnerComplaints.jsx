import React, { useState, useEffect } from 'react';
import { useAuth } from '../../context/AuthContext';
import complaintService from '../../services/complaintService';
import Badge from '../../components/common/Badge';
import EmptyState from '../../components/common/EmptyState';
import { MessageSquareWarning, ShieldCheck, CheckCircle } from 'lucide-react';

export const OwnerComplaints = () => {
  const { user } = useAuth();
  const [complaints, setComplaints] = useState([]);
  const [loading, setLoading] = useState(true);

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
