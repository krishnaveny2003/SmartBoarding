import React, { useState, useEffect } from 'react';
import adminService from '../../services/adminService';
import { Activity, ShieldCheck, Search, Clock, Lock } from 'lucide-react';

export const AuditLogs = () => {
  const [logs, setLogs] = useState([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const loadLogs = async () => {
      setLoading(true);
      try {
        const data = await adminService.getAuditLogs();
        setLogs(data);
      } finally {
        setLoading(false);
      }
    };
    loadLogs();
  }, []);

  const filtered = logs.filter((log) => {
    if (!search) return true;
    const s = search.toLowerCase();
    return (
      log.action.toLowerCase().includes(s) ||
      log.target.toLowerCase().includes(s) ||
      log.details.toLowerCase().includes(s) ||
      log.actor.toLowerCase().includes(s)
    );
  });

  return (
    <div className="space-y-6 pb-16">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-[#09251C] tracking-tight">
            Security & Compliance Audit Trail
          </h1>
          <p className="text-xs text-[#647168] mt-0.5">
            Immutable, read-only operational audit log recording platform verifications, user suspensions, and administrative actions
          </p>
        </div>

        <div className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-gray-100 text-[#09251C] text-xs font-mono font-bold">
          <Lock className="w-3.5 h-3.5 text-[#09251C]" /> Read-Only Enforcement
        </div>
      </div>

      {/* Search Filter */}
      <div className="bg-white rounded-2xl p-4 border border-[#E8D8C5] shadow-xs">
        <div className="relative">
          <Search className="w-4 h-4 text-[#647168] absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search audit trail by action keyword, actor, target entity, or details..."
            className="w-full pl-10 pr-4 py-2 text-xs rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#09251C]"
          />
        </div>
      </div>

      {/* Audit Log Table */}
      <div className="bg-white rounded-3xl border border-[#E8D8C5] shadow-xs overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs border-collapse">
            <thead>
              <tr className="border-b border-[#E8D8C5] text-[#647168] font-bold uppercase text-[10px] tracking-wider bg-[#F8EADC]">
                <th className="py-4 px-6">Timestamp</th>
                <th className="py-4 px-6">Actor</th>
                <th className="py-4 px-6">Action Tag</th>
                <th className="py-4 px-6">Target Resource</th>
                <th className="py-4 px-6">Compliance Details</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100 font-mono">
              {filtered.map((log) => {
                let badgeClass = 'bg-gray-100 text-gray-700';
                if (log.action.includes('APPROVED')) badgeClass = 'bg-emerald-50 text-emerald-800 border-emerald-200';
                else if (log.action.includes('SUSPEND') || log.action.includes('REJECTED')) badgeClass = 'bg-rose-50 text-rose-800 border-rose-200';
                else if (log.action.includes('CORRECTION') || log.action.includes('PAYMENT')) badgeClass = 'bg-blue-50 text-blue-800 border-blue-200';

                return (
                  <tr key={log.id} className="hover:bg-gray-50/50">
                    <td className="py-3.5 px-6 text-[#647168] text-[11px] whitespace-nowrap">
                      {new Date(log.timestamp).toLocaleString()}
                    </td>
                    <td className="py-3.5 px-6 font-sans font-bold text-[#09251C] whitespace-nowrap">
                      {log.actor}
                    </td>
                    <td className="py-3.5 px-6">
                      <span className={`px-2 py-0.5 rounded-md border text-[10px] font-bold ${badgeClass}`}>
                        {log.action}
                      </span>
                    </td>
                    <td className="py-3.5 px-6 font-sans font-semibold text-[#09251C]">
                      {log.target}
                    </td>
                    <td className="py-3.5 px-6 font-sans text-[#647168] max-w-md">
                      {log.details}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
};

export default AuditLogs;
