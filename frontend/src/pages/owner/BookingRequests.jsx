import React, { useState, useEffect } from 'react';
import { useAuth } from '../../context/AuthContext';
import bookingService from '../../services/bookingService';
import Badge from '../../components/common/Badge';
import Button from '../../components/common/Button';
import Modal from '../../components/common/Modal';
import ConfirmDialog from '../../components/common/ConfirmDialog';
import EmptyState from '../../components/common/EmptyState';
import FieldError from '../../components/common/FieldError';
import { validateTextLength, getApiFieldErrors, getApiErrorMessage } from '../../utils/validation';
import {
  Inbox,
  CheckCircle,
  XCircle,
  Calendar,
  User,
  Phone,
  Mail,
  GraduationCap,
  Clock,
  ArrowRight,
} from 'lucide-react';

export const BookingRequests = () => {
  const { user } = useAuth();
  const [requests, setRequests] = useState([]);
  const [activeTab, setActiveTab] = useState('All');
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  // Accept Dialog
  const [acceptDialogOpen, setAcceptDialogOpen] = useState(false);
  const [targetBooking, setTargetBooking] = useState(null);
  const [actionLoading, setActionLoading] = useState(false);
  const [rejectErrors, setRejectErrors] = useState({});

  // Reject Modal
  const [rejectModalOpen, setRejectModalOpen] = useState(false);
  const [rejectionReason, setRejectionReason] = useState('Room capacity is full for the requested term.');

  const loadRequests = async () => {
    setLoading(true);
    try {
      const data = await bookingService.getBookings();
      setRequests(data);
      setLoadError('');
    } catch (error) {
      setLoadError(error.message || 'Booking requests could not be loaded.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadRequests();
  }, [user]);

  const handleOpenAccept = (b) => {
    setTargetBooking(b);
    setAcceptDialogOpen(true);
  };

  const handleConfirmAccept = async () => {
    if (!targetBooking) return;
    setActionLoading(true);
    try {
      await bookingService.acceptBooking(targetBooking.id);
      setAcceptDialogOpen(false);
      loadRequests();
    } catch (err) {
      setLoadError(getApiErrorMessage(err, 'Unable to accept the booking.'));
    } finally {
      setActionLoading(false);
    }
  };

  const handleOpenReject = (b) => {
    setTargetBooking(b);
    setRejectModalOpen(true);
  };

  const handleConfirmReject = async (e) => {
    e.preventDefault();
    if (!targetBooking || actionLoading) return;
    setRejectErrors({});
    const reasonError = validateTextLength(rejectionReason, { required: true, max: 1000, label: 'Rejection reason' });
    if (reasonError) { setRejectErrors({ rejectionReason: reasonError }); return; }
    setActionLoading(true);
    try {
      await bookingService.rejectBooking(targetBooking.id, rejectionReason);
      setRejectModalOpen(false);
      loadRequests();
    } catch (err) {
      const mapped = getApiFieldErrors(err);
      setRejectErrors(mapped);
      if (!Object.keys(mapped).length) setLoadError(getApiErrorMessage(err, 'Unable to reject the booking.'));
    } finally {
      setActionLoading(false);
    }
  };

  const tabs = ['All', 'Requested', 'Pending', 'Confirmed', 'Rejected', 'Completed'];

  const filtered = requests.filter((r) => {
    if (activeTab === 'All') return true;
    if (activeTab === 'Pending') return r.status === 'Pending' || r.status === 'Payment Pending' || r.status === 'Owner Accepted';
    return r.status === activeTab;
  });

  return (
    <div className="space-y-6 pb-16">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-[#09251C] tracking-tight">
            Student Booking Requests
          </h1>
          <p className="text-xs text-[#647168] mt-0.5">
            Review incoming room applications and issue acceptance confirmations
          </p>
        </div>

        <span className="text-xs font-semibold text-[#09251C] bg-[#F8EADC] px-3 py-1.5 rounded-xl border border-[#09251C]/20 self-start sm:self-auto">
          {requests.filter((r) => r.status === 'Requested').length} Awaiting Decision
        </span>
      </div>

      {/* Tabs */}
      <div className="flex gap-2 overflow-x-auto pb-1 border-b border-[#E8D8C5]">
        {tabs.map((tab) => {
          const count = tab === 'All' ? requests.length : requests.filter((r) => r.status === tab).length;
          return (
            <button
              key={tab}
              type="button"
              onClick={() => setActiveTab(tab)}
              className={`px-3.5 py-2 text-xs font-bold rounded-xl transition-all cursor-pointer ${
                activeTab === tab
                  ? 'bg-[#09251C] text-white shadow-xs'
                  : 'text-[#647168] hover:text-[#09251C] hover:bg-[#F8EADC]'
              }`}
            >
              {tab} {count > 0 && <span className="ml-1 opacity-80 font-normal">({count})</span>}
            </button>
          );
        })}
      </div>

      {/* Request Cards */}
      {loading ? (
        <div className="py-20 text-center text-xs text-[#647168]">Loading requests...</div>
      ) : loadError ? (
        <div role="alert" className="rounded-2xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-700">
          {loadError}
        </div>
      ) : filtered.length === 0 ? (
        <EmptyState
          icon={Inbox}
          title={`No ${activeTab === 'All' ? '' : activeTab} requests`}
          description="New student boarding applications will appear here."
        />
      ) : (
        <div className="space-y-4">
          {filtered.map((req) => {
            const isRequested = req.status === 'Requested';
            return (
              <div
                key={req.id}
                className="bg-white rounded-3xl p-6 border border-[#E8D8C5] shadow-xs hover:border-[#09251C]/30 transition-all space-y-4"
              >
                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 pb-3 border-b border-gray-100">
                  <div className="flex items-center gap-2">
                    <span className="font-mono text-xs font-bold text-[#647168]">#{req.id}</span>
                    <Badge status={req.status} />
                    <span className="text-xs text-[#647168]">
                      • Submitted on {new Date(req.requestedAt).toLocaleDateString()}
                    </span>
                  </div>

                  <div className="text-right">
                    <span className="text-base font-extrabold text-[#09251C]">
                      Rs. {Number(req.monthlyRent).toLocaleString()}
                    </span>
                    <span className="text-[10px] text-[#647168]"> / month</span>
                  </div>
                </div>

                {/* Details grid */}
                <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4 text-xs">
                  <div className="space-y-1">
                    <span className="text-[10px] uppercase font-bold text-[#647168]">Student Information</span>
                    <div className="font-bold text-[#09251C] flex items-center gap-1.5">
                      <User className="w-3.5 h-3.5 text-[#09251C]" /> {req.studentName}
                    </div>
                    <div className="text-[#647168]">{req.studentUniversity}</div>
                    <div className="text-[11px] text-[#647168] flex items-center gap-1">
                      <Phone className="w-3 h-3 text-[#A55704]" /> {req.studentPhone}
                    </div>
                  </div>

                  <div className="space-y-1">
                    <span className="text-[10px] uppercase font-bold text-[#647168]">Property & Room</span>
                    <div className="font-bold text-[#09251C]">{req.propertyName}</div>
                    <div className="text-[#647168]">
                      {req.roomNumber} ({req.roomType}){req.bedNumber ? ` • Bed ${req.bedNumber}` : ''}
                    </div>
                  </div>

                  <div className="space-y-1">
                    <span className="text-[10px] uppercase font-bold text-[#647168]">Requested Term</span>
                    <div className="font-bold text-[#09251C] flex items-center gap-1.5">
                      <Calendar className="w-3.5 h-3.5 text-[#A55704]" /> Move-in: {req.moveInDate}
                    </div>
                    <div className="text-[#647168]">Duration: {req.stayDurationMonths} months</div>
                  </div>

                  <div className="space-y-1">
                    <span className="text-[10px] uppercase font-bold text-[#647168]">Payment / Reference</span>
                    <div className="font-semibold text-[#09251C]">Status: {req.paymentStatus}</div>
                    <div className="text-[11px] text-[#647168]">
                      Option: <span className="font-bold text-[#09251C]">{req.paymentOption === 'PHYSICAL' ? 'Physical to Owner' : 'Online Website'}</span>
                    </div>
                    {req.holdingFeeTransactionId && (
                      <div className="text-[10px] text-emerald-700 font-medium">✓ Holding Fee Rs. 200 Paid</div>
                    )}
                    {!req.holdingFeePaid && (
                      <div className="text-[10px] text-amber-700 font-medium">
                        Awaiting Rs. 200 holding fee before acceptance
                      </div>
                    )}
                    {req.transactionId && (
                      <div className="font-mono text-[10px] text-[#09251C] font-bold">{req.transactionId}</div>
                    )}
                  </div>
                </div>

                {req.specialNotes && (
                  <div className="p-3 rounded-xl bg-[#F8EADC] border border-[#E8D8C5] text-xs text-[#647168]">
                    <strong>Student Note:</strong> {req.specialNotes}
                  </div>
                )}

                {/* Action buttons if status is Requested */}
                {isRequested && (
                  <div className="pt-3 border-t border-gray-100 flex justify-end gap-2">
                    <Button
                      variant="dangerOutline"
                      size="sm"
                      icon={XCircle}
                      onClick={() => handleOpenReject(req)}
                    >
                      Decline Request
                    </Button>
                    <Button
                      variant="primary"
                      size="sm"
                      icon={CheckCircle}
                      disabled={!req.holdingFeePaid}
                      onClick={() => handleOpenAccept(req)}
                    >
                      Accept Booking Request
                    </Button>
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}

      {/* Accept Confirmation Dialog */}
      <ConfirmDialog
        isOpen={acceptDialogOpen}
        onClose={() => setAcceptDialogOpen(false)}
        onConfirm={handleConfirmAccept}
        title="Accept Student Booking Request"
        message={`Confirm acceptance of ${targetBooking?.studentName}'s booking for ${targetBooking?.roomNumber} at ${targetBooking?.propertyName}? Status will advance to "Pending" awaiting final rent payment/settlement (${targetBooking?.paymentOption === 'PHYSICAL' ? 'Physical cash upon visit' : 'Online payment on website'}).`}
        confirmText="Confirm Acceptance"
        variant="info"
        loading={actionLoading}
      />

      {/* Reject Modal with Mandatory Rationale */}
      <Modal
        isOpen={rejectModalOpen}
        onClose={() => setRejectModalOpen(false)}
        title="Decline Booking Request"
        subtitle={`Provide a polite rationale for student ${targetBooking?.studentName}`}
        maxWidth="max-w-md"
      >
        <form onSubmit={handleConfirmReject} className="space-y-4 text-xs">
          <div>
            <label className="block font-bold text-[#09251C] mb-1">Reason for Declining *</label>
            <select
              value={rejectionReason}
              onChange={(e) => setRejectionReason(e.target.value)}
              className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] focus:ring-1 focus:ring-[#09251C]"
            >
              <option value="Room capacity is full for the requested term.">Room capacity is full for the requested term</option>
              <option value="Requested move-in date is outside our availability schedule.">Move-in date is outside our availability schedule</option>
              <option value="Gender mismatch with current residential wing.">Gender mismatch with current residential wing</option>
              <option value="Undergoing scheduled facility renovations.">Undergoing scheduled facility renovations</option>
            </select>
            <FieldError id="booking-reject-reason-error" message={rejectErrors.rejectionReason} />
          </div>

          <div className="flex justify-end gap-2 pt-2 border-t border-[#E8D8C5]">
            <Button variant="outline" size="sm" onClick={() => setRejectModalOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" variant="danger" size="sm" loading={actionLoading}>
              Decline Application
            </Button>
          </div>
        </form>
      </Modal>
    </div>
  );
};

export default BookingRequests;
