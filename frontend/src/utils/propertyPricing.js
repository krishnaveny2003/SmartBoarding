export const formatAvailableBedPriceRange = (property) => {
  const rooms = property?.rooms || [];
  const activeRooms = rooms.filter((room) => !room.status
    || String(room.status).toUpperCase() === 'ACTIVE');
  const availableBeds = activeRooms.reduce(
    (total, room) => total + Math.max(0, Number(room.availableBeds) || 0),
    0,
  );

  if (availableBeds === 0) {
    return rooms.length > 0 ? 'No beds available' : 'No rooms available';
  }

  const minimum = Number(property?.minAvailablePricePerBed);
  const maximum = Number(property?.maxAvailablePricePerBed);
  if (!Number.isFinite(minimum) || minimum <= 0
    || !Number.isFinite(maximum) || maximum <= 0) {
    return 'Price not available';
  }

  const minimumLabel = minimum.toLocaleString();
  const maximumLabel = maximum.toLocaleString();
  return minimum === maximum
    ? `LKR ${minimumLabel} / bed`
    : `LKR ${minimumLabel} – ${maximumLabel} / bed`;
};
