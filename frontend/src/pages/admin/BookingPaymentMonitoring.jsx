import React, { useState, useEffect } from 'react';
import bookingService from '../../services/bookingService';
import paymentService from '../../services/paymentService';
import Badge from '../../components/common/Badge';
import { CreditCard, CalendarCheck, Search, DollarSign, ShieldCheck, FileText } from 'lucide-react';

export const BookingPaymentMonitoring = () => {
  const [activeTab, setActiveTab] = useState('bookings'); // 'bookings' | 'payments'
  const [bookings, setBookings] = useState([]);
  const [payments, setPayments] = useState([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const loadData = async () => {
      setLoading(true);
      try {
        const bks = await bookingService.getBookings();
        setBookings(bks);

        const pmts = await paymentService.getPayments();
        setPayments(pmts);
      } finally {
        setLoading(false);
      }
    };
    loadData();
  }, []);

  const totalPaymentVolume = payments.reduce((acc, p) => acc + (p.status === 'Paid' ? p.amount : 0), 0);

  return (
    <div className="space-y-6 pb-16">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-[#09251C] tracking-tight">
            Booking & Payment Monitoring Feed
          </h1>
          <p className="text-xs text-[#647168] mt-0.5">
            Real-time administrative surveillance of student reservation contracts and immutable transaction references
          </p>
        </div>

        <div className="bg-white rounded-2xl p-4 border border-[#E8D8C5] shadow-xs flex items-center gap-3">
          <div className="p-2.5 rounded-xl bg-emerald-50 text-emerald-800">
            <DollarSign className="w-5 h-5" />
          </div>
          <div>
            <div className="text-[10px] uppercase font-bold text-[#647168]">Processed Volume</div>
            <div className="text-lg font-black text-[#09251C]">
              Rs. {totalPaymentVolume.toLocaleString()}
            </div>
          </div>
        </div>
      </div>

      {/* Tabs */}
      <div className="flex border-b border-[#E8D8C5] gap-4">
        <button
          type="button"
          onClick={() => setActiveTab('bookings')}
          className={`pb-3 text-xs font-bold flex items-center gap-2 border-b-2 transition-all cursor-pointer ${
            activeTab === 'bookings'
              ? 'border-[#09251C] text-[#09251C]'
              : 'border-transparent text-[#647168] hover:text-[#09251C]'
          }`}
        >
          <CalendarCheck className="w-4 h-4 text-[#A55704]" />
          <span>All Platform Bookings ({bookings.length})</span>
        </button>

        <button
          type="button"
          onClick={() => setActiveTab('payments')}
          className={`pb-3 text-xs font-bold flex items-center gap-2 border-b-2 transition-all cursor-pointer ${
            activeTab === 'payments'
              ? 'border-[#09251C] text-[#09251C]'
              : 'border-transparent text-[#647168] hover:text-[#09251C]'
          }`}
        >
          <CreditCard className="w-4 h-4 text-emerald-600" />
          <span>Payment Gateway Transactions ({payments.length})</span>
        </button>
      </div>

      {/* Bookings View */}
      {activeTab === 'bookings' && (
        <div className="bg-white rounded-3xl border border-[#E8D8C5] shadow-xs overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs border-collapse">
              <thead>
                <tr className="border-b border-[#E8D8C5] text-[#647168] font-bold uppercase text-[10px] tracking-wider bg-[#F8EADC]">
                  <th className="py-4 px-6">Booking ID</th>
                  <th className="py-4 px-6">Student</th>
                  <th className="py-4 px-6">Property & Room</th>
                  <th className="py-4 px-6">Owner</th>
                  <th className="py-4 px-6">Dates</th>
                  <th className="py-4 px-6">Amount</th>
                  <th className="py-4 px-6">Status</th>
                  <th className="py-4 px-6">Txn Reference</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {bookings.map((b) => (
                  <tr key={b.id} className="hover:bg-gray-50/50">
                    <td className="py-4 px-6 font-mono font-bold text-[#09251C]">#{b.id}</td>
                    <td className="py-4 px-6 font-semibold text-[#09251C]">
                      <div>{b.studentName}</div>
                      <div className="text-[10px] text-[#647168]">{b.studentUniversity}</div>
                    </td>
                    <td className="py-4 px-6">
                      <div className="font-bold text-[#09251C]">{b.propertyName}</div>
                      <div className="text-[10px] text-[#647168]">{b.roomNumber} ({b.roomType})</div>
                    </td>
                    <td className="py-4 px-6 text-[#647168]">{b.ownerName}</td>
                    <td className="py-4 px-6 text-[#647168]">
                      <div>Move-in: {b.moveInDate}</div>
                      <div className="text-[10px]">{b.stayDurationMonths} mos</div>
                    </td>
                    <td className="py-4 px-6 font-extrabold text-[#09251C]">
                      Rs. {Number(b.monthlyRent).toLocaleString()}
                    </td>
                    <td className="py-4 px-6">
                      <Badge status={b.status} />
                    </td>
                    <td className="py-4 px-6 font-mono text-[11px] text-[#647168]">
                      {b.transactionId || 'Awaiting Payment'}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Payments View */}
      {activeTab === 'payments' && (
        <div className="bg-white rounded-3xl border border-[#E8D8C5] shadow-xs overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs border-collapse">
              <thead>
                <tr className="border-b border-[#E8D8C5] text-[#647168] font-bold uppercase text-[10px] tracking-wider bg-[#F8EADC]">
                  <th className="py-4 px-6">Immutable Transaction Ref</th>
                  <th className="py-4 px-6">Booking Ref</th>
                  <th className="py-4 px-6">Payer (Student)</th>
                  <th className="py-4 px-6">Recipient (Owner)</th>
                  <th className="py-4 px-6">Amount (LKR)</th>
                  <th className="py-4 px-6">Payment Purpose</th>
                  <th className="py-4 px-6">Method</th>
                  <th className="py-4 px-6">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {payments.map((p) => (
                  <tr key={p.id} className="hover:bg-gray-50/50">
                    <td className="py-4 px-6 font-mono font-bold text-[#09251C]">
                      {p.transactionRef}
                    </td>
                    <td className="py-4 px-6 font-mono text-[#647168]">#{p.bookingId}</td>
                    <td className="py-4 px-6 font-semibold text-[#09251C]">{p.studentName}</td>
                    <td className="py-4 px-6 text-[#647168]">{p.ownerName}</td>
                    <td className="py-4 px-6 font-extrabold text-[#09251C] text-sm">
                      Rs. {Number(p.amount).toLocaleString()}
                    </td>
                    <td className="py-4 px-6 text-[#647168]">{p.paymentPurpose}</td>
                    <td className="py-4 px-6 text-[#647168]">{p.paymentMethod}</td>
                    <td className="py-4 px-6">
                      <Badge status={p.status} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
};

export default BookingPaymentMonitoring;
