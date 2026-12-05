import React, { useState, useEffect } from 'react';
import { useSearchParams } from 'react-router-dom';
import propertyService from '../../services/propertyService';
import PropertyCard from '../../components/cards/PropertyCard';
import EmptyState from '../../components/common/EmptyState';
import { PropertyCardSkeleton } from '../../components/common/SkeletonLoader';
import {
  Search,
  SlidersHorizontal,
  LayoutGrid,
  List,
  RotateCcw,
  Check,
  Building,
} from 'lucide-react';
import { AMENITIES_LIST, SRI_LANKAN_UNIVERSITIES } from '../../constants';

export const FindBoarding = () => {
  const [searchParams, setSearchParams] = useSearchParams();

  // Filters state initialized from URL params if present
  const [keyword, setKeyword] = useState(searchParams.get('keyword') || '');
  const [location, setLocation] = useState(searchParams.get('location') || '');
  const [university, setUniversity] = useState(searchParams.get('university') || 'All');
  const [gender, setGender] = useState(searchParams.get('gender') || 'All');
  const [propertyType, setPropertyType] = useState(searchParams.get('propertyType') || 'All');
  const [roomType, setRoomType] = useState(searchParams.get('roomType') || '');
  const [minPrice, setMinPrice] = useState(searchParams.get('minPrice') || '');
  const [maxPrice, setMaxPrice] = useState(searchParams.get('maxPrice') || '');
  const [minAvailableBeds, setMinAvailableBeds] = useState(searchParams.get('minAvailableBeds') || '');
  const [maxDistance, setMaxDistance] = useState(searchParams.get('maxDistance') || '');
  const [latitude, setLatitude] = useState(searchParams.get('latitude') || '');
  const [longitude, setLongitude] = useState(searchParams.get('longitude') || '');
  const [selectedAmenities, setSelectedAmenities] = useState([]);
  const [minRating, setMinRating] = useState('');
  const [sortBy, setSortBy] = useState('price-asc');
  const [viewMode, setViewMode] = useState('grid'); // 'grid' | 'list'

  const [properties, setProperties] = useState([]);
  const [page, setPage] = useState(0);
  const [pageInfo, setPageInfo] = useState({ totalElements: 0, totalPages: 0, first: true, last: true });
  const [loading, setLoading] = useState(true);
  const [searchError, setSearchError] = useState('');
  const [mobileFilterOpen, setMobileFilterOpen] = useState(false);

  const fetchProperties = async () => {
    setLoading(true);
    setSearchError('');
    if (Boolean(latitude.trim()) !== Boolean(longitude.trim())) {
      setProperties([]);
      setPageInfo({ totalElements: 0, totalPages: 0, first: true, last: true });
      setSearchError('Enter both latitude and longitude for a search location.');
      setLoading(false);
      return;
    }
    const selectedUniversity = SRI_LANKAN_UNIVERSITIES.find((item) => item.name === university);
    const searchLatitude = latitude || (selectedUniversity ? String(selectedUniversity.lat) : '');
    const searchLongitude = longitude || (selectedUniversity ? String(selectedUniversity.lng) : '');
    if (maxDistance && !searchLatitude && !searchLongitude) {
      setProperties([]);
      setPageInfo({ totalElements: 0, totalPages: 0, first: true, last: true });
      setSearchError('Select a university or enter coordinates to filter by distance.');
      setLoading(false);
      return;
    }
    try {
      const data = await propertyService.searchProperties({
        keyword,
        location,
        university,
        gender,
        propertyType,
        roomType,
        minPrice,
        maxPrice,
        minAvailableBeds,
        maxDistance,
        latitude: searchLatitude,
        longitude: searchLongitude,
        amenities: selectedAmenities,
        minRating,
        sortBy,
        page,
        size: 12,
      });
      setProperties(data.content ?? []);
      setPageInfo({
        totalElements: data.totalElements ?? 0,
        totalPages: data.totalPages ?? 0,
        first: data.first ?? true,
        last: data.last ?? true,
      });
    } catch (error) {
      setProperties([]);
      setPageInfo({ totalElements: 0, totalPages: 0, first: true, last: true });
      setSearchError(error.message || 'Unable to load properties. Please try again.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchProperties();
  }, [
    keyword, location, university, gender, propertyType, roomType,
    minPrice, maxPrice, minAvailableBeds, maxDistance, latitude, longitude,
    selectedAmenities, minRating, sortBy, page,
  ]);

  const handleToggleAmenity = (amenity) => {
    setPage(0);
    if (selectedAmenities.includes(amenity)) {
      setSelectedAmenities(selectedAmenities.filter((a) => a !== amenity));
    } else {
      setSelectedAmenities([...selectedAmenities, amenity]);
    }
  };

  const handleClearFilters = () => {
    setPage(0);
    setKeyword('');
    setLocation('');
    setUniversity('All');
    setGender('All');
    setPropertyType('All');
    setRoomType('');
    setMinPrice('');
    setMaxPrice('');
    setMinAvailableBeds('');
    setMaxDistance('');
    setLatitude('');
    setLongitude('');
    setSelectedAmenities([]);
    setMinRating('');
    setSortBy('price-asc');
    setSearchParams({});
  };
  const selectedUniversity = SRI_LANKAN_UNIVERSITIES.find((item) => item.name === university);
  const distanceOrigin = latitude || longitude
    ? { latitude: Number(latitude), longitude: Number(longitude) }
    : selectedUniversity
      ? { latitude: selectedUniversity.lat, longitude: selectedUniversity.lng }
      : null;

  return (
    <div className="space-y-6">
      {/* Top Banner & Search Summary */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-[#09251C] tracking-tight">
            Find Student Boarding & Rentals
          </h1>
          <p className="text-xs text-[#647168] mt-0.5">
            Showing {pageInfo.totalElements} verified boarding places across Sri Lanka
          </p>
        </div>

        {/* View Switcher & Clear */}
        <div className="flex items-center gap-2 self-start sm:self-auto">
          <button
            type="button"
            onClick={() => setMobileFilterOpen(!mobileFilterOpen)}
            className="lg:hidden px-3 py-2 rounded-xl border border-[#E8D8C5] bg-white text-xs font-semibold flex items-center gap-1.5"
          >
            <SlidersHorizontal className="w-3.5 h-3.5" /> Filters
          </button>

          <div className="flex items-center bg-white border border-[#E8D8C5] rounded-xl p-1 shadow-2xs">
            <button
              type="button"
              onClick={() => setViewMode('grid')}
              className={`p-1.5 rounded-lg text-xs transition-colors ${
                viewMode === 'grid' ? 'bg-[#09251C] text-white' : 'text-[#647168] hover:text-[#09251C]'
              }`}
              title="Grid View"
            >
              <LayoutGrid className="w-4 h-4" />
            </button>
            <button
              type="button"
              onClick={() => setViewMode('list')}
              className={`p-1.5 rounded-lg text-xs transition-colors ${
                viewMode === 'list' ? 'bg-[#09251C] text-white' : 'text-[#647168] hover:text-[#09251C]'
              }`}
              title="List View"
            >
              <List className="w-4 h-4" />
            </button>
          </div>

          <button
            type="button"
            onClick={handleClearFilters}
            className="px-3 py-2 rounded-xl border border-[#E8D8C5] bg-white hover:bg-gray-50 text-xs font-semibold text-[#647168] flex items-center gap-1.5"
          >
            <RotateCcw className="w-3.5 h-3.5" /> Reset
          </button>
        </div>
      </div>

      {/* Main Layout: Filters Sidebar + Results */}
      <div className="grid grid-cols-1 lg:grid-cols-4 gap-8 items-start">
        {/* Filter Controls Sidebar */}
        <div
          className={`bg-white rounded-3xl p-6 border border-[#E8D8C5] shadow-xs space-y-6 ${
            mobileFilterOpen ? 'block' : 'hidden lg:block'
          }`}
        >
          <div className="flex items-center justify-between pb-3 border-b border-[#E8D8C5]">
            <h3 className="text-sm font-bold text-[#09251C] flex items-center gap-2">
              <SlidersHorizontal className="w-4 h-4 text-[#A55704]" /> Filters
            </h3>
            <button
              type="button"
              onClick={handleClearFilters}
              className="text-[11px] text-[#09251C] hover:underline font-bold"
            >
              Clear all
            </button>
          </div>

          {/* Keyword Search */}
          <div className="space-y-1.5">
            <label className="text-xs font-bold text-[#09251C]">Search Keyword</label>
            <div className="relative">
              <Search className="w-3.5 h-3.5 text-[#647168] absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={keyword}
                onChange={(e) => { setPage(0); setKeyword(e.target.value); }}
                placeholder="e.g. Dalugama, Kiribathgoda, quiet room..."
                className="w-full pl-8 pr-3 py-2 text-xs rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#09251C]"
              />
            </div>
          </div>

          <div className="space-y-1.5">
            <label className="text-xs font-bold text-[#09251C]">Location / District / Area</label>
            <input
              type="text"
              value={location}
              onChange={(e) => { setPage(0); setLocation(e.target.value); }}
              placeholder="e.g. Kelaniya, Dalugama"
              className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#09251C]"
            />
          </div>

          {/* University Precinct Filter */}
          <div className="space-y-1.5">
            <label className="text-xs font-bold text-[#09251C]">University Precinct</label>
            <select
              value={university}
              onChange={(e) => { setPage(0); setUniversity(e.target.value); }}
              className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#09251C] cursor-pointer"
            >
              <option value="All">University of Kelaniya (All Precincts)</option>
              {SRI_LANKAN_UNIVERSITIES.map((item) => (
                <option key={item.id} value={item.name}>{item.name}</option>
              ))}
            </select>
          </div>

          {/* Gender Category */}
          <div className="space-y-1.5">
            <label className="text-xs font-bold text-[#09251C]">Gender Category</label>
            <div className="grid grid-cols-1 gap-1.5">
              {['All', 'Female/Girls', 'Male/Boys', 'Any/Mixed'].map((cat) => (
                <label
                  key={cat}
                  className={`flex items-center justify-between px-3 py-2 rounded-xl text-xs font-medium cursor-pointer transition-colors border ${
                    gender === cat
                      ? 'bg-[#F8EADC] text-[#09251C] border-[#09251C]/30 font-bold'
                      : 'border-[#E8D8C5] bg-white text-[#647168] hover:bg-gray-50'
                  }`}
                >
                  <div className="flex items-center gap-2">
                    <input
                      type="radio"
                      name="genderCat"
                      checked={gender === cat}
                      onChange={() => { setPage(0); setGender(cat); }}
                      className="hidden"
                    />
                    <span>{cat === 'All' ? 'All Accommodations' : cat}</span>
                  </div>
                  {gender === cat && <Check className="w-3.5 h-3.5 text-[#09251C]" />}
                </label>
              ))}
            </div>
          </div>

          <div className="space-y-1.5">
            <label className="text-xs font-bold text-[#09251C]">Property Type</label>
            <select
              value={propertyType}
              onChange={(e) => { setPage(0); setPropertyType(e.target.value); }}
              className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#09251C] cursor-pointer"
            >
              <option value="All">All property types</option>
              <option value="BOARDING_HOUSE">Boarding house</option>
              <option value="ANNEX">Annex</option>
              <option value="HOSTEL">Hostel</option>
              <option value="APARTMENT">Apartment</option>
            </select>
          </div>

          <div className="space-y-1.5">
            <label className="text-xs font-bold text-[#09251C]">Room Type</label>
            <input
              type="text"
              value={roomType}
              onChange={(e) => { setPage(0); setRoomType(e.target.value); }}
              placeholder="e.g. 2-Bed Shared"
              className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#09251C]"
            />
          </div>

          {/* Monthly Price Range */}
          <div className="space-y-2">
            <label className="text-xs font-bold text-[#09251C]">
              Monthly Price (LKR)
            </label>
            <div className="grid grid-cols-2 gap-2">
              <input
                type="number"
                value={minPrice}
                onChange={(e) => { setPage(0); setMinPrice(e.target.value); }}
                placeholder="Min Rs."
                className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#09251C]"
              />
              <input
                type="number"
                value={maxPrice}
                onChange={(e) => { setPage(0); setMaxPrice(e.target.value); }}
                placeholder="Max Rs."
                className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#09251C]"
              />
            </div>
          </div>

          <div className="space-y-1.5">
            <label className="text-xs font-bold text-[#09251C]">Minimum Available Beds</label>
            <input
              type="number"
              min="1"
              step="1"
              value={minAvailableBeds}
              onChange={(e) => { setPage(0); setMinAvailableBeds(e.target.value); }}
              placeholder="Any"
              className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#09251C]"
            />
          </div>

          {/* Distance from campus */}
          <div className="space-y-1.5">
            <div className="flex items-center justify-between text-xs">
              <span className="font-bold text-[#09251C]">Max Distance</span>
              <span className="text-[#09251C] font-semibold">{maxDistance ? `${maxDistance} km` : 'Any distance'}</span>
            </div>
            <select
              value={maxDistance}
              onChange={(e) => { setPage(0); setMaxDistance(e.target.value); }}
              className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#09251C] cursor-pointer"
            >
              <option value="">Any distance</option>
              <option value="0.5">Within 0.5 km</option>
              <option value="1.0">Within 1.0 km</option>
              <option value="2.0">Within 2.0 km</option>
              <option value="3.0">Within 3.0 km</option>
            </select>
            <p className="text-[11px] leading-relaxed text-[#647168]">
              Enter a search point to measure straight-line distance. This is not walking or driving distance.
            </p>
            <div className="grid grid-cols-2 gap-2">
              <input
                type="number"
                min="-90"
                max="90"
                step="any"
                value={latitude}
                onChange={(e) => { setPage(0); setLatitude(e.target.value); }}
                placeholder="Latitude"
                aria-label="Search location latitude"
                className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#09251C]"
              />
              <input
                type="number"
                min="-180"
                max="180"
                step="any"
                value={longitude}
                onChange={(e) => { setPage(0); setLongitude(e.target.value); }}
                placeholder="Longitude"
                aria-label="Search location longitude"
                className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#09251C]"
              />
            </div>
          </div>

          {/* Facilities / Amenities Checkboxes */}
          <div className="space-y-2">
            <label className="text-xs font-bold text-[#09251C]">Facilities & Amenities</label>
            <div className="space-y-1.5 max-h-48 overflow-y-auto pr-1">
              {AMENITIES_LIST.map((amenity) => {
                const checked = selectedAmenities.includes(amenity);
                return (
                  <label
                    key={amenity}
                    className="flex items-center gap-2 text-xs text-[#647168] hover:text-[#09251C] cursor-pointer"
                  >
                    <input
                      type="checkbox"
                      checked={checked}
                      onChange={() => handleToggleAmenity(amenity)}
                      className="w-3.5 h-3.5 rounded text-[#09251C] border-gray-300 focus:ring-[#09251C]"
                    />
                    <span>{amenity}</span>
                  </label>
                );
              })}
            </div>
          </div>

          {/* Rating Filter */}
          <div className="space-y-1.5">
            <label className="text-xs font-bold text-[#09251C]">Minimum Rating</label>
            <select
              value={minRating}
              onChange={(e) => { setPage(0); setMinRating(e.target.value); }}
              className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#09251C] cursor-pointer"
            >
              <option value="">Any Rating</option>
              <option value="4.5" disabled>★ 4.5 & above (coming soon)</option>
              <option value="4.0" disabled>★ 4.0 & above (coming soon)</option>
              <option value="3.5" disabled>★ 3.5 & above (coming soon)</option>
            </select>
          </div>
        </div>

        {/* Results Column */}
        <div className="lg:col-span-3 space-y-4">
          {/* Sort bar */}
          <div className="bg-white rounded-2xl px-5 py-3 border border-[#E8D8C5] flex flex-col sm:flex-row sm:items-center justify-between gap-3 text-xs shadow-2xs">
            <span className="text-[#647168]">
              Found <strong className="text-[#09251C]">{pageInfo.totalElements}</strong> matching accommodations
            </span>

            <div className="flex items-center gap-2">
              <span className="text-[#647168] font-medium">Sort by:</span>
              <select
                value={sortBy}
                onChange={(e) => { setPage(0); setSortBy(e.target.value); }}
                className="bg-transparent font-bold text-[#09251C] focus:outline-none cursor-pointer"
              >
                <option value="price-asc">Price: Low to High</option>
                <option value="price-desc">Price: High to Low</option>
                <option value="distance-asc">Distance: Nearest First</option>
                <option value="rating-desc" disabled>Rating: Highest First (coming soon)</option>
              </select>
            </div>
          </div>

          {searchError && (
            <p role="alert" className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-xs text-red-700">
              {searchError}
            </p>
          )}

          {/* Loading Skeleton */}
          {loading ? (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
              {Array.from({ length: 6 }).map((_, i) => (
                <PropertyCardSkeleton key={i} />
              ))}
            </div>
          ) : properties.length === 0 ? (
            <EmptyState
              icon={Building}
              title="No properties match your filters"
              description="Try adjusting your maximum price, distance radius, or clearing some amenity requirements."
              actionLabel="Reset All Filters"
              onAction={handleClearFilters}
            />
          ) : (
            <div
              className={
                viewMode === 'grid'
                  ? 'grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-3 gap-6'
                  : 'space-y-4'
              }
            >
              {properties.map((property) => (
                <PropertyCard
                  key={property.id}
                  property={property}
                  viewMode={viewMode}
                  distanceOrigin={distanceOrigin}
                />
              ))}
            </div>
          )}

          {!loading && pageInfo.totalPages > 1 && (
            <div className="flex items-center justify-between rounded-xl border border-[#E8D8C5] bg-white px-4 py-3">
              <span className="text-xs text-[#647168]">
                Page {page + 1} of {pageInfo.totalPages}
              </span>
              <div className="flex gap-2">
                <button
                  type="button"
                  disabled={pageInfo.first}
                  onClick={() => setPage((current) => Math.max(0, current - 1))}
                  className="rounded-lg border border-[#E8D8C5] px-3 py-1.5 text-xs font-semibold disabled:cursor-not-allowed disabled:opacity-50"
                >
                  Previous
                </button>
                <button
                  type="button"
                  disabled={pageInfo.last}
                  onClick={() => setPage((current) => current + 1)}
                  className="rounded-lg border border-[#E8D8C5] px-3 py-1.5 text-xs font-semibold disabled:cursor-not-allowed disabled:opacity-50"
                >
                  Next
                </button>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

export default FindBoarding;
