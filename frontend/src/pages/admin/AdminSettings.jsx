import React, { useState } from 'react';
import Button from '../../components/common/Button';
import { Settings, ShieldCheck, Check } from 'lucide-react';

export const AdminSettings = () => {
  const [saved, setSaved] = useState(false);
  const [settings, setSettings] = useState({
    utilityBillMaxAgeDays: 60,
    depositEscrowReleaseDays: 7,
    autoExpireBookingHours: 48,
    enablePublicGuestSearch: true,
    requireNicUpload: true,
    adminNotificationEmail: 'admin@stayhub.lk',
  });

  const handleSave = (e) => {
    e.preventDefault();
    setSaved(true);
    setTimeout(() => setSaved(false), 2500);
  };

  return (
    <div className="space-y-6 pb-16 max-w-4xl mx-auto">
      <div>
        <h1 className="text-2xl font-black text-[#09251C] tracking-tight">
          System Administration Settings
        </h1>
        <p className="text-xs text-[#647168] mt-0.5">
          Global policies for utility bill freshness, payment security, and student protection
        </p>
      </div>

      <form onSubmit={handleSave} className="space-y-6">
        <div className="bg-white rounded-3xl p-6 sm:p-8 border border-[#E8D8C5] shadow-xs space-y-6">
          <div className="flex items-center gap-2 pb-4 border-b border-[#E8D8C5]">
            <ShieldCheck className="w-5 h-5 text-[#09251C]" />
            <h3 className="font-bold text-sm text-[#09251C]">Verification & Compliance Thresholds</h3>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-5 text-xs">
            <div>
              <label className="block font-bold text-[#09251C] mb-1">
                Maximum Utility Bill Age (Days)
              </label>
              <input
                type="number"
                value={settings.utilityBillMaxAgeDays}
                onChange={(e) => setSettings({ ...settings, utilityBillMaxAgeDays: Number(e.target.value) })}
                className="w-full px-3.5 py-2 text-xs rounded-xl border border-[#E8D8C5] focus:ring-1 focus:ring-[#09251C]"
              />
              <p className="text-[10px] text-[#647168] mt-1">Submitted CEB/LECO bills older than this will be rejected.</p>
            </div>

            <div>
              <label className="block font-bold text-[#09251C] mb-1">
                Auto-Expire Pending Bookings (Hours)
              </label>
              <input
                type="number"
                value={settings.autoExpireBookingHours}
                onChange={(e) => setSettings({ ...settings, autoExpireBookingHours: Number(e.target.value) })}
                className="w-full px-3.5 py-2 text-xs rounded-xl border border-[#E8D8C5] focus:ring-1 focus:ring-[#09251C]"
              />
              <p className="text-[10px] text-[#647168] mt-1">Hours before an accepted booking without deposit payment expires.</p>
            </div>

            <div>
              <label className="block font-bold text-[#09251C] mb-1">
                Security Deposit Escrow Release (Days)
              </label>
              <input
                type="number"
                value={settings.depositEscrowReleaseDays}
                onChange={(e) => setSettings({ ...settings, depositEscrowReleaseDays: Number(e.target.value) })}
                className="w-full px-3.5 py-2 text-xs rounded-xl border border-[#E8D8C5] focus:ring-1 focus:ring-[#09251C]"
              />
              <p className="text-[10px] text-[#647168] mt-1">Buffer period after move-in date before funds disburse to owner.</p>
            </div>

            <div>
              <label className="block font-bold text-[#09251C] mb-1">
                Administrative Escalation Email
              </label>
              <input
                type="email"
                value={settings.adminNotificationEmail}
                onChange={(e) => setSettings({ ...settings, adminNotificationEmail: e.target.value })}
                className="w-full px-3.5 py-2 text-xs rounded-xl border border-[#E8D8C5] focus:ring-1 focus:ring-[#09251C]"
              />
              <p className="text-[10px] text-[#647168] mt-1">Destination for urgent safety and fraud grievance dispatches.</p>
            </div>
          </div>
        </div>

        <div className="flex items-center justify-between">
          {saved ? (
            <span className="text-xs font-bold text-emerald-700 flex items-center gap-1.5">
              <Check className="w-4 h-4 text-emerald-600" /> Platform configuration committed!
            </span>
          ) : (
            <div />
          )}

          <Button type="submit" variant="primary" size="md">
            Save System Settings
          </Button>
        </div>
      </form>
    </div>
  );
};

export default AdminSettings;
