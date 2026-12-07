import assert from 'node:assert/strict';
import test from 'node:test';
import { KELANIYA_UNIVERSITY, PROPERTY_AREAS, PROPERTY_AREA_PRESETS } from '../constants/index.js';
import { formatCampusDistance, getCampusProximityNote } from './campusProximity.js';

test('all approved areas have a quick-pin preset status', () => {
  assert.equal(PROPERTY_AREAS.length, 17);
  for (const area of PROPERTY_AREAS) {
    const preset = PROPERTY_AREA_PRESETS[area];
    assert.ok(preset.referenceName);
    if (preset.point) {
      assert.ok(Number.isFinite(preset.point.latitude));
      assert.ok(Number.isFinite(preset.point.longitude));
      assert.equal(preset.approximate, true);
    } else {
      assert.ok(preset.unavailableReason);
      assert.equal('latitude' in preset || 'longitude' in preset, false);
    }
  }
});

test('formats straight-line campus distance in metres and kilometres', () => {
  assert.equal(formatCampusDistance(0.5), '500 m');
  assert.equal(formatCampusDistance(1.24), '1.2 km');
  assert.equal(formatCampusDistance(Number.NaN), '');
});

test('proximity note follows marker coordinates and labels approximate presets', () => {
  const preset = PROPERTY_AREA_PRESETS.Dalugama.point;
  const note = getCampusProximityNote({
    area: 'Dalugama',
    latitude: preset.latitude,
    longitude: preset.longitude,
  });
  assert.match(note, /^Dalugama approximate area reference, approximately \d+ m straight-line/);

  const movedNote = getCampusProximityNote({
    area: 'Dalugama',
    latitude: KELANIYA_UNIVERSITY.lat + 0.01,
    longitude: KELANIYA_UNIVERSITY.lng,
    exactLocation: true,
  });
  assert.match(movedNote, /^Dalugama property pin, approximately 1\.1 km straight-line/);
  assert.notEqual(movedNote, note);
});
