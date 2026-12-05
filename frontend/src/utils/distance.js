import { SRI_LANKAN_UNIVERSITIES } from '../constants/index.js';

const isValidCoordinatePair = (latitude, longitude) => (
  Number.isFinite(latitude) && latitude >= -90 && latitude <= 90
  && Number.isFinite(longitude) && longitude >= -180 && longitude <= 180
);

export const calculateHaversineDistanceKm = (latitude1, longitude1, latitude2, longitude2) => {
  if (
    !isValidCoordinatePair(latitude1, longitude1)
    || !isValidCoordinatePair(latitude2, longitude2)
  ) {
    return null;
  }

  const toRadians = (degrees) => (degrees * Math.PI) / 180;
  const latitudeDifference = toRadians(latitude2 - latitude1);
  const longitudeDifference = toRadians(longitude2 - longitude1);
  const haversine = (
    Math.sin(latitudeDifference / 2) ** 2
    + Math.cos(toRadians(latitude1))
      * Math.cos(toRadians(latitude2))
      * Math.sin(longitudeDifference / 2) ** 2
  );
  return 6371.0088 * 2 * Math.asin(Math.sqrt(Math.min(1, haversine)));
};

export const calculatePropertyCampusDistanceKm = (property) => {
  const coordinates = [property?.latitude, property?.longitude];
  if (isValidCoordinatePair(...coordinates)) {
    const listedUniversity = SRI_LANKAN_UNIVERSITIES.find(
      (university) => university.name === property.nearestUniversity,
    );
    const campuses = listedUniversity ? [listedUniversity] : SRI_LANKAN_UNIVERSITIES;
    const distances = campuses
      .map((campus) => calculateHaversineDistanceKm(
        campus.lat,
        campus.lng,
        property.latitude,
        property.longitude,
      ))
      .filter(Number.isFinite);
    return distances.length > 0 ? Math.min(...distances) : null;
  }

  if (property?.distanceKm == null || String(property.distanceKm).trim() === '') {
    return null;
  }
  const storedDistance = Number(property.distanceKm);
  return Number.isFinite(storedDistance) && storedDistance >= 0 ? storedDistance : null;
};
