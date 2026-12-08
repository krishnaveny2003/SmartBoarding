import React, { useState, useEffect } from 'react';
import { useAuth } from '../../context/AuthContext';
import paymentService from '../../services/paymentService';
import bookingService from '../../services/bookingService';
import Modal from '../../components/common/Modal';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import EmptyState from '../../components/common/EmptyState';
import BrandWordmark from '../../components/common/BrandWordmark';
import FieldError from '../../components/common/FieldError';
import { isAllowedValue, getApiFieldErrors, getApiErrorMessage } from '../../utils/validation';
import {
  CreditCard,
  Building,
  CheckCircle,
  Clock,
  Printer,
  ShieldCheck,
  FileText,
  QrCode,
} from 'lucide-react';
import { PAYMENT_METHODS } from '../../constants';

export const PaymentInterface = () => {
  const { user } = useAuth();
  const [payments, setPayments] = useState([]);
  const [pendingBookings, setPendingBookings] = useState([]);
  const [paymentNotice, setPaymentNotice] = useState(null);

  // Active Payment Modal State
  const [paymentModalOpen, setPaymentModalOpen] = useState(false);
  const [targetBooking, setTargetBooking] = useState(null);
  const [paymentMethod, setPaymentMethod] = useState(PAYMENT_METHODS.CARD_SANDBOX);
  const paymentPurpose = 'First Month Rent & Security Deposit';
  const [isProcessing, setIsProcessing] = useState(false);
  const [paymentSuccessData, setPaymentSuccessData] = useState(null);

  // Receipt Modal State
  const [receiptModalOpen, setReceiptModalOpen] = useState(false);
  const [activeReceipt, setActiveReceipt] = useState(null);
  const [loadingReceiptId, setLoadingReceiptId] = useState(null);
  const [paymentErrors, setPaymentErrors] = useState({});

  const loadPaymentData = async () => {
    const [userPayments, allBookings] = await Promise.all([
      paymentService.getPayments(),
      bookingService.getBookings(),
    ]);
    const updateBookings = (bookings) => setPendingBookings(bookings.filter(
      (booking) => booking.status === 'Confirmed'
        && booking.holdingFeePaid
        && String(booking.paymentStatus).toUpperCase() !== 'PAID'
    ));
    setPayments(userPayments);
    updateBookings(allBookings);

    const pendingCheckoutBookings = allBookings.filter(
      (booking) => booking.status === 'Confirmed'
        && booking.holdingFeePaid
        && String(booking.paymentStatus).toUpperCase() === 'PENDING'
    );
    if (pendingCheckoutBookings.length === 0) return;

    try {
      const verifiedPayments = await Promise.all(
        pendingCheckoutBookings.map((booking) => paymentService.verifyBookingFinalPayment(booking.id))
      );
      const paid = verifiedPayments.some((payment) => payment.status === 'Paid');
      const cancelled = verifiedPayments.some((payment) => payment.status === 'Cancelled');
      const [refreshedPayments, refreshedBookings] = await Promise.all([
        paymentService.getPayments(),
        bookingService.getBookings(),
      ]);
      setPayments(refreshedPayments);
      updateBookings(refreshedBookings);
      if (paid) {
        setPaymentNotice({ type: 'success', message: 'Stripe confirmed your rental payment. Your booking payment status is now paid.' });
      } else if (cancelled) {
        setPaymentNotice({ type: 'warning', message: 'A checkout session expired before payment was confirmed. You can start a new payment.' });
      }
    } catch (error) {
      setPaymentNotice({
        type: 'error',
        message: error.message || 'The pending Stripe payment could not be verified.',
      });
    }
  };

  useEffect(() => {
    loadPaymentData().catch((error) => {
      setPaymentNotice({
        type: 'error',
        message: error.message || 'Payment and booking records could not be loaded.',
      });
    });
  }, [user]);

  const handleOpenPaymentModal = (booking) => {
    setTargetBooking(booking);
    setPaymentSuccessData(null);
    setPaymentModalOpen(true);
  };

  const handleProcessPayment = async (e) => {
    e.preventDefault();
    if (!targetBooking) return;
    if (isProcessing) return;
    setPaymentErrors({});
    if (!isAllowedValue(paymentMethod, [
      PAYMENT_METHODS.CARD_SANDBOX,
      'Physical Cash Payment to House Owner',
      PAYMENT_METHODS.BANK_TRANSFER,
      PAYMENT_METHODS.LANKA_QR,
    ])) {
      setPaymentErrors({ paymentMethod: 'Choose a supported payment method.' });
      return;
    }

    setIsProcessing(true);
    try {
      const paymentResult = await paymentService.processSandboxPayment({
        bookingId: targetBooking.id,
        paymentPurpose,
        paymentMethod,
      });
      if (paymentResult?.status === 'Paid') {
        setPaymentModalOpen(false);
        await loadPaymentData();
        setPaymentNotice({ type: 'success', message: 'Stripe confirmed your rental payment. Your booking payment status is now paid.' });
        return;
      }
      if (paymentResult?.status === 'Processing') {
        setPaymentModalOpen(false);
        setPaymentNotice({ type: 'warning', message: 'Stripe is still processing your payment. Your status will update once Stripe confirms it.' });
        return;
      }
      if (paymentResult?.checkoutUrl) {
        window.location.assign(paymentResult.checkoutUrl);
        return;
      }
      throw new Error('Stripe has not confirmed payment and did not return a checkout link.');
    } catch (err) {
      const mapped = getApiFieldErrors(err);
      setPaymentErrors(mapped);
      if (!Object.keys(mapped).length) setPaymentErrors({ general: getApiErrorMessage(err, 'Payment processing failed.') });
    } finally {
      setIsProcessing(false);
    }
  };

  const handleViewReceipt = async (payment) => {
    if (payment.status !== 'Paid') return;

    setLoadingReceiptId(payment.id);
    try {
      const receipt = await paymentService.getReceipt(payment.id);
      setActiveReceipt(receipt);
      setReceiptModalOpen(true);
    } catch (error) {
      alert(error.message || 'The payment receipt could not be loaded.');
    } finally {
      setLoadingReceiptId(null);
    }
  };

  const handlePrintReceipt = () => {
    window.print();
  };

  return (
    <div className="space-y-8 pb-16">
      <div>
        <h1 className="text-2xl font-black text-[#09251C] tracking-tight">
          Payments & Rental Transactions
        </h1>
        <p className="text-xs text-[#647168] mt-0.5">
          Secure sandbox payment gateway with immutable transaction records and automated receipts
        </p>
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

      {/* 1. Pending Payments Alert Section */}
      {pendingBookings.length > 0 && (
        <div className="bg-amber-50/70 border border-amber-200 rounded-3xl p-6 space-y-4">
          <div className="flex items-center gap-2 text-sm font-bold text-amber-900">
            <Clock className="w-4 h-4 text-[#A55704]" />
            Final Rent & Deposit Payments Due ({pendingBookings.length})
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {pendingBookings.map((b) => (
              <div
                key={b.id}
                className="bg-white rounded-2xl p-4 border border-amber-200/60 shadow-xs flex items-center justify-between gap-4"
              >
                <div>
                  <h4 className="font-bold text-xs text-[#09251C]">{b.propertyName}</h4>
                  <p className="text-[11px] text-[#647168]">
                    {b.roomNumber} • Move-in: {b.moveInDate}
                  </p>
                  <p className="text-xs font-extrabold text-[#09251C] mt-1">
                    Total Due: Rs. {(Number(b.monthlyRent || 0) + Number(b.depositAmount ?? 0)).toLocaleString()}
                  </p>
                </div>

                <Button
                  variant="accent"
                  size="sm"
                  onClick={() => handleOpenPaymentModal(b)}
                >
                  Pay Now
                </Button>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* 2. Transaction History Table */}
      <div className="bg-white rounded-3xl p-6 border border-[#E8D8C5] shadow-xs space-y-4">
        <div className="flex items-center justify-between">
          <div>
            <h3 className="text-base font-bold text-[#09251C]">Transaction History</h3>
            <p className="text-xs text-[#647168]">Official receipts for rent and security deposit payments</p>
          </div>
          <span className="text-xs text-[#647168] font-semibold">{payments.length} transactions</span>
        </div>

        {payments.length === 0 ? (
          <EmptyState
            icon={CreditCard}
            title="No payment records yet"
            description="Once your booking request is accepted by a house owner, you will be able to submit payment here."
          />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs border-collapse">
              <thead>
                <tr className="border-b border-[#E8D8C5] text-[#647168] font-bold uppercase text-[10px] tracking-wider bg-[#F8EADC]">
                  <th className="py-3 px-4">Transaction Ref</th>
                  <th className="py-3 px-4">Property & Room</th>
                  <th className="py-3 px-4">Purpose</th>
                  <th className="py-3 px-4">Method</th>
                  <th className="py-3 px-4">Date</th>
                  <th className="py-3 px-4">Amount (LKR)</th>
                  <th className="py-3 px-4">Status</th>
                  <th className="py-3 px-4 text-right">Receipt</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {payments.map((p) => (
                  <tr key={p.id} className="hover:bg-gray-50/50">
                    <td className="py-3.5 px-4 font-mono font-bold text-[#09251C]">
                      {p.transactionRef}
                    </td>
                    <td className="py-3.5 px-4">
                      <div className="font-bold text-[#09251C]">{p.propertyName}</div>
                      <div className="text-[10px] text-[#647168]">{p.roomNumber}</div>
                    </td>
                    <td className="py-3.5 px-4 text-[#647168]">{p.paymentPurpose}</td>
                    <td className="py-3.5 px-4 text-[#647168]">{p.paymentMethod}</td>
                    <td className="py-3.5 px-4 text-[#647168]">
                      {p.paidAt ? new Date(p.paidAt).toLocaleDateString() : 'N/A'}
                    </td>
                    <td className="py-3.5 px-4 font-extrabold text-[#09251C]">
                      Rs. {Number(p.amount).toLocaleString()}
                    </td>
                    <td className="py-3.5 px-4">
                      <Badge status={p.status} />
                    </td>
                    <td className="py-3.5 px-4 text-right">
                      {p.status === 'Paid' ? (
                        <button
                          type="button"
                          onClick={() => handleViewReceipt(p)}
                          disabled={loadingReceiptId === p.id}
                          className="px-2.5 py-1 rounded-lg border border-[#E8D8C5] hover:bg-[#F8EADC] text-[#09251C] font-semibold text-[11px] inline-flex items-center gap-1 cursor-pointer disabled:opacity-50"
                        >
                          <FileText className="w-3.5 h-3.5" />
                          {loadingReceiptId === p.id ? 'Loading' : 'Receipt'}
                        </button>
                      ) : (
                        <span className="text-[11px] text-[#647168]">Available after payment</span>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Payment Processing Modal */}
      {targetBooking && (
        <Modal
          isOpen={paymentModalOpen}
          onClose={() => setPaymentModalOpen(false)}
          title="Secure Rental Payment"
          subtitle={`Booking Reference: #${targetBooking.id}`}
          maxWidth="max-w-lg"
        >
          {paymentSuccessData ? (
            <div className="text-center py-6 space-y-4">
              <div className="w-14 h-14 rounded-full bg-emerald-50 text-emerald-600 flex items-center justify-center mx-auto">
                <CheckCircle className="w-8 h-8" />
              </div>
              <div>
                <h4 className="text-lg font-bold text-[#09251C]">Payment Verified & Confirmed!</h4>
                <p className="text-xs text-[#647168] mt-1">
                  Transaction Reference: <strong className="font-mono text-[#09251C]">{paymentSuccessData.transactionRef}</strong>
                </p>
                <p className="text-xs text-[#647168] mt-1">
                  Your booking status has been updated to <strong>Confirmed</strong>. An official receipt has been issued to your account.
                </p>
              </div>

              <div className="flex justify-center gap-2 pt-2">
                <Button
                  variant="primary"
                  size="sm"
                  onClick={() => {
                    setPaymentModalOpen(false);
                    handleViewReceipt(paymentSuccessData);
                  }}
                >
                  View Receipt
                </Button>
              </div>
            </div>
          ) : (
            <form onSubmit={handleProcessPayment} className="space-y-4 text-xs">
              {/* Payment Summary Box */}
              <div className="p-4 rounded-2xl bg-[#F8EADC] border border-[#E8D8C5] space-y-2">
                <div className="flex justify-between">
                  <span className="text-[#647168]">Accommodation:</span>
                  <span className="font-bold text-[#09251C]">{targetBooking.propertyName}</span>
                </div>
                <div className="flex justify-between">
                  <span className="text-[#647168]">Assigned Room:</span>
                  <span className="font-semibold text-[#09251C]">{targetBooking.roomNumber} ({targetBooking.roomType})</span>
                </div>
                <div className="flex justify-between">
                  <span className="text-[#647168]">First Month Rent:</span>
                  <span className="font-semibold text-[#09251C]">Rs. {targetBooking.monthlyRent.toLocaleString()}</span>
                </div>
                <div className="flex justify-between">
                  <span className="text-[#647168]">Refundable Security Deposit:</span>
                  <span className="font-semibold text-[#09251C]">Rs. {Number(targetBooking.depositAmount ?? 0).toLocaleString()}</span>
                </div>
                <div className="pt-2 border-t border-gray-200 flex justify-between items-baseline font-bold">
                  <span className="text-sm text-[#09251C]">Total Payable Now:</span>
                  <span className="text-base text-[#09251C]">
                    Rs. {(Number(targetBooking.monthlyRent || 0) + Number(targetBooking.depositAmount ?? 0)).toLocaleString()}
                  </span>
                </div>
              </div>

              {/* Payment Method Selector */}
              <div className="space-y-2">
                <label className="block font-bold text-[#09251C]">Select Payment Option & Method</label>
                <div className="grid grid-cols-1 gap-2">
                  {[
                    { id: PAYMENT_METHODS.CARD_SANDBOX, label: 'Online Website Payment (Test IPG Card)', icon: CreditCard, option: 'ONLINE' },
                    { id: 'Physical Cash Payment to House Owner', label: 'Physical Payment to House Owner (Paid at Premises)', icon: Building, option: 'PHYSICAL' },
                    { id: PAYMENT_METHODS.BANK_TRANSFER, label: 'Bank Transfer / Deposit Slip', icon: Building, option: 'ONLINE' },
                    { id: PAYMENT_METHODS.LANKA_QR, label: 'LankaQR Mobile Payment', icon: QrCode, option: 'ONLINE' }
                  ].map((m) => (
                    <label
                      key={m.id}
                      className={`flex items-center justify-between p-3 rounded-xl border cursor-pointer transition-colors ${
                        paymentMethod === m.id
                          ? 'border-[#09251C] bg-[#F8EADC]/50 font-bold text-[#09251C]'
                          : 'border-[#E8D8C5] bg-white text-[#647168]'
                      }`}
                    >
                      <div className="flex items-center gap-2.5">
                        <input
                          type="radio"
                          name="payMethod"
                          checked={paymentMethod === m.id}
                          onChange={() => setPaymentMethod(m.id)}
                          className="text-[#09251C]"
                        />
                        <span>{m.label}</span>
                      </div>
                      <m.icon className="w-4 h-4 text-[#09251C]" />
                    </label>
                  ))}
                </div>
              </div>

              {/* Method Specific Fields */}
              {paymentMethod.includes('Physical') ? (
                <div className="p-3.5 rounded-xl bg-amber-50/70 border border-amber-200 text-amber-950 space-y-2">
                  <div className="flex items-center gap-2 font-bold text-[11px]">
                    <ShieldCheck className="w-4 h-4 text-amber-700" />
                    Direct Physical Payment at Boarding Premises
                  </div>
                  <p className="text-[11px] leading-relaxed">
                    You have visited the property and paid or will settle Rs. {(Number(targetBooking.monthlyRent || 0) + Number(targetBooking.depositAmount ?? 0)).toLocaleString()} in cash directly to the house owner <strong>{targetBooking.ownerName}</strong>. Submitting confirms the transaction and updates status to <strong>Confirmed</strong>.
                  </p>
                </div>
              ) : paymentMethod === PAYMENT_METHODS.CARD_SANDBOX ? (
                <div className="p-3.5 rounded-xl bg-blue-50/70 border border-blue-200 text-blue-950 space-y-2">
                  <div className="flex items-center gap-2 font-bold text-[11px]">
                    <ShieldCheck className="w-4 h-4 text-blue-700" />
                    Online Website Payment (Post-Visit)
                  </div>
                  <p className="text-[11px] leading-relaxed">
                    Complete your payment securely on the website after visiting and inspecting the premises. Raw card credentials are never collected or stored in application state.
                  </p>
                </div>
              ) : null}

              {paymentMethod === PAYMENT_METHODS.BANK_TRANSFER && (
                <div className="space-y-3 p-3.5 rounded-xl bg-gray-50 border border-gray-200">
                  <p className="text-[11px] text-[#647168]">
                    Bank transfer instructions are not available until configured by the service.
                  </p>
                </div>
              )}

              <div className="flex justify-end gap-2 pt-3 border-t border-[#E8D8C5]">
                <Button
                  variant="outline"
                  size="md"
                  onClick={() => setPaymentModalOpen(false)}
                  disabled={isProcessing}
                >
                  Cancel
                </Button>
                <Button
                  type="submit"
                  variant="accent"
                  size="md"
                  loading={isProcessing}
                >
                  Confirm & Process Payment
                </Button>
              </div>
            </form>
          )}
        </Modal>
      )}

      {/* Official Receipt View Modal */}
      {activeReceipt && (
        <Modal
          isOpen={receiptModalOpen}
          onClose={() => setReceiptModalOpen(false)}
          title="Official Rental Receipt"
          subtitle={<>Issued by <BrandWordmark className="text-xs" /> Student Boarding Platform</>}
          maxWidth="max-w-md"
        >
          <div className="p-6 bg-[#F8EADC] rounded-2xl border border-[#E8D8C5] space-y-4 text-xs font-mono">
            {/* Receipt Header */}
            <div className="text-center pb-3 border-b border-dashed border-gray-300">
              <div className="flex items-center justify-center gap-1 text-base">
                <BrandWordmark className="text-base" />
                <span className="font-heading font-bold tracking-tight">SRI LANKA</span>
              </div>
              <div className="text-[10px] text-[#647168]">Smart Boarding & Rental Management System</div>
              <div className="text-[10px] font-bold text-[#A55704] mt-1">OFFICIAL PAYMENT RECEIPT</div>
            </div>

            {/* Receipt details */}
            <div className="space-y-1.5 text-[11px]">
              <div className="flex justify-between">
                <span className="text-[#647168]">Transaction Ref:</span>
                <span className="font-bold">
                  {activeReceipt.transactionRef || activeReceipt.receiptNumber || 'Not recorded'}
                </span>
              </div>
              <div className="flex justify-between">
                <span className="text-[#647168]">Payment Date:</span>
                <span>{activeReceipt.paidAt ? new Date(activeReceipt.paidAt).toLocaleString() : 'Date not recorded'}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-[#647168]">Payer Name:</span>
                <span className="font-bold">{activeReceipt.studentName || user?.name}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-[#647168]">House Owner:</span>
                <span>{activeReceipt.ownerName}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-[#647168]">Property:</span>
                <span className="font-bold">{activeReceipt.propertyName}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-[#647168]">Room:</span>
                <span>{activeReceipt.roomNumber}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-[#647168]">Payment Method:</span>
                <span>{activeReceipt.paymentMethod}</span>
              </div>
            </div>

            <div className="py-2 border-t border-b border-dashed border-gray-300 flex justify-between text-sm font-extrabold text-[#09251C]">
              <span>TOTAL PAID:</span>
              <span>Rs. {Number(activeReceipt.amount).toLocaleString()}</span>
            </div>

            <div className="text-[10px] text-center text-[#647168] leading-tight">
              Electronic system-generated receipt. Validated under StayHuB Escrow Security Regulations.
            </div>
          </div>

          <div className="flex justify-between items-center pt-4">
            <button
              type="button"
              onClick={handlePrintReceipt}
              className="text-xs font-bold text-[#09251C] flex items-center gap-1.5 hover:underline"
            >
              <Printer className="w-4 h-4" /> Print Receipt
            </button>
            <Button
              variant="outline"
              size="sm"
              onClick={() => setReceiptModalOpen(false)}
            >
              Done
            </Button>
          </div>
        </Modal>
      )}
    </div>
  );
};

export default PaymentInterface;
