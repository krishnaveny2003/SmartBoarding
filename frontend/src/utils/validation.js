export const isTrimmedRequired = (value) => typeof value === 'string' && value.trim().length > 0;

export const isEmail = (value) => {
  if (typeof value !== 'string') return false;
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value.trim());
};

export const UNIVERSITY_STUDENT_EMAIL =
  /^[a-z]{7}-[a-z]{2,6}[0-9]{5,8}@stu\.kln\.ac\.lk$/i;

export const isSriLankanPhone = (value) => {
  if (typeof value !== 'string') return false;
  const trimmed = value.trim();
  if (!/^[+0-9][0-9 ()-]{6,19}$/.test(trimmed)) return false;
  const compact = trimmed.replace(/[ ()-]/g, '');
  return /^0[1-9]\d{8}$/.test(compact)
    || /^\+?94[1-9]\d{8}$/.test(compact);
};

export const passwordError = (value, minimum = 8, maximum = 72) => {
  if (typeof value !== 'string' || value.length === 0) return 'Password is required.';
  if (value.length < minimum) return `Password must be at least ${minimum} characters long.`;
  if (value.length > maximum) return `Password must be no more than ${maximum} characters long.`;
  return '';
};

export const isNumberInRange = (value, minimum, maximum) => {
  if (value === '' || value === null || value === undefined) return false;
  const number = Number(value);
  return Number.isFinite(number) && number >= minimum && number <= maximum;
};

export const validateDateRange = ({ moveInDate, durationMonths, today = new Date() }) => {
  if (!moveInDate) return { field: 'moveInDate', message: 'Expected move-in date is required.' };
  const parsed = new Date(`${moveInDate}T00:00:00`);
  if (Number.isNaN(parsed.getTime())) return { field: 'moveInDate', message: 'Enter a valid move-in date.' };
  const todayString = new Date(today.getFullYear(), today.getMonth(), today.getDate());
  if (parsed < todayString) return { field: 'moveInDate', message: 'Move-in date cannot be in the past.' };
  const duration = Number(durationMonths);
  if (!Number.isInteger(duration) || duration < 1 || duration > 24) {
    return { field: 'stayDurationMonths', message: 'Stay duration must be between 1 and 24 months.' };
  }
  return null;
};

export const validateFile = (file, {
  allowedTypes = ['image/png', 'image/jpeg', 'image/webp'],
  maxBytes = 5 * 1024 * 1024,
} = {}) => {
  if (!file) return 'A file is required.';
  if (!allowedTypes.includes(file.type)) return 'Choose a PNG, JPEG, or WebP image.';
  if (file.size <= 0) return 'The selected file is empty.';
  if (file.size > maxBytes) return 'The selected file must be no larger than 5 MB.';
  return '';
};

export const validateFileList = (files, { maxFiles = 5, ...fileOptions } = {}) => {
  const list = Array.from(files || []);
  if (list.length > maxFiles) return `Choose no more than ${maxFiles} files.`;
  for (const file of list) {
    const error = validateFile(file, fileOptions);
    if (error) return error;
  }
  return '';
};

export const getApiFieldErrors = (error) => {
  const body = error?.response?.data;
  if (body?.data && typeof body.data === 'object' && !Array.isArray(body.data)) return body.data;
  if (body?.fieldErrors && typeof body.fieldErrors === 'object') return body.fieldErrors;
  return {};
};

export const getApiErrorMessage = (error, fallback = 'The request could not be completed.') =>
  error?.response?.data?.message || error?.message || fallback;

export const isAllowedValue = (value, allowed) =>
  allowed.includes(value);

export const validateTextLength = (value, { required = false, min = 0, max = Infinity, label = 'This field' } = {}) => {
  if (typeof value !== 'string') value = String(value ?? '');
  const trimmed = value.trim();
  if (required && !trimmed) return `${label} is required.`;
  if (trimmed.length < min) return `${label} must be at least ${min} characters.`;
  if (trimmed.length > max) return `${label} must be no more than ${max} characters.`;
  return '';
};

export const validateDateOrder = (start, end, { startLabel = 'Start date', endLabel = 'End date' } = {}) => {
  if (!start || !end) return '';
  if (new Date(`${end}T00:00:00`) < new Date(`${start}T00:00:00`)) {
    return `${endLabel} cannot be before ${startLabel.toLowerCase()}.`;
  }
  return '';
};
