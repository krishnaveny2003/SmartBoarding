// System Constants

export const ROLES = {
  STUDENT: 'student',
  OWNER: 'owner',
  ADMIN: 'admin',
};

export const GENDER_CATEGORY = {
  BOYS: 'Male/Boys',
  GIRLS: 'Female/Girls',
  ANY: 'Any/Mixed',
};

export const PROPERTY_TYPES = [
  { value: 'BOARDING_HOUSE', label: 'Boarding House' },
  { value: 'ANNEX', label: 'Annex' },
  { value: 'HOSTEL', label: 'Hostel' },
  { value: 'APARTMENT', label: 'Apartment' },
];

export const VERIFICATION_STATUS = {
  DRAFT: 'Draft',
  PENDING: 'Pending',
  APPROVED: 'Approved',
  REJECTED: 'Rejected',
  CORRECTION_REQUESTED: 'Correction Requested',
};

export const BOOKING_STATUS = {
  REQUESTED: 'Requested',
  OWNER_ACCEPTED: 'Owner Accepted',
  PAYMENT_PENDING: 'Payment Pending',
  CONFIRMED: 'Confirmed',
  COMPLETED: 'Completed',
  CANCELLED: 'Cancelled',
  REJECTED: 'Rejected',
  EXPIRED: 'Expired',
};

export const PAYMENT_STATUS = {
  PENDING: 'Pending',
  PAID: 'Paid',
  FAILED: 'Failed',
  REFUNDED: 'Refunded',
};

export const PAYMENT_METHODS = {
  BANK_TRANSFER: 'Bank Transfer / Deposit Slip',
  CARD_SANDBOX: 'Visa / Mastercard (Sandbox IPG)',
  LANKA_QR: 'LankaQR / Frimi / Genie',
};

export const COMPLAINT_STATUS = {
  SUBMITTED: 'Submitted',
  UNDER_INVESTIGATION: 'Under Investigation',
  RESOLVED: 'Resolved',
  DISMISSED: 'Dismissed',
};

export const SRI_LANKAN_UNIVERSITIES = [
  { id: 'kln', name: 'University of Kelaniya', city: 'Dalugama, Kelaniya', lat: 6.9744, lng: 79.9161 },
  { id: 'kln-fct', name: 'University of Kelaniya (Faculty of Computing & Tech)', city: 'Dalugama, Kelaniya', lat: 6.9752, lng: 79.9142 },
  { id: 'kln-med', name: 'University of Kelaniya (Faculty of Medicine)', city: 'Ragama', lat: 7.0264, lng: 79.9234 },
];

export const AMENITIES_LIST = [
  'High-Speed Wi-Fi',
  'Attached Bathroom',
  'Study Desk & Chair',
  'Air Conditioning',
  'Ceiling Fan',
  'Shared Kitchen',
  'Washing Machine',
  'RO Drinking Water',
  'CCTV Security 24/7',
  'Vehicle Parking',
  'Hot Water Geyser',
  'Separate Electricity Meter',
];
