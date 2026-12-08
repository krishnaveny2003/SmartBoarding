import assert from 'node:assert/strict';
import test from 'node:test';
import {
  isSriLankanPhone,
  isTrimmedRequired,
  passwordError,
  validateDateRange,
  validateFile,
  isAllowedValue,
  validateDateOrder,
  validateTextLength,
} from './validation.js';

test('validates trimmed required text and Sri Lankan phone formats', () => {
  assert.equal(isTrimmedRequired('  name  '), true);
  assert.equal(isTrimmedRequired('   '), false);
  assert.equal(isSriLankanPhone('0771234567'), true);
  assert.equal(isSriLankanPhone('+94771234567'), true);
  assert.equal(isSriLankanPhone('abc'), false);
});

test('uses the shared password length policy', () => {
  assert.equal(passwordError('1234567'), 'Password must be at least 8 characters long.');
  assert.equal(passwordError('12345678'), '');
  assert.equal(passwordError('x'.repeat(73), 8, 72), 'Password must be no more than 72 characters long.');
});

test('rejects past move-in dates and out-of-range durations', () => {
  assert.equal(validateDateRange({
    moveInDate: '2020-01-01',
    durationMonths: 3,
    today: new Date('2026-12-08T12:00:00'),
  })?.field, 'moveInDate');
  assert.equal(validateDateRange({
    moveInDate: '2026-12-09',
    durationMonths: 25,
    today: new Date('2026-12-08T12:00:00'),
  })?.field, 'stayDurationMonths');
});

test('rejects unsupported and oversized files', () => {
  assert.equal(validateFile({ type: 'text/plain', size: 10 }), 'Choose a PNG, JPEG, or WebP image.');
  assert.equal(validateFile({ type: 'image/png', size: 5 * 1024 * 1024 + 1 }),
    'The selected file must be no larger than 5 MB.');
});

test('validates allowed values, text lengths, and date order', () => {
  assert.equal(isAllowedValue('MAINTENANCE', ['AVAILABLE', 'OCCUPIED', 'MAINTENANCE']), true);
  assert.equal(isAllowedValue('OTHER', ['AVAILABLE', 'OCCUPIED']), false);
  assert.equal(validateTextLength(' ', { required: true, label: 'Reason' }), 'Reason is required.');
  assert.match(validateTextLength('toolong', { max: 3 }), /no more than 3/);
  assert.equal(validateDateOrder('2026-12-10', '2026-12-09'), 'End date cannot be before start date.');
});
