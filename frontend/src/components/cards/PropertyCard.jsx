import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Heart, MapPin, CheckCircle, ArrowRight, ChevronLeft, ChevronRight, SlidersHorizontal } from 'lucide-react';
import { useApp } from '../../context/AppContext';
import { calculateHaversineDistanceKm, calculatePropertyCampusDistanceKm } from '../../utils/distance';
import { formatAvailableBedPriceRange } from '../../utils/propertyPricing';

export const PropertyCard = ({ property, viewMode = 'grid', distanceOrigin = null, premium = false }) => {
  const navigate = useNavigate();
  const { isFavorite, toggleFavorite, addToCompare, compareList } = useApp();
  const [activeImageIdx, setActiveImageIdx] = useState(0);

  const images = property.images && property.images.length > 0
    ? property.images
    : ['https://images.unsplash.com/photo-1555854877-bab0e564b8d5?auto=format&fit=crop&w=800&q=80'];
  const fallbackImage = 'https://images.unsplash.com/photo-1555854877-bab0e564b8d5?auto=format&fit=crop&w=800&q=80';
  const handleImageError = (event) => {
    const image = event.currentTarget;
    if (image.dataset.fallbackApplied) {
      image.hidden = true;
      return;
    }
    image.dataset.fallbackApplied = 'true';
    image.src = fallbackImage;
  };

  const handleNextImage = (e) => {
    e.stopPropagation();
    setActiveImageIdx((prev) => (prev + 1) % images.length);
  };

  const handlePrevImage = (e) => {
    e.stopPropagation();
    setActiveImageIdx((prev) => (prev - 1 + images.length) % images.length);
  };

  const roomPriceRange = formatAvailableBedPriceRange(property);
  const totalAvailableBeds = property.rooms
    ? property.rooms.reduce((total, room) => total + (room.availableBeds || 0), 0)
    : 0;
  const calculatedDistance = property.searchDistanceKm != null
    ? Number(property.searchDistanceKm)
    : distanceOrigin
      ? calculateHaversineDistanceKm(
        distanceOrigin.latitude,
        distanceOrigin.longitude,
        property.latitude,
        property.longitude,
      )
      : calculatePropertyCampusDistanceKm(property);
  const distanceLabel = Number.isFinite(calculatedDistance)
    ? `~${calculatedDistance.toFixed(2)} km straight-line`
    : 'Distance unavailable';

  const inCompare = compareList.some((p) => p.id === property.id);
  const openPropertyDetails = () => {
    const search = distanceOrigin
      ? `?latitude=${encodeURIComponent(distanceOrigin.latitude)}&longitude=${encodeURIComponent(distanceOrigin.longitude)}`
      : '';
    navigate(`/student/properties/${property.id}${search}`);
  };

  const handleToggleFavorite = async (event) => {
    event.stopPropagation();
    try {
      await toggleFavorite(property.id);
    } catch (error) {
      window.alert(error.message);
    }
  };

  if (viewMode === 'list') {
    return (
      <div className="bg-white rounded-2xl border border-[#E8D8C5] hover:border-[#A55704]/45 hover:shadow-md transition-all duration-200 overflow-hidden flex flex-col md:flex-row group">
        {/* Image side */}
        <div className="relative md:w-72 h-56 md:h-auto shrink-0 bg-gray-100 overflow-hidden">
          <img
            src={images[activeImageIdx]}
            alt={property.name}
            loading="lazy"
            decoding="async"
            onError={handleImageError}
            className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300"
          />
          {images.length > 1 && (
            <div className="absolute inset-0 flex items-center justify-between px-2 opacity-0 group-hover:opacity-100 transition-opacity">
              <button
                type="button"
                onClick={handlePrevImage}
                className="w-7 h-7 rounded-full bg-white/90 text-gray-800 flex items-center justify-center hover:bg-white shadow-xs"
              >
                <ChevronLeft className="w-4 h-4" />
              </button>
              <button
                type="button"
                onClick={handleNextImage}
                className="w-7 h-7 rounded-full bg-white/90 text-gray-800 flex items-center justify-center hover:bg-white shadow-xs"
              >
                <ChevronRight className="w-4 h-4" />
              </button>
            </div>
          )}
          <button
            type="button"
            onClick={handleToggleFavorite}
            className="absolute top-3 right-3 p-2 rounded-full bg-white/80 hover:bg-white backdrop-blur-xs transition-colors shadow-xs"
          >
            <Heart
              className={`w-4 h-4 transition-colors ${
                isFavorite(property.id) ? 'fill-rose-500 text-rose-500' : 'text-gray-600'
              }`}
            />
          </button>
          <div className="absolute bottom-3 left-3 flex gap-1.5 flex-wrap">
            <span className="px-2 py-0.5 rounded-md bg-black/60 text-white text-[11px] font-semibold backdrop-blur-xs">
              {property.genderCategory}
            </span>
          </div>
        </div>

        {/* Content side */}
        <div className="p-5 flex-1 flex flex-col justify-between">
          <div>
            <div className="flex items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                {property.isVerified && (
                  <span className="inline-flex items-center gap-1 text-[11px] font-bold text-emerald-800 bg-emerald-50 px-2 py-0.5 rounded-full border border-emerald-200">
                    <CheckCircle className="w-3 h-3 text-emerald-600" /> Verified
                  </span>
                )}
                <span className="text-xs text-[#647168]">{property.nearestUniversity}</span>
              </div>
              <div className="flex items-center gap-1 text-xs font-bold text-[#09251C]">
                ⭐ {property.rating ?? '—'}
                <span className="text-[#647168] font-normal">({property.reviewCount || 0})</span>
              </div>
            </div>

            <h3
              onClick={openPropertyDetails}
              className="text-lg font-bold text-[#09251C] mt-1.5 hover:underline cursor-pointer"
            >
              {property.name}
            </h3>

            <div className="flex items-center gap-1 text-xs text-[#647168] mt-1">
              <MapPin className="w-3.5 h-3.5 text-[#A55704] shrink-0" />
              <span className="truncate">{property.address}</span>
              <span className="text-gray-300">•</span>
              <span className="font-semibold text-[#09251C]">{distanceLabel}</span>
            </div>
            <p className="mt-1 text-[11px] text-[#647168]">
              {property.propertyType?.replaceAll('_', ' ') || 'Boarding House'}
            </p>

            <p className="text-xs text-[#647168] mt-2 line-clamp-2 leading-relaxed">
              {property.description}
            </p>

            <div className="flex items-center gap-1.5 flex-wrap mt-3">
              {property.amenities &&
                property.amenities.slice(0, 4).map((amenity, idx) => (
                  <span key={idx} className="text-[11px] bg-[#F8EADC] border border-[#E8D8C5] text-[#09251C] px-2 py-0.5 rounded-lg">
                    {amenity}
                  </span>
                ))}
              {property.amenities && property.amenities.length > 4 && (
                <span className="text-[10px] text-[#647168]">+{property.amenities.length - 4} more</span>
              )}
            </div>
          </div>

          <div className="flex items-center justify-between pt-4 mt-4 border-t border-[#E8D8C5]">
            <div>
              <span className="text-base font-extrabold text-[#09251C]">
                {roomPriceRange}
              </span>
            </div>

            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={() => addToCompare(property)}
                className={`p-2 rounded-xl border text-xs font-medium flex items-center gap-1 transition-colors ${
                  inCompare
                    ? 'bg-[#09251C] text-white border-[#09251C]'
                    : 'bg-white border-[#E8D8C5] text-[#647168] hover:bg-gray-50'
                }`}
                title="Add to Comparison"
              >
                <SlidersHorizontal className="w-3.5 h-3.5" />
                <span className="hidden sm:inline">{inCompare ? 'Comparing' : 'Compare'}</span>
              </button>
              <button
                type="button"
                onClick={openPropertyDetails}
                className="px-4 py-2 rounded-xl bg-[#09251C] text-white text-xs font-semibold hover:bg-[#061913] transition-colors flex items-center gap-1.5"
              >
                View Details <ArrowRight className="w-3.5 h-3.5" />
              </button>
            </div>
          </div>
        </div>
      </div>
    );
  }

  // Grid view (Default)
  return (
    <div
      className={`bg-[#FFFDFC] overflow-hidden flex flex-col group transition-all duration-300 ${
        premium
          ? 'rounded-[22px] border border-[#E8D8C5] shadow-[0_12px_36px_rgba(9,37,28,.08)] hover:-translate-y-1 hover:border-[#A55704]/45 hover:shadow-[0_20px_44px_rgba(9,37,28,.14)]'
          : 'rounded-2xl border border-[#E8D8C5] hover:border-[#A55704]/45 hover:shadow-lg'
      }`}
    >
      {/* Top Image Preview Carousel */}
      <div className={`relative bg-[#F3D2AF]/30 overflow-hidden ${premium ? 'h-56 sm:h-60' : 'h-48'}`}>
        <img
          src={images[activeImageIdx]}
          alt={property.name}
          loading="lazy"
          decoding="async"
          onError={handleImageError}
          className="w-full h-full object-cover group-hover:scale-[1.04] transition-transform duration-500"
        />

        {images.length > 1 && (
          <div className="absolute inset-0 flex items-center justify-between px-2 opacity-0 group-hover:opacity-100 transition-opacity">
            <button
              type="button"
              onClick={handlePrevImage}
              className="w-7 h-7 rounded-full bg-white/90 text-gray-800 flex items-center justify-center hover:bg-white shadow-xs"
            >
              <ChevronLeft className="w-4 h-4" />
            </button>
            <button
              type="button"
              onClick={handleNextImage}
              className="w-7 h-7 rounded-full bg-white/90 text-gray-800 flex items-center justify-center hover:bg-white shadow-xs"
            >
              <ChevronRight className="w-4 h-4" />
            </button>
          </div>
        )}

        <button
          type="button"
          onClick={handleToggleFavorite}
          className="absolute top-4 right-4 p-2.5 rounded-full bg-[#FFFDFC]/95 text-[#09251C] hover:bg-[#F3D2AF] backdrop-blur-sm transition-colors shadow-sm"
        >
          <Heart
            className={`w-4 h-4 transition-colors ${
              isFavorite(property.id) ? 'fill-rose-500 text-rose-500' : 'text-gray-600'
            }`}
          />
        </button>

        <div className="absolute top-3 left-3 flex gap-1.5 flex-wrap">
          {property.isVerified && (
            <span className="inline-flex items-center gap-1 text-[10px] font-bold text-[#09251C] bg-[#F8EADC]/95 px-2.5 py-1 rounded-full shadow-sm">
              <CheckCircle className="w-3 h-3 text-[#A55704]" /> Verified
            </span>
          )}
          <span className="px-2 py-0.5 rounded-full bg-black/60 text-white text-[10px] font-semibold backdrop-blur-xs">
            {property.genderCategory}
          </span>
          <span className="px-2 py-0.5 rounded-full bg-white/90 text-[#09251C] text-[10px] font-semibold">
            {property.propertyType?.replaceAll('_', ' ') || 'Boarding House'}
          </span>
        </div>

        <div className="absolute bottom-2 right-2 px-2 py-0.5 rounded-md bg-black/50 text-white text-[10px] font-medium backdrop-blur-xs">
          {totalAvailableBeds} {totalAvailableBeds === 1 ? 'bed' : 'beds'} available
        </div>
      </div>

      {/* Card Info */}
      <div className={`flex-1 flex flex-col justify-between ${premium ? 'p-5' : 'p-4'}`}>
        <div>
          <div className="flex items-center justify-between text-xs text-[#647168]">
            <span className="truncate max-w-[180px] font-medium">{property.nearestUniversity}</span>
            <div className="flex items-center gap-1 text-xs font-bold text-[#09251C]">
              ⭐ {property.rating ?? '—'}
              <span className="text-[#647168] font-normal">({property.reviewCount || 0})</span>
            </div>
          </div>

          <h3
            onClick={openPropertyDetails}
            className={`${premium ? 'text-lg' : 'text-base'} font-bold text-[#09251C] mt-2 hover:text-[#A55704] cursor-pointer line-clamp-1 transition-colors`}
          >
            {property.name}
          </h3>

          <div className="flex items-center gap-1 text-xs text-[#647168] mt-1">
            <MapPin className="w-3.5 h-3.5 text-[#A55704] shrink-0" />
            <span className="truncate">{property.city}</span>
            <span className="text-gray-300">•</span>
            <span className="font-semibold text-[#09251C]">{distanceLabel}</span>
          </div>

          <div className="flex items-center gap-1 flex-wrap mt-2.5">
            {property.amenities &&
              property.amenities.slice(0, 3).map((amenity, idx) => (
                <span key={idx} className="text-[10px] bg-[#F8EADC] border border-[#E8D8C5] text-[#09251C] px-2 py-0.5 rounded-md">
                  {amenity}
                </span>
              ))}
            {property.amenities && property.amenities.length > 3 && (
              <span className="text-[10px] text-[#647168]">+{property.amenities.length - 3}</span>
            )}
          </div>
        </div>

        <div className="flex items-center justify-between pt-3 mt-3 border-t border-[#E8D8C5]">
          <div>
            <span className="text-sm font-extrabold text-[#09251C]">
              {roomPriceRange}
            </span>
          </div>

          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() => addToCompare(property)}
              className={`p-1.5 rounded-lg border text-xs transition-colors ${
                inCompare
                  ? 'bg-[#09251C] text-white border-[#09251C]'
                  : 'bg-white border-[#E8D8C5] text-[#647168] hover:bg-gray-50'
              }`}
              title="Add to Comparison"
            >
              <SlidersHorizontal className="w-3.5 h-3.5" />
            </button>
            <button
              type="button"
              onClick={openPropertyDetails}
              className={`${premium ? 'px-4 py-2.5' : 'px-3 py-1.5'} rounded-xl bg-[#09251C] text-white text-xs font-bold hover:bg-[#061913] active:translate-y-px transition-all flex items-center gap-1.5 shadow-[0_8px_18px_rgba(9,37,28,.12)]`}
            >
              Details
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};

export default PropertyCard;
