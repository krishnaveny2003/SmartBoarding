import assert from 'node:assert/strict';
import test from 'node:test';
import { formatPropertyAddress, getCityForArea } from './propertyAddress.js';

test('formats a Dalugama address with its Kelaniya hierarchy', () => {
  assert.equal(getCityForArea('Dalugama'), 'Kelaniya');
  assert.equal(formatPropertyAddress({
    buildingNumber: 'No. 42/3',
    streetName: 'Kandy Road',
    area: 'Dalugama',
  }), 'No. 42/3, Kandy Road, Dalugama, Kelaniya');
});

test('updates the address suffix when the selected area changes', () => {
  const address = (area) => formatPropertyAddress({
    buildingNumber: 'No. 42/3',
    streetName: 'Kandy Road',
    area,
  });
  assert.equal(address('Warakanatta'), 'No. 42/3, Kandy Road, Warakanatta, Kelaniya');
  assert.equal(address('Dalugama'), 'No. 42/3, Kandy Road, Dalugama, Kelaniya');
});

test('trims empty components and avoids repeating Kelaniya', () => {
  assert.equal(formatPropertyAddress({
    buildingNumber: ' No. 7 ',
    streetName: ' Main Road ',
    area: 'Kelaniya',
  }), 'No. 7, Main Road, Kelaniya');
  assert.equal(formatPropertyAddress({ buildingNumber: '', streetName: 'Main Road', area: '' }), 'Main Road');
});
