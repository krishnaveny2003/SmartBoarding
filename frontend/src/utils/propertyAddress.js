import { PROPERTY_AREAS } from '../constants/index.js';

export const getCityForArea = (area) => (PROPERTY_AREAS.includes(area) ? 'Kelaniya' : '');

export const formatPropertyAddress = ({ buildingNumber, streetName, area }) => {
  const parts = [buildingNumber, streetName]
    .map((part) => (typeof part === 'string' ? part.trim() : ''))
    .filter(Boolean);

  if (PROPERTY_AREAS.includes(area)) {
    parts.push(area);
    const city = getCityForArea(area);
    if (city && city !== area) parts.push(city);
  }

  return parts.join(', ');
};
