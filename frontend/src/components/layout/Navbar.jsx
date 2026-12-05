import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { Home, Menu, X, ArrowRight } from 'lucide-react';
import BrandWordmark from '../common/BrandWordmark';

export const Navbar = () => {
  const { isAuthenticated, user } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [scrolled, setScrolled] = useState(false);

  useEffect(() => {
    const handleScroll = () => setScrolled(window.scrollY > 12);
    handleScroll();
    window.addEventListener('scroll', handleScroll, { passive: true });
    return () => window.removeEventListener('scroll', handleScroll);
  }, []);

  const navLinks = [
    { label: 'Home', path: '/' },
    { label: 'Find Boarding', path: '/student/find' },
    { label: 'About', path: '/#about' },
    { label: 'Contact', path: '/#contact' },
  ];

  const handleNavClick = (path) => {
    setMobileMenuOpen(false);
    if (path.startsWith('/#')) {
      const targetId = path.replace('/#', '');
      if (location.pathname === '/') {
        const el = document.getElementById(targetId);
        if (el) {
          el.scrollIntoView({ behavior: 'smooth' });
        }
      }
    }
  };

  const getDashboardPath = () => {
    if (!user) return '/login';
    if (user.role === 'student') return '/student/dashboard';
    if (user.role === 'owner') return '/owner/dashboard';
    if (user.role === 'admin') return '/admin/dashboard';
    return '/';
  };

  return (
    <header
      className={`sticky top-0 z-40 border-b transition-all duration-200 ${
        location.pathname === '/'
          ? `bg-[#F8EADC] ${
              scrolled
                ? 'border-[#09251C]/12 shadow-[0_8px_30px_rgba(9,37,28,.08)]'
                : 'border-transparent'
            }`
          : scrolled
            ? 'bg-[#F8EADC]/98 border-[#09251C]/12 shadow-[0_8px_30px_rgba(9,37,28,.08)]'
            : 'bg-[#F8EADC]/92 border-transparent'
      } backdrop-blur-xl`}
    >
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-[76px] flex items-center justify-between">
        {/* Brand Logo */}
        <Link to="/" className="flex items-center gap-2.5 group">
          <div className="w-11 h-11 rounded-2xl bg-[#09251C] flex items-center justify-center text-white shadow-[0_8px_20px_rgba(9,37,28,.18)] group-hover:-translate-y-0.5 transition-transform">
            <Home className="w-5 h-5 text-[#F3D2AF]" />
          </div>
          <div>
            <div className="flex items-center gap-1.5">
              <BrandWordmark className="text-xl" />
              <span className="text-[10px] font-bold uppercase tracking-[0.14em] px-1.5 py-0.5 rounded-md bg-[#F3D2AF] text-[#09251C]">
                LK
              </span>
            </div>
            <p className="text-[10px] text-[#647168] -mt-0.5 font-medium">Smart Student Boarding</p>
          </div>
        </Link>

        {/* Desktop Navigation Links */}
        <nav className="hidden lg:flex items-center gap-7" aria-label="Primary navigation">
          {navLinks.map((link) => (
            <Link
              key={link.label}
              to={link.path}
              onClick={() => handleNavClick(link.path)}
              className={`relative py-3 text-sm font-semibold transition-colors ${
                location.pathname === link.path && !link.path.includes('#')
                  ? 'text-[#09251C] after:absolute after:left-0 after:right-0 after:-bottom-0.5 after:h-0.5 after:rounded-full after:bg-[#A55704]'
                  : 'text-[#647168] hover:text-[#09251C] after:absolute after:left-1/2 after:right-1/2 after:-bottom-0.5 after:h-0.5 after:rounded-full after:bg-[#A55704] after:transition-all hover:after:left-0 hover:after:right-0'
              }`}
            >
              {link.label}
            </Link>
          ))}
        </nav>

        {/* Right CTA / Auth */}
        <div className="hidden lg:flex items-center gap-3">
          {isAuthenticated ? (
            <div className="flex items-center gap-3">
              <button
                type="button"
                onClick={() => navigate(getDashboardPath())}
                className={`px-4 py-2.5 rounded-xl text-white text-sm font-semibold flex items-center gap-1.5 ${
                  location.pathname === '/'
                    ? 'border border-[#A55704] bg-[#A55704] shadow-[0_8px_20px_rgba(165,87,4,.2)] transition-[background-color,box-shadow,transform] duration-[250ms] ease-out hover:-translate-y-0.5 hover:bg-[#C16A0A] hover:shadow-[0_12px_26px_rgba(165,87,4,.3)] active:translate-y-0 active:bg-[#8C4900] focus-visible:outline-none focus-visible:ring-4 focus-visible:ring-[#F3D2AF]/70'
                    : 'bg-[#09251C] hover:bg-[#061913] active:translate-y-px transition-all shadow-[0_8px_20px_rgba(9,37,28,.14)]'
                }`}
              >
                Go to Dashboard <ArrowRight className="w-3.5 h-3.5" />
              </button>
            </div>
          ) : (
            <div className="flex items-center gap-2">
              <Link
                to="/login"
                className="px-4 py-2.5 rounded-xl border border-transparent text-sm font-bold text-[#09251C] hover:border-[#E8D8C5] hover:bg-[#F3D2AF] transition-all"
              >
                Sign In
              </Link>
              <Link
                to="/register"
                className="px-5 py-2.5 rounded-xl bg-[#A55704] text-white text-sm font-bold hover:bg-[#824304] active:translate-y-px transition-all shadow-[0_8px_20px_rgba(165,87,4,.16)]"
              >
                Get Started
              </Link>
            </div>
          )}
        </div>

        {/* Mobile menu trigger */}
        <div className="flex items-center gap-2 lg:hidden">
          <button
            type="button"
            onClick={() => setMobileMenuOpen(!mobileMenuOpen)}
            className="p-2.5 text-[#09251C] hover:bg-[#F3D2AF] rounded-xl"
            aria-label={mobileMenuOpen ? 'Close navigation menu' : 'Open navigation menu'}
            aria-expanded={mobileMenuOpen}
          >
            {mobileMenuOpen ? <X className="w-6 h-6" /> : <Menu className="w-6 h-6" />}
          </button>
        </div>
      </div>

      {/* Mobile Drawer */}
      {mobileMenuOpen && (
        <div className="lg:hidden border-b border-[#E8D8C5] bg-[#F8EADC] px-4 pt-3 pb-6 space-y-3">
          {navLinks.map((link) => (
            <Link
              key={link.label}
              to={link.path}
              onClick={() => handleNavClick(link.path)}
              className="block text-sm font-semibold text-[#09251C] hover:text-[#09251C] py-2"
            >
              {link.label}
            </Link>
          ))}
          <div className="pt-3 border-t border-[#E8D8C5] flex flex-col gap-2">
            {isAuthenticated ? (
              <button
                type="button"
                onClick={() => {
                  setMobileMenuOpen(false);
                  navigate(getDashboardPath());
                }}
                className="w-full py-2.5 rounded-xl bg-[#09251C] text-white text-sm font-bold text-center"
              >
                Open Dashboard
              </button>
            ) : (
              <div className="flex gap-2">
                <Link
                  to="/login"
                  onClick={() => setMobileMenuOpen(false)}
                  className="flex-1 py-2.5 rounded-xl border border-[#E8D8C5] text-[#09251C] text-xs font-bold text-center bg-white"
                >
                  Sign In
                </Link>
                <Link
                  to="/register"
                  onClick={() => setMobileMenuOpen(false)}
                  className="flex-1 py-2.5 rounded-xl bg-[#09251C] text-white text-xs font-bold text-center"
                >
                  Get Started
                </Link>
              </div>
            )}
          </div>
        </div>
      )}
    </header>
  );
};

export default Navbar;
