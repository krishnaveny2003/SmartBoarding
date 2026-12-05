import React, { useState, useEffect } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import bookingService from '../../services/bookingService';
import paymentService from '../../services/paymentService';
import Badge from '../../components/common/Badge';
import Button from '../../components/common/Button';
import Modal from '../../components/common/Modal';
import ConfirmDialog from '../../components/common/ConfirmDialog';
import EmptyState from '../../components/common/EmptyState';
import {
  CalendarCheck,
  Calendar,
  Clock,
  User,
  Phone,
  Building,
  CreditCard,
  Ban,
  ArrowRight,
  Eye,
  FileText,
} from 'lucide-react';

export const BookingManagement = () => {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { user } = useAuth();

  const [bookings, setBookings] = useState([]);
  const [paymentNotice, setPaymentNotice] = useState(null);
  const [activeTab, setActiveTab] = useState('All');
  const [loading, setLoading] = useState(true);

  // Details Modal
  const [selectedBooking, setSelectedBooking] = useState(null);
  const [detailsModalOpen, setDetailsModalOpen] = useState(false);

  // Cancellation Dialog
  const [cancelDialogOpen, setCancelDialogOpen] = useState(false);
  const [bookingToCancel, setBookingToCancel] = useState(null);
  const [cancelReason, setCancelReason] = useState('Found alternate accommodation');
  const [cancelLoading, setCancelLoading] = useState(false);
  const [checkoutBookingId, setCheckoutBookingId] = useState(null);

  const fetchBookings = async () => {
    setLoading(true);
    try {
      const data = await bookingService.getBookings();
      setBookings(data);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    let active = true;
    const verifyCheckoutAndLoadBookings = async () => {
      const sessionId = searchParams.get('session_id');
      if (sessionId) {
        try {
          const payment = await paymentService.verifyBookingHoldingFeePayment(sessionId);
          if (active) {
            setPaymentNotice(payment.status === 'Paid'
              ? { type: 'success', message: 'Stripe confirmed the Rs. 200 holding fee. Your request is now with the owner.' }
              : { type: 'warning', message: 'Stripe has not confirmed the holding-fee payment yet. Refresh this page in a moment.' });
          }
        } catch (error) {
          if (active) {
            setPaymentNotice({
              type: 'error',
              message: error.message || 'The holding-fee payment could not be verified.',
            });
          }
        }
        await fetchBookings();
        if (active) navigate('/student/bookings', { replace: true });
        return;
      }
      await fetchBookings();
    };

    verifyCheckoutAndLoadBookings();
    return () => {
      active = false;
    };
  }, [user, searchParams, navigate]);

  const handleOpenCancelDialog = (booking, e) => {
    e.stopPropagation();
    setBookingToCancel(booking);
    setCancelDialogOpen(true);
  };

  const handleConfirmCancel = async () => {
    if (!bookingToCancel) return;
    setCancelLoading(true);
    try {
      await bookingService.cancelBooking(bookingToCancel.id, cancelReason, user?.name);
      setCancelDialogOpen(false);
      fetchBookings();
    } catch (err) {
      alert(err.message);
    } finally {
      setCancelLoading(false);
    }
  };

  const handlePayHoldingFee = async (booking) => {
    setCheckoutBookingId(booking.id);
    try {
      const checkout = await paymentService.createBookingHoldingFeeCheckout(booking.id);
      if (checkout.status === 'Paid') {
        await fetchBookings();
        setPaymentNotice({
          type: 'success',
          message: 'Stripe confirmed the Rs. 200 holding fee. Your request is now with the owner.',
        });
        return;
      }
      if (checkout.status === 'Processing') {
        setPaymentNotice({
          type: 'warning',
          message: 'Stripe is still processing this payment. Please refresh your bookings shortly.',
        });
        return;
      }
      if (checkout.status === 'Cancelled') {
        await fetchBookings();
        setPaymentNotice({
          type: 'error',
          message: 'The checkout session expired and this booking was cancelled. Please submit a new request.',
        });
        return;
      }
      if (!checkout.checkoutUrl) {
        throw new Error('Stripe did not return a holding-fee checkout URL.');
      }
      window.location.assign(checkout.checkoutUrl);
    } catch (err) {
      alert(err.message || 'Unable to start the holding-fee checkout.');
    } finally {
      setCheckoutBookingId(null);
    }
  };

  const tabs = [
    'All',
    'Requested',
    'Pending',
    'Confirmed',
    'Rejected',
    'Completed',
  ];

  const filteredBookings = bookings.filter((b) => {
    if (activeTab === 'All') return true;
    if (activeTab === 'Pending') return b.status === 'Pending' || b.status === 'Payment Pending' || b.status === 'Owner Accepted';
    return b.status === activeTab;
  });

  return (
    <div className="space-y-6 pb-16">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-[#09251C] tracking-tight">
            My Boarding Bookings
          </h1>
          <p className="text-xs text-[#647168] mt-0.5">
            Track your room requests, owner approvals, and confirmed university boarding stays
          </p>
        </div>

        <Button
          variant="primary"
          size="sm"
          onClick={() => navigate('/student/find')}
        >
          Request New Boarding
        </Button>
      </div>

      {paymentNotice && (
        <div
          role="status"
          className={`rounded-2xl border p-4 text-sm ${
            paymentNotice.type === 'success'
              ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
              : paymentNotice.type === 'warning'
                ? 'border-amber-200 bg-amber-50 text-amber-800'
                : 'border-rose-200 bg-rose-50 text-rose-800'
          }`}
        >
          {paymentNotice.message}
        </div>
      )}

      {/* Filter Tabs */}
      <div className="flex gap-2 overflow-x-auto pb-1 border-b border-[#E8D8C5]">
        {tabs.map((tab) => {
          const count = tab === 'All'
            ? bookings.length
            : bookings.filter((b) => (tab === 'Pending' ? b.status === 'Pending' || b.status === 'Payment Pending' || b.status === 'Owner Accepted' : b.status === tab)).length;
          return (
            <button
              key={tab}
              type="button"
              onClick={() => setActiveTab(tab)}
              className={`px-3.5 py-2 text-xs font-bold rounded-xl transition-all shrink-0 cursor-pointer ${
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

      {/* Bookings List */}
      {loading ? (
        <div className="py-20 text-center text-xs text-[#647168]">Loading bookings...</div>
      ) : filteredBookings.length === 0 ? (
        <EmptyState
          icon={CalendarCheck}
          title={`No ${activeTab === 'All' ? '' : activeTab} bookings found`}
          description="You do not have any room requests currently matching this filter."
          actionLabel="Find Boarding Places"
          onAction={() => navigate('/student/find')}
        />
      ) : (
        <div className="space-y-4">
          {filteredBookings.map((b) => {
            const canCancel = b.status === 'Requested' || b.status === 'Pending' || b.status === 'Payment Pending' || b.status === 'Owner Accepted';
            const canPayHoldingFee = b.status === 'Requested' && !b.holdingFeePaid;
            const canPayFinalAmount = b.status === 'Confirmed'
              && b.holdingFeePaid
              && String(b.paymentStatus).toUpperCase() !== 'PAID';

            return (
              <div
                key={b.id}
                onClick={() => {
                  setSelectedBooking(b);
                  setDetailsModalOpen(true);
                }}
                className="bg-white rounded-2xl p-5 border border-[#E8D8C5] hover:border-[#09251C]/30 hover:shadow-md transition-all flex flex-col md:flex-row md:items-center justify-between gap-4 cursor-pointer"
              >
                <div className="space-y-2">
                  <div className="flex items-center gap-2">
                    <span className="text-xs font-mono font-bold text-[#647168]">#{b.id}</span>
                    <Badge status={b.status} />
                    <span className="text-xs text-[#647168]">
                      Requested: {new Date(b.requestedAt || 0).toLocaleDateString()}
                    </span>
                  </div>

                  <h3 className="text-base font-bold text-[#09251C]">
                    {b.propertyName}
                  </h3>

                  <div className="flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-[#647168]">
                    <span>
                      Room: <strong>{b.roomNumber}</strong> ({b.roomType})
                      {b.bedNumber ? ` • Bed ${b.bedNumber}` : ''}
                    </span>
                    <span>•</span>
                    <span>Move-in: <strong>{b.moveInDate}</strong></span>
                    <span>•</span>
                    <span>Payment: <strong className="text-[#09251C]">{b.paymentOption === 'PHYSICAL' ? 'Physical to Owner' : 'Online on Website'}</strong></span>
                    <span>•</span>
                    <span>Owner: {b.ownerName}</span>
                    <span>•</span>
                    <span>Holding fee: <strong>{b.holdingFeePaid ? 'Paid' : 'Not paid'}</strong></span>
                  </div>
                </div>

                {/* Right action block */}
                <div className="flex items-center justify-between md:justify-end gap-4 pt-3 md:pt-0 border-t md:border-t-0 border-gray-100">
                  <div className="text-right">
                    <div className="text-base font-extrabold text-[#09251C]">
                      Rs. {Number(b.monthlyRent).toLocaleString()}
                    </div>
                    <div className="text-[10px] text-[#647168]">Deposit: Rs. {Number(b.depositAmount || b.monthlyRent).toLocaleString()}</div>
                  </div>

                  <div className="flex items-center gap-2">
                    {canPayHoldingFee && (
                      <button
                        type="button"
                        disabled={checkoutBookingId === b.id}
                        onClick={(e) => {
                          e.stopPropagation();
                          handlePayHoldingFee(b);
                        }}
                        className="px-3.5 py-2 rounded-xl bg-[#A55704] text-[#09251C] text-xs font-bold hover:bg-[#824304] transition-colors shadow-xs disabled:opacity-60"
                      >
                        {checkoutBookingId === b.id ? 'Opening Stripe...' : 'Pay Rs. 200 Fee'}
                      </button>
                    )}

                    {canPayFinalAmount && (
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          navigate('/student/payments');
                        }}
                        className="px-3.5 py-2 rounded-xl bg-[#A55704] text-[#09251C] text-xs font-bold hover:bg-[#824304] transition-colors shadow-xs"
                      >
                        Pay Final Rent & Deposit
                      </button>
                    )}

                    {canCancel && (
                      <button
                        type="button"
                        onClick={(e) => handleOpenCancelDialog(b, e)}
                        className="p-2 rounded-xl border border-rose-200 text-rose-600 hover:bg-rose-50 text-xs font-semibold"
                        title="Cancel Request"
                      >
                        <Ban className="w-4 h-4" />
                      </button>
                    )}

                    <button
                      type="button"
                      onClick={() => setSelectedBooking(b)}
                      className="p-2 rounded-xl bg-[#F8EADC] hover:bg-gray-100 text-[#09251C] cursor-pointer"
                      title="View Details"
                    >
                      <Eye className="w-4 h-4" />
                    </button>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Booking Details Modal */}
      {selectedBooking && (
        <Modal
          isOpen={detailsModalOpen}
          onClose={() => setDetailsModalOpen(false)}
          title={`Booking Details #${selectedBooking.id}`}
          subtitle={selectedBooking.propertyName}
          maxWidth="max-w-xl"
        >
          <div className="space-y-5 text-xs">
            <div className="flex items-center justify-between p-3.5 rounded-2xl bg-[#F8EADC] border border-[#E8D8C5]">
              <div>
                <span className="text-[10px] uppercase font-bold text-[#647168]">Current Booking Status</span>
                <div className="mt-1">
                  <Badge status={selectedBooking.status} />
                </div>
              </div>
              <div className="text-right">
                <span className="text-[10px] uppercase font-bold text-[#647168]">Monthly Rental</span>
                <div className="text-base font-extrabold text-[#09251C]">
                  Rs. {Number(selectedBooking.monthlyRent).toLocaleString()}
                </div>
              </div>
            </div>

            <div className="grid grid-cols-2 gap-4">
              <div>
                <span className="text-[#647168]">Property</span>
                <div className="font-bold text-[#09251C]">{selectedBooking.propertyName}</div>
              </div>
              <div>
                <span className="text-[#647168]">Room Assigned</span>
                <div className="font-bold text-[#09251C]">
                  {selectedBooking.roomNumber} ({selectedBooking.roomType})
                  {selectedBooking.bedNumber ? ` • Bed ${selectedBooking.bedNumber}` : ''}
                </div>
              </div>
              <div>
                <span className="text-[#647168]">Move-in Date</span>
                <div className="font-bold text-[#09251C]">{selectedBooking.moveInDate}</div>
              </div>
              <div>
                <span className="text-[#647168]">Stay Duration</span>
                <div className="font-bold text-[#09251C]">{selectedBooking.stayDurationMonths} months</div>
              </div>
              <div>
                <span className="text-[#647168]">House Owner</span>
                <div className="font-bold text-[#09251C]">{selectedBooking.ownerName} ({selectedBooking.ownerPhone})</div>
              </div>
              <div>
                <span className="text-[#647168]">Payment Option</span>
                <div className="font-bold text-[#09251C]">
                  {selectedBooking.paymentOption === 'PHYSICAL' ? 'Physical Payment to Owner (Upon Visit)' : 'Online Payment via Website'}
                </div>
              </div>
              <div>
                <span className="text-[#647168]">Booking Holding Fee</span>
                <div className="font-bold text-emerald-700">
                  {selectedBooking.holdingFeePaid
                    ? `Rs. 200 Paid${selectedBooking.holdingFeeTransactionId ? ` · ${selectedBooking.holdingFeeTransactionId}` : ''}`
                    : 'Rs. 200 due'}
                </div>
              </div>
              <div>
                <span className="text-[#647168]">Transaction Reference</span>
                <div className="font-mono text-[#09251C] font-semibold">
                  {selectedBooking.transactionId || (selectedBooking.holdingFeePaid ? 'Awaiting Final Payment' : 'Not paid')}
                </div>
              </div>
            </div>

            {selectedBooking.rejectionReason && (
              <div className="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-800">
                <strong>Rejection Rationale:</strong> {selectedBooking.rejectionReason}
              </div>
            )}

            {selectedBooking.cancellationReason && (
              <div className="p-3 rounded-xl bg-amber-50 border border-amber-200 text-amber-800">
                <strong>Cancellation Rationale:</strong> {selectedBooking.cancellationReason}
              </div>
            )}

            {selectedBooking.specialNotes && (
              <div className="p-3 rounded-xl bg-gray-50 border border-gray-200">
                <strong>Student Notes:</strong> {selectedBooking.specialNotes}
              </div>
            )}

            <div className="flex justify-end gap-2 pt-3 border-t border-[#E8D8C5]">
              {selectedBooking.status === 'Requested' && !selectedBooking.holdingFeePaid && (
                <Button
                  variant="accent"
                  size="md"
                  onClick={() => handlePayHoldingFee(selectedBooking)}
                  disabled={checkoutBookingId === selectedBooking.id}
                >
                  {checkoutBookingId === selectedBooking.id ? 'Opening Stripe...' : 'Pay Rs. 200 Holding Fee'}
                </Button>
              )}
              {selectedBooking.status === 'Confirmed'
                && selectedBooking.holdingFeePaid
                && String(selectedBooking.paymentStatus).toUpperCase() !== 'PAID' && (
                <Button
                  variant="accent"
                  size="md"
                  onClick={() => {
                    setDetailsModalOpen(false);
                    navigate('/student/payments');
                  }}
                >
                  Pay Final Rent & Deposit
                </Button>
              )}
              <Button
                variant="outline"
                size="md"
                onClick={() => setDetailsModalOpen(false)}
              >
                Close
              </Button>
            </div>
          </div>
        </Modal>
      )}

      {/* Cancellation Confirmation Dialog */}
      <ConfirmDialog
        isOpen={cancelDialogOpen}
        onClose={() => setCancelDialogOpen(false)}
        onConfirm={handleConfirmCancel}
        title="Cancel Booking Request"
        message={`Are you sure you want to cancel your booking request for ${bookingToCancel?.propertyName}? This action will record an immutable cancellation note.`}
        confirmText="Confirm Cancellation"
        variant="danger"
        loading={cancelLoading}
      />
    </div>
  );
};

export default BookingManagement;
