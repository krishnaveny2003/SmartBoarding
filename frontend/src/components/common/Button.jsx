import React from 'react';
import { Loader2 } from 'lucide-react';

export const Button = ({
  children,
  variant = 'primary',
  size = 'md',
  className = '',
  disabled = false,
  loading = false,
  icon: Icon,
  type = 'button',
  onClick,
  ...props
}) => {
  const base =
    'inline-flex items-center justify-center font-semibold transition-all duration-160 rounded-xl focus:outline-none focus-visible:ring-2 focus-visible:ring-offset-2 disabled:opacity-50 disabled:cursor-not-allowed cursor-pointer active:translate-y-px';

  const sizes = {
    sm: 'text-xs px-3 py-1.5 gap-1.5',
    md: 'text-sm px-4 py-2.5 gap-2',
    lg: 'text-base px-5 py-3 gap-2.5 font-semibold',
  };

  const variants = {
    primary:
      'border border-transparent bg-[#09251C] text-white hover:border-[#A55704] hover:bg-[#154B3A] focus-visible:ring-[#A55704] shadow-[0_8px_20px_rgba(9,37,28,.16)]',
    secondary:
      'bg-[#F3D2AF] text-[#09251C] hover:bg-[#E6B98A] focus-visible:ring-[#A55704] border border-[#E8D0AF]',
    accent:
      'border border-[#A55704] bg-[#A55704] text-white font-bold hover:bg-[#824304] focus-visible:ring-[#A55704] shadow-[0_8px_20px_rgba(165,87,4,.18)]',
    outline:
      'border border-[#E8D8C5] bg-white text-[#09251C] hover:bg-[#F8EADC] hover:border-[#A55704] focus-visible:ring-[#A55704]',
    ghost:
      'text-[#647168] hover:text-[#09251C] hover:bg-black/5 focus:ring-gray-200',
    danger:
      'bg-rose-600 text-white hover:bg-rose-700 focus:ring-rose-500 shadow-sm',
    dangerOutline:
      'border border-rose-200 text-rose-600 bg-white hover:bg-rose-50 focus:ring-rose-200',
  };

  return (
    <button
      type={type}
      disabled={disabled || loading}
      onClick={onClick}
      className={`${base} ${sizes[size]} ${variants[variant]} ${className}`}
      {...props}
    >
      {loading ? (
        <Loader2 className="w-4 h-4 animate-spin text-current" />
      ) : Icon ? (
        <Icon className="w-4 h-4 shrink-0" />
      ) : null}
      {children}
    </button>
  );
};

export default Button;
