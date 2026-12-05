import React, { useState, useEffect } from 'react';
import { useAuth } from '../../context/AuthContext';
import paymentService from '../../services/paymentService';
import Badge from '../../components/common/Badge';
import EmptyState from '../../components/common/EmptyState';
import Modal from '../../components/common/Modal';
import { CreditCard, DollarSign, Download, Eye, FileText, Building, CheckCircle } from 'lucide-react';

export const OwnerPayments = () => {
  const { user } = useAuth();
  const [payments, setPayments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [activeSlip, setActiveSlip] = useState(null);

  useEffect(() => {
    const loadPayments = async () => {
      setLoading(true);
      try {
        const data = await paymentService.getPayments();
        setPayments(data);
      } finally {
        setLoading(false);
      }
    };
    loadPayments();
  }, [user]);

  const totalEarnings = payments.reduce(
    (acc, p) => acc + (p.status === 'Paid' ? p.amount : 0),
    0
  );

  return (
    <div className="space-y-6 pb-16">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-[#09251C] tracking-tight">
            Payments Received & Disbursements
          </h1>
          <p className="text-xs text-[#647168] mt-0.5">
            Verified student rent & security deposits. Transaction references are immutable and system-validated
          </p>
        </div>

        <div className="bg-white rounded-2xl p-4 border border-[#E8D8C5] shadow-xs flex items-center gap-3">
          <div className="p-2.5 rounded-xl bg-emerald-50 text-emerald-800">
            <DollarSign className="w-5 h-5" />
          </div>
          <div>
            <div className="text-[10px] uppercase font-bold text-[#647168]">Total Inflow</div>
            <div className="text-lg font-black text-[#09251C]">
              Rs. {totalEarnings.toLocaleString()}
            </div>
          </div>
        </div>
      </div>

      {/* Disclaimers */}
      <div className="p-4 rounded-2xl bg-[#F8EADC] border border-[#E8D8C5] text-xs text-[#647168] leading-relaxed">
        <strong>Security Notice:</strong> In accordance with university escrow standards, provider transaction references are generated cryptographically and cannot be modified or altered by house owners.
      </div>

      {loading ? (
        <div className="py-20 text-center text-xs text-[#647168]">Loading payment records...</div>
      ) : payments.length === 0 ? (
        <EmptyState
          icon={CreditCard}
          title="No payments received yet"
          description="When students complete payments for confirmed reservations, transaction records and slip copies will appear here."
        />
      ) : (
        <div className="bg-white rounded-3xl border border-[#E8D8C5] shadow-xs overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs border-collapse">
              <thead>
                <tr className="border-b border-[#E8D8C5] text-[#647168] font-bold uppercase text-[10px] tracking-wider bg-[#F8EADC]">
                  <th className="py-4 px-6">Transaction Ref</th>
                  <th className="py-4 px-6">Student</th>
                  <th className="py-4 px-6">Property & Room</th>
                  <th className="py-4 px-6">Payment Purpose</th>
                  <th className="py-4 px-6">Method</th>
                  <th className="py-4 px-6">Payment Date</th>
                  <th className="py-4 px-6">Amount (LKR)</th>
                  <th className="py-4 px-6">Status</th>
                  <th className="py-4 px-6 text-right">Slip Evidence</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {payments.map((p) => (
                  <tr key={p.id} className="hover:bg-gray-50/50">
                    <td className="py-4 px-6 font-mono font-bold text-[#09251C]">
                      {p.transactionRef}
                    </td>
                    <td className="py-4 px-6 font-semibold text-[#09251C]">
                      {p.studentName}
                    </td>
                    <td className="py-4 px-6">
                      <div className="font-bold text-[#09251C]">{p.propertyName}</div>
                      <div className="text-[10px] text-[#647168]">{p.roomNumber}</div>
                    </td>
                    <td className="py-4 px-6 text-[#647168]">{p.paymentPurpose}</td>
                    <td className="py-4 px-6 text-[#647168]">{p.paymentMethod}</td>
                    <td className="py-4 px-6 text-[#647168]">
                      {p.paidAt ? new Date(p.paidAt).toLocaleDateString() : 'Pending'}
                    </td>
                    <td className="py-4 px-6 font-extrabold text-[#09251C] text-sm">
                      Rs. {Number(p.amount).toLocaleString()}
                    </td>
                    <td className="py-4 px-6">
                      <Badge status={p.status} />
                    </td>
                    <td className="py-4 px-6 text-right">
                      {p.slipUrl ? (
                        <button
                          type="button"
                          onClick={() => setActiveSlip(p.slipUrl)}
                          className="px-2.5 py-1 rounded-lg border border-[#E8D8C5] hover:bg-[#F8EADC] text-[#09251C] font-semibold text-[11px] inline-flex items-center gap-1 cursor-pointer"
                        >
                          <Eye className="w-3.5 h-3.5" /> View Slip
                        </button>
                      ) : (
                        <span className="text-[10px] text-gray-400">Gateway IPG</span>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Slip Preview Modal */}
      {activeSlip && (
        <Modal
          isOpen={!!activeSlip}
          onClose={() => setActiveSlip(null)}
          title="Bank Deposit Slip Evidence"
          subtitle="Official deposit confirmation uploaded by student"
          maxWidth="max-w-md"
        >
          <div className="space-y-4">
            <div className="h-80 rounded-2xl overflow-hidden border border-[#E8D8C5] bg-gray-100">
              <img src={activeSlip} alt="Deposit slip" className="w-full h-full object-cover" />
            </div>
            <div className="text-right">
              <Button variant="outline" size="sm" onClick={() => setActiveSlip(null)}>
                Close
              </Button>
            </div>
          </div>
        </Modal>
      )}
    </div>
  );
};

export default OwnerPayments;
