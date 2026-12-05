export const getRoomDisplayName = (roomNumber) => {
  const value = String(roomNumber ?? '').trim();
  if (!value) return 'Room';
  return /^room(?:\s|#|-|$)/i.test(value) ? value : `Room ${value}`;
};
