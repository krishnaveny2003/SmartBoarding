import { KELANIYA_UNIVERSITY, PROPERTY_AREA_PRESETS } from '../constants/index.js';
import { calculateHaversineDistanceKm } from './distance.js';

export const formatCampusDistance = (distanceKm) => {
  if (!Number.isFinite(distanceKm) || distanceKm < 0) return '';
  return distanceKm < 1
    ? `${Math.round(distanceKm * 1000)} m`
    : `${distanceKm.toFixed(1)} km`;
};

export const getCampusProximityNote = ({
  area,
  latitude,
  longitude,
  exactLocation = false,
}) => {
  const preset = PROPERTY_AREA_PRESETS[area];
  if (!preset || !KELANIYA_UNIVERSITY) return '';
  const distanceKm = calculateHaversineDistanceKm(
    latitude,
    longitude,
    KELANIYA_UNIVERSITY.lat,
    KELANIYA_UNIVERSITY.lng,
  );
  const distance = formatCampusDistance(distanceKm);
  if (!distance) return '';
  const locationLabel = exactLocation
    ? `${area} property pin`
    : `${preset.referenceName} approximate area reference`;
  return `${locationLabel}, approximately ${distance} straight-line to University of Kelaniya`;
};
