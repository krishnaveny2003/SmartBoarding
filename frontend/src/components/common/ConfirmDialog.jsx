import React from 'react';
import Modal from './Modal';
import Button from './Button';
import { AlertTriangle, Info, AlertCircle } from 'lucide-react';

export const ConfirmDialog = ({
  isOpen,
  onClose,
  onConfirm,
  title = 'Confirm Action',
  message,
  confirmText = 'Confirm',
  cancelText = 'Cancel',
  variant = 'danger',
  loading = false,
  children,
}) => {
  const iconMap = {
    danger: <AlertTriangle className="w-6 h-6 text-rose-600" />,
    warning: <AlertCircle className="w-6 h-6 text-amber-600" />,
    info: <Info className="w-6 h-6 text-[#09251C]" />,
  };

  const bgMap = {
    danger: 'bg-rose-50',
    warning: 'bg-amber-50',
    info: 'bg-[#F8EADC]',
  };

  return (
    <Modal isOpen={isOpen} onClose={onClose} maxWidth="max-w-md">
      <div className="flex items-start gap-4">
        <div className={`p-3 rounded-2xl ${bgMap[variant] || 'bg-gray-100'} shrink-0`}>
          {iconMap[variant] || iconMap.info}
        </div>
        <div>
          <h4 className="text-base font-bold text-[#09251C]">{title}</h4>
          <p className="text-sm text-[#647168] mt-1.5 leading-relaxed">{message}</p>
        </div>
      </div>
      {children}

      <div className="flex justify-end gap-3 mt-6 pt-4 border-t border-[#E8D8C5]">
        <Button variant="outline" size="md" onClick={onClose} disabled={loading}>
          {cancelText}
        </Button>
        <Button
          variant={variant === 'danger' ? 'danger' : 'primary'}
          size="md"
          onClick={onConfirm}
          loading={loading}
        >
          {confirmText}
        </Button>
      </div>
    </Modal>
  );
};

export default ConfirmDialog;
