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

const unavailableAreaPreset = (area) => ({
  referenceName: area,
  city: 'Kelaniya',
  unavailableReason: 'No verified OpenStreetMap reference point is configured; ask an administrator to configure one.',
});

export const PROPERTY_AREA_PRESETS = {
  Warakanatta: unavailableAreaPreset('Warakanatta'),
  Iriyawetiya: {
    referenceName: 'Iriyawetiya',
    city: 'Kelaniya',
    point: { latitude: 6.9805435, longitude: 79.9204679 },
    source: 'OpenStreetMap named place node 6569569433',
    approximate: true,
  },
  Dalugama: {
    referenceName: 'Dalugama',
    city: 'Kelaniya',
    point: { latitude: 6.9745876, longitude: 79.9183350 },
    source: 'OpenStreetMap named place node 6569569435',
    approximate: true,
  },
  Dippitigoda: {
    referenceName: 'Dippitigoda',
    city: 'Kelaniya',
    point: { latitude: 6.9748457, longitude: 79.9057629 },
    source: 'OpenStreetMap named place node 6569569437',
    approximate: true,
  },
  Wewelduwa: {
    referenceName: 'Wewelduwa',
    city: 'Kelaniya',
    point: { latitude: 6.9768699, longitude: 79.9127856 },
    source: 'OpenStreetMap named place node 3593151826',
    approximate: true,
  },
  Himbutuwegoda: unavailableAreaPreset('Himbutuwegoda'),
  'Hunupitiya North': {
    referenceName: 'Hunupitiya North',
    city: 'Kelaniya',
    point: { latitude: 6.9901164, longitude: 79.9047806 },
    source: 'OpenStreetMap named place node 6569569432',
    approximate: true,
  },
  'Hunupitiya South': {
    referenceName: 'Hunupitiya South',
    city: 'Kelaniya',
    point: { latitude: 6.9808276, longitude: 79.9018662 },
    source: 'OpenStreetMap named place node 6569569436',
    approximate: true,
  },
  Koholwila: {
    referenceName: 'Koholwila',
    city: 'Kelaniya',
    point: { latitude: 6.9655612, longitude: 79.9248071 },
    source: 'OpenStreetMap named place node 7023723171',
    approximate: true,
  },
  Nungamugoda: {
    referenceName: 'Nungamugoda',
    city: 'Kelaniya',
    point: { latitude: 6.9629472, longitude: 79.9138693 },
    source: 'OpenStreetMap Nungamugoda Road way 385563576',
    approximate: true,
  },
  Kelaniya: {
    referenceName: 'Kelaniya',
    city: 'Kelaniya',
    point: { latitude: 6.9502334, longitude: 79.9171903 },
    source: 'OpenStreetMap Kelaniya town node 1924765777',
    approximate: true,
  },
  Galedanda: {
    referenceName: 'Galedanda',
    city: 'Kelaniya',
    point: { latitude: 6.9626755, longitude: 79.9299895 },
    source: 'OpenStreetMap named place node 7023723170',
    approximate: true,
  },
  Wanawasala: {
    referenceName: 'Wanawasala',
    city: 'Kelaniya',
    point: { latitude: 6.9744577, longitude: 79.8999357 },
    source: 'OpenStreetMap named place node 6569569438',
    approximate: true,
  },
  Galborella: {
    referenceName: 'Galborella',
    city: 'Kelaniya',
    point: { latitude: 6.9592878, longitude: 79.9005805 },
    source: 'OpenStreetMap named place node 7023723174',
    approximate: true,
  },
  Pilapitiya: {
    referenceName: 'Pilapitiya',
    city: 'Kelaniya',
    point: { latitude: 6.9512782, longitude: 79.9098615 },
    source: 'OpenStreetMap named place node 5205590341',
    approximate: true,
  },
  Sinharamulla: {
    referenceName: 'Sinharamulla',
    city: 'Kelaniya',
    point: { latitude: 6.9503323, longitude: 79.9149659 },
    source: 'OpenStreetMap named place node 5316017625',
    approximate: true,
  },
  Petiyagoda: unavailableAreaPreset('Petiyagoda'),
};

export const PROPERTY_AREAS = Object.keys(PROPERTY_AREA_PRESETS);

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

export const KELANIYA_UNIVERSITY = SRI_LANKAN_UNIVERSITIES.find(
  (university) => university.id === 'kln',
);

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
