import React, { useState, useEffect } from 'react';
import adminService from '../../services/adminService';
import Badge from '../../components/common/Badge';
import Button from '../../components/common/Button';
import ConfirmDialog from '../../components/common/ConfirmDialog';
import { Users, Search, Ban, CheckCircle, ShieldCheck, UserCheck } from 'lucide-react';
import { SRI_LANKAN_UNIVERSITIES } from '../../constants';
import FieldError from '../../components/common/FieldError';
import { validateTextLength, getApiFieldErrors, getApiErrorMessage } from '../../utils/validation';

export const StudentManagement = () => {
  const [students, setStudents] = useState([]);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('All');
  const [loading, setLoading] = useState(true);
  const [moderationError, setModerationError] = useState('');

  // Suspend / Activate Dialog State
  const [dialogOpen, setDialogOpen] = useState(false);
  const [targetStudent, setTargetStudent] = useState(null);
  const [reason, setReason] = useState('');
  const [actionLoading, setActionLoading] = useState(false);

  const loadStudents = async () => {
    setLoading(true);
    try {
      const data = await adminService.getStudents({ search, status: statusFilter });
      setStudents(data);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadStudents();
  }, [search, statusFilter]);

  const handleOpenAction = (std) => {
    setTargetStudent(std);
    setReason('');
    setDialogOpen(true);
  };

  const handleConfirmAction = async () => {
    if (!targetStudent || actionLoading) return;
    setModerationError('');
    setActionLoading(true);
    const newStatus = targetStudent.status === 'Active' ? 'Suspended' : 'Active';
    if (newStatus === 'Suspended') {
      const reasonError = validateTextLength(reason, { required: true, min: 5, max: 1000, label: 'Suspension reason' });
      if (reasonError) {
        setModerationError(reasonError);
        setActionLoading(false);
        return;
      }
    }
    if (newStatus === 'Suspended' && !reason.trim()) {
      setActionLoading(false);
      return;
    }

    try {
      await adminService.toggleStudentStatus(targetStudent.id, newStatus, reason);
      setDialogOpen(false);
      loadStudents();
    } catch (err) {
      const mapped = getApiFieldErrors(err);
      setModerationError(Object.keys(mapped).length ? Object.values(mapped)[0] : getApiErrorMessage(err, 'Unable to update student status.'));
    } finally {
      setActionLoading(false);
    }
  };

  return (
    <div className="space-y-6 pb-16">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-[#09251C] tracking-tight">
            Student Account Management
          </h1>
          <p className="text-xs text-[#647168] mt-0.5">
            Registered university undergraduates, enrollment status, and administrative account controls
          </p>
        </div>

        <span className="text-xs font-semibold text-[#09251C] bg-[#F8EADC] px-3.5 py-1.5 rounded-xl border border-[#09251C]/20 self-start sm:self-auto">
          {students.length} Total Students
        </span>
      </div>

      {/* Filter and Search Bar */}
      <div className="bg-white rounded-2xl p-4 border border-[#E8D8C5] shadow-xs flex flex-col sm:flex-row items-center justify-between gap-4">
        <div className="relative flex-1 w-full">
          <Search className="w-4 h-4 text-[#647168] absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search by student name, email, university, or registration ID..."
            className="w-full pl-10 pr-4 py-2 text-xs rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#09251C]"
          />
        </div>

        <div className="flex items-center gap-3 w-full sm:w-auto">
          <select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
            className="text-xs font-bold text-[#09251C] bg-[#F8EADC] border border-[#E8D8C5] rounded-xl px-3 py-2 cursor-pointer w-full sm:w-auto"
          >
            <option value="All">All Statuses</option>
            <option value="Active">Active</option>
            <option value="Suspended">Suspended</option>
            <option value="Pending Verification">Pending Verification</option>
            <option value="Inactive">Inactive</option>
          </select>
        </div>
      </div>

      {/* Students Table */}
      <div className="bg-white rounded-3xl border border-[#E8D8C5] shadow-xs overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs border-collapse">
            <thead>
              <tr className="border-b border-[#E8D8C5] text-[#647168] font-bold uppercase text-[10px] tracking-wider bg-[#F8EADC]">
                <th className="py-4 px-6">Student</th>
                <th className="py-4 px-6">University & Degree</th>
                <th className="py-4 px-6">Student ID</th>
                <th className="py-4 px-6">NIC / Phone</th>
                <th className="py-4 px-6">Registered</th>
                <th className="py-4 px-6">Account Status</th>
                <th className="py-4 px-6 text-right">Administrative Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {students.map((std) => (
                <tr key={std.id} className="hover:bg-gray-50/50">
                  <td className="py-4 px-6">
                    <div className="flex items-center gap-3">
                      <img
                        src={std.avatar || 'https://images.unsplash.com/photo-1539571696357-5a69c17a67c6?auto=format&fit=crop&w=150&q=80'}
                        alt={std.name}
                        className="w-8 h-8 rounded-full object-cover border"
                      />
                      <div>
                        <div className="font-bold text-[#09251C]">{std.name}</div>
                        <div className="text-[11px] text-[#647168]">{std.email}</div>
                      </div>
                    </div>
                  </td>
                  <td className="py-4 px-6">
                    <div className="font-semibold text-[#09251C]">{std.university}</div>
                    <div className="text-[11px] text-[#647168]">{std.degree || 'Undergraduate'}</div>
                  </td>
                  <td className="py-4 px-6 font-mono font-bold text-[#09251C]">
                    {std.studentId}
                  </td>
                  <td className="py-4 px-6 text-[#647168]">
                    <div>{std.phone}</div>
                    <div className="text-[10px] font-mono">{std.nic}</div>
                  </td>
                  <td className="py-4 px-6 text-[#647168]">{std.registeredAt}</td>
                  <td className="py-4 px-6">
                    <Badge status={std.status} />
                  </td>
                  <td className="py-4 px-6 text-right">
                    <button
                      type="button"
                      onClick={() => handleOpenAction(std)}
                      disabled={std.status === 'Pending Verification'}
                      className={`px-3 py-1.5 rounded-xl text-xs font-semibold border transition-colors cursor-pointer ${
                        std.status === 'Active'
                          ? 'border-rose-200 text-rose-600 hover:bg-rose-50'
                          : 'border-emerald-200 text-emerald-700 bg-emerald-50 hover:bg-emerald-100'
                      }`}
                    >
                      {std.status === 'Active'
                        ? 'Suspend Account'
                        : std.status === 'Pending Verification' ? 'Pending Verification' : 'Reactivate'}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {/* Confirmation Dialog */}
      <ConfirmDialog
        isOpen={dialogOpen}
        onClose={() => setDialogOpen(false)}
        onConfirm={handleConfirmAction}
        title={targetStudent?.status === 'Active' ? 'Suspend Student Account' : 'Reactivate Student Account'}
        message={`Are you sure you want to change the status of ${targetStudent?.name} to ${
          targetStudent?.status === 'Active' ? 'Suspended' : 'Active'
        }? This decision is logged in the permanent audit trail.`}
        confirmText={targetStudent?.status === 'Active' ? 'Confirm Suspension' : 'Reactivate'}
        variant={targetStudent?.status === 'Active' ? 'danger' : 'info'}
        loading={actionLoading}
      >
        {targetStudent?.status === 'Active' && (
          <label className="block mt-4">
            <span className="text-xs font-semibold text-[#09251C]">Suspension reason (required)</span>
            <textarea
              value={reason}
              onChange={(event) => setReason(event.target.value)}
              maxLength={500}
              rows={3}
              className="w-full mt-1 p-2 text-sm rounded-lg border border-[#E8D8C5] focus:outline-none focus:ring-1 focus:ring-[#09251C]"
              required
            />
          </label>
        )}
      </ConfirmDialog>
    </div>
  );
};

export default StudentManagement;
