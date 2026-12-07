import { useEffect } from 'react';
import { divIcon } from 'leaflet';
import { MapContainer, Marker, TileLayer, useMap, useMapEvents } from 'react-leaflet';
import 'leaflet/dist/leaflet.css';

const propertyMarkerIcon = divIcon({
  className: '',
  html: '<div style="width:22px;height:22px;border:3px solid #fff;border-radius:50% 50% 50% 0;background:#A55704;box-shadow:0 1px 5px #333;transform:rotate(-45deg)"></div>',
  iconSize: [22, 22],
  iconAnchor: [11, 22],
});

const MapViewUpdater = ({ center, zoom }) => {
  const map = useMap();
  const [latitude, longitude] = center;

  useEffect(() => {
    map.flyTo([latitude, longitude], zoom, { duration: 0.4 });
  }, [latitude, longitude, map, zoom]);

  return null;
};

const MapClickHandler = ({ onPositionChange }) => {
  useMapEvents({
    click(event) {
      onPositionChange({
        latitude: event.latlng.lat,
        longitude: event.latlng.lng,
      });
    },
  });

  return null;
};

export const PropertyLocationMap = ({
  center,
  position,
  onPositionChange,
}) => (
  <MapContainer
    center={center}
    zoom={position ? 16 : 13}
    scrollWheelZoom
    className="w-full h-full"
    aria-label="Interactive OpenStreetMap property location"
  >
    <MapViewUpdater center={center} zoom={position ? 16 : 13} />
    <TileLayer
      attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
      url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
    />
    <MapClickHandler onPositionChange={onPositionChange} />
    {position && (
      <Marker
        position={[position.latitude, position.longitude]}
        icon={propertyMarkerIcon}
        draggable
        eventHandlers={{
          dragend(event) {
            const point = event.target.getLatLng();
            onPositionChange({ latitude: point.lat, longitude: point.lng });
          },
        }}
      />
    )}
  </MapContainer>
);

export default PropertyLocationMap;
