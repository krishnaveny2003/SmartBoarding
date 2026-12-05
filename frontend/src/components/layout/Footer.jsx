import React from 'react';
import { Link } from 'react-router-dom';
import { Home, ShieldCheck, Mail, Phone, MapPin, Heart } from 'lucide-react';
import BrandWordmark from '../common/BrandWordmark';

export const Footer = () => {
  return (
    <footer id="contact" className="bg-[#09251C] text-white pt-16 pb-12 border-t border-white/10">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-5 gap-10 pb-12 border-b border-white/10">
          {/* Brand summary */}
          <div className="lg:col-span-2 space-y-4">
            <div className="flex items-center gap-2.5">
              <div className="w-10 h-10 rounded-xl bg-white/10 flex items-center justify-center text-white">
                <Home className="w-5 h-5 text-[#A55704]" />
              </div>
              <span className="flex items-center gap-1.5 text-2xl">
                <BrandWordmark onDark />
                <span className="font-heading font-bold tracking-tight">LK</span>
              </span>
            </div>
            <p className="text-xs text-[#F8EADC]/80 leading-relaxed max-w-sm">
              Dedicated student boarding and accommodation network exclusively for University of Kelaniya undergraduates. Connecting verified house owners with students searching for secure, comfortable, and affordable accommodation near campus.
            </p>
            <div className="flex items-center gap-2 pt-2">
              <div className="flex items-center gap-1.5 px-3 py-1 rounded-full bg-white/10 text-xs font-semibold text-[#A55704]">
                <ShieldCheck className="w-3.5 h-3.5" /> CEB / Utility Verified
              </div>
            </div>
          </div>

          {/* Quick Links */}
          <div>
            <h4 className="text-sm font-bold text-[#A55704] uppercase tracking-wider mb-4">
              Explore
            </h4>
            <ul className="space-y-2.5 text-xs text-[#F8EADC]/80">
              <li>
                <Link to="/student/find" className="hover:text-white transition-colors">Find Boarding</Link>
              </li>
              <li>
                <Link to="/student/find?gender=Female/Girls" className="hover:text-white transition-colors">Girls Boarding Houses</Link>
              </li>
              <li>
                <Link to="/student/find?gender=Male/Boys" className="hover:text-white transition-colors">Boys Hostels & Annexes</Link>
              </li>
              <li>
                <Link to="/student/compare" className="hover:text-white transition-colors">Compare Accommodations</Link>
              </li>
              <li>
                <Link to="/student/ai-assistant" className="hover:text-white transition-colors">AI Boarding Assistant</Link>
              </li>
            </ul>
          </div>

          {/* Universities Covered */}
          <div>
            <h4 className="text-sm font-bold text-[#A55704] uppercase tracking-wider mb-4">
              Kelaniya Precincts
            </h4>
            <ul className="space-y-2.5 text-xs text-[#F8EADC]/80">
              <li>Dalugama Main Campus</li>
              <li>Faculty of Medicine (Ragama)</li>
              <li>Kiribathgoda (1-2 km)</li>
              <li>Waragoda Road</li>
              <li>Kelaniya Railway Station</li>
              <li>Peliyagoda / Biyagama Rd</li>
            </ul>
          </div>

          {/* Contact & Support */}
          <div>
            <h4 className="text-sm font-bold text-[#A55704] uppercase tracking-wider mb-4">
              Contact Us
            </h4>
            <ul className="space-y-2.5 text-xs text-[#F8EADC]/80">
              <li className="flex items-start gap-2">
                <MapPin className="w-4 h-4 text-[#A55704] shrink-0 mt-0.5" />
                <span>Student Affairs Division, University of Kelaniya, Dalugama</span>
              </li>
              <li className="flex items-center gap-2">
                <Phone className="w-4 h-4 text-[#A55704] shrink-0" />
                <span>+94 11 290 3111</span>
              </li>
              <li className="flex items-center gap-2">
                <Mail className="w-4 h-4 text-[#A55704] shrink-0" />
                <span>stayhub@kln.ac.lk</span>
              </li>
            </ul>
          </div>
        </div>

        {/* Bottom copyright & disclaimers */}
        <div className="pt-8 flex flex-col sm:flex-row items-center justify-between gap-4 text-xs text-[#F8EADC]/60">
          <p>
            © 2026 <BrandWordmark onDark className="text-xs" /> LK. Dedicated University of Kelaniya Student Boarding Network. All rights reserved.
          </p>
          <p className="flex items-center gap-1">
            Verification is an administrative review of utility evidence, not a legal title guarantee.
          </p>
        </div>
      </div>
    </footer>
  );
};

export default Footer;
