import React, { useState, useEffect } from 'react';
import adminService from '../../services/adminService';
import Badge from '../../components/common/Badge';
import Button from '../../components/common/Button';
import ConfirmDialog from '../../components/common/ConfirmDialog';
import { Building2, Search, ShieldCheck } from 'lucide-react';
import { validateTextLength, getApiFieldErrors, getApiErrorMessage } from '../../utils/validation';

export const OwnerManagement = () => {
  const [owners, setOwners] = useState([]);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('All');
  const [loading, setLoading] = useState(true);
  const [moderationError, setModerationError] = useState('');

  // Dialog state
  const [dialogOpen, setDialogOpen] = useState(false);
  const [targetOwner, setTargetOwner] = useState(null);
  const [reason, setReason] = useState('');
  const [suspensionDays, setSuspensionDays] = useState(30);
  const [actionLoading, setActionLoading] = useState(false);

  const loadOwners = async () => {
    setLoading(true);
    try {
      const data = await adminService.getOwners({ search, status: statusFilter });
      setOwners(data);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadOwners();
  }, [search, statusFilter]);

  const handleOpenAction = (own) => {
    setTargetOwner(own);
    setReason('');
    setDialogOpen(true);
  };

  const handleConfirmAction = async () => {
    if (!targetOwner || actionLoading) return;
    setModerationError('');
    setActionLoading(true);
    const newStatus = targetOwner.status === 'Active' ? 'Suspended' : 'Active';
    if (newStatus === 'Suspended') {
      const reasonError = validateTextLength(reason, { required: true, min: 5, max: 1000, label: 'Suspension reason' });
      if (reasonError) {
        setActionLoading(false);
        setModerationError(reasonError);
        return;
      }
    }

    try {
      await adminService.toggleOwnerStatus(targetOwner.id, newStatus, reason, newStatus === 'Suspended' ? suspensionDays : null);
      setDialogOpen(false);
      loadOwners();
    } catch (err) {
      const mapped = getApiFieldErrors(err);
      setModerationError(Object.keys(mapped).length ? Object.values(mapped)[0] : getApiErrorMessage(err, 'Unable to update owner status.'));
    } finally {
      setActionLoading(false);
    }
  };

  return (
    <div className="space-y-6 pb-16">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-[#09251C] tracking-tight">
            House Owner Management
          </h1>
          <p className="text-xs text-[#647168] mt-0.5">
            Registered accommodation providers, verification standings, and listing permissions
          </p>
        </div>

        <span className="text-xs font-semibold text-[#09251C] bg-[#F8EADC] px-3.5 py-1.5 rounded-xl border border-[#09251C]/20 self-start sm:self-auto">
          {owners.length} Registered Owners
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
            placeholder="Search by owner name, email, town, or NIC reference..."
            className="w-full pl-10 pr-4 py-2 text-xs rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#09251C]"
          />
        </div>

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

      {/* Owners Table */}
      <div className="bg-white rounded-3xl border border-[#E8D8C5] shadow-xs overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs border-collapse">
            <thead>
              <tr className="border-b border-[#E8D8C5] text-[#647168] font-bold uppercase text-[10px] tracking-wider bg-[#F8EADC]">
                <th className="py-4 px-6">House Owner</th>
                <th className="py-4 px-6">Contact & Location</th>
                <th className="py-4 px-6">NIC Reference</th>
                <th className="py-4 px-6">CEB / Utility Record</th>
                <th className="py-4 px-6">Verification</th>
                <th className="py-4 px-6">Account Status</th>
                <th className="py-4 px-6 text-right">Access Controls</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {owners.map((own) => (
                <tr key={own.id} className="hover:bg-gray-50/50">
                  <td className="py-4 px-6">
                    <div className="flex items-center gap-3">
                      <img
                        src={own.avatar || 'https://images.unsplash.com/photo-1472099645785-5658abf4ff4e?auto=format&fit=crop&w=150&q=80'}
                        alt={own.name}
                        className="w-8 h-8 rounded-full object-cover border"
                      />
                      <div>
                        <div className="font-bold text-[#09251C]">{own.name}</div>
                        <div className="text-[11px] text-[#647168]">{own.email}</div>
                      </div>
                    </div>
                  </td>
                  <td className="py-4 px-6">
                    <div className="font-semibold text-[#09251C]">{own.phone}</div>
                    <div className="text-[11px] text-[#647168]">{own.city}</div>
                  </td>
                  <td className="py-4 px-6 font-mono font-bold text-[#09251C]">
                    {own.nic}
                  </td>
                  <td className="py-4 px-6 font-mono text-[#09251C]">
                    {own.electricityAccount || 'CEB-Pending'}
                  </td>
                  <td className="py-4 px-6">
                    <Badge status={own.verificationStatus} />
                  </td>
                  <td className="py-4 px-6">
                    <Badge status={own.status} />
                    {own.suspensionUntil && (
                      <div className="mt-1 text-[10px] text-rose-700">
                        Until {new Date(own.suspensionUntil).toLocaleString()}
                      </div>
                    )}
                    {own.complaintWarningAt && (
                      <div className="mt-1 text-[10px] text-amber-700">
                        Complaint warning{own.complaintWarningExplanation ? ' — explanation submitted' : ''}
                      </div>
                    )}
                  </td>
                  <td className="py-4 px-6 text-right">
                    <button
                      type="button"
                      onClick={() => handleOpenAction(own)}
                      disabled={own.status === 'Pending Verification'}
                      className={`px-3 py-1.5 rounded-xl text-xs font-semibold border transition-colors cursor-pointer ${
                        own.status === 'Active'
                          ? 'border-rose-200 text-rose-600 hover:bg-rose-50'
                          : 'border-emerald-200 text-emerald-700 bg-emerald-50 hover:bg-emerald-100'
                      }`}
                    >
                      {own.status === 'Active'
                        ? 'Suspend Owner'
                        : own.status === 'Pending Verification' ? 'Pending Verification' : 'Reactivate'}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <ConfirmDialog
        isOpen={dialogOpen}
        onClose={() => setDialogOpen(false)}
        onConfirm={handleConfirmAction}
        title={targetOwner?.status === 'Active' ? 'Suspend House Owner' : 'Reactivate House Owner'}
        message={`Are you sure you want to change the status of ${targetOwner?.name} to ${
          targetOwner?.status === 'Active' ? 'Suspended' : 'Active'
        }? When suspended, their property listings are automatically hidden from student discovery.`}
        confirmText={targetOwner?.status === 'Active' ? 'Confirm Suspension' : 'Reactivate'}
        variant={targetOwner?.status === 'Active' ? 'danger' : 'info'}
        loading={actionLoading}
      >
        {targetOwner?.status === 'Active' && (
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
        {targetOwner?.status === 'Active' && (
          <label className="block mt-3">
            <span className="text-xs font-semibold text-[#09251C]">Temporary suspension duration (days)</span>
            <input
              type="number"
              min={1}
              max={3650}
              value={suspensionDays}
              onChange={(event) => setSuspensionDays(Number(event.target.value))}
              className="w-full mt-1 p-2 text-sm rounded-lg border border-[#E8D8C5]"
            />
          </label>
        )}
      </ConfirmDialog>
    </div>
  );
};

export default OwnerManagement;
