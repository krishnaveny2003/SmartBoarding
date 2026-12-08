import React, { useState, useEffect } from 'react';
import { useParams, useNavigate, useSearchParams } from 'react-router-dom';
import { useApp } from '../../context/AppContext';
import { useAuth } from '../../context/AuthContext';
import propertyService from '../../services/propertyService';
import bookingService from '../../services/bookingService';
import paymentService from '../../services/paymentService';
import reviewService from '../../services/reviewService';
import complaintService from '../../services/complaintService';
import roomService from '../../services/roomService';
import RoomPhotoGallery from '../../components/common/RoomPhotoGallery';
import { getRoomDisplayName } from '../../utils/roomDisplayName';
import {
  calculateHaversineDistanceKm,
  calculatePropertyCampusDistanceKm,
} from '../../utils/distance';
import Modal from '../../components/common/Modal';
import Button from '../../components/common/Button';
import StarRating from '../../components/common/StarRating';
import FieldError from '../../components/common/FieldError';
import { validateDateRange, validateTextLength, getApiFieldErrors, getApiErrorMessage } from '../../utils/validation';
import {
  Heart,
  MapPin,
  CheckCircle,
  User,
  Phone,
  ChevronLeft,
  ChevronRight,
  AlertTriangle,
  Bed,
  Check,
} from 'lucide-react';

export const PropertyDetails = () => {
  const { id } = useParams();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { isFavorite, toggleFavorite } = useApp();
  const { user } = useAuth();

  const [property, setProperty] = useState(null);
  const [rooms, setRooms] = useState([]);
  const [availabilityLoading, setAvailabilityLoading] = useState(false);
  const [availabilityError, setAvailabilityError] = useState('');
  const [reviews, setReviews] = useState([]);
  const [loading, setLoading] = useState(true);
  const [activeImageIdx, setActiveImageIdx] = useState(0);

  // Booking Modal State
  const [bookingModalOpen, setBookingModalOpen] = useState(false);
  const [selectedRoom, setSelectedRoom] = useState(null);
  const [selectedBedId, setSelectedBedId] = useState(null);
  const [moveInDate, setMoveInDate] = useState(() => {
    const today = new Date();
    return `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}-${String(today.getDate()).padStart(2, '0')}`;
  });
  const [stayDurationMonths, setStayDurationMonths] = useState(6);
  const [specialNotes, setSpecialNotes] = useState('');
  const [preferredPaymentOption, setPreferredPaymentOption] = useState('ONLINE');
  const [bookingLoading, setBookingLoading] = useState(false);
  const [bookingErrors, setBookingErrors] = useState({});

  // Report Property Modal State
  const [reportModalOpen, setReportModalOpen] = useState(false);
  const [reportCategory, setReportCategory] = useState('Misleading Information');
  const [reportDescription, setReportDescription] = useState('');
  const [reportSuccess, setReportSuccess] = useState(false);
  const [reportErrors, setReportErrors] = useState({});

  useEffect(() => {
    const loadDetails = async () => {
      setLoading(true);
      try {
        const prop = await propertyService.getPropertyById(id);
        setProperty(prop);
        setRooms(prop.rooms || []);
        const revs = await reviewService.getReviews(id);
        setReviews(revs);
      } catch (err) {
        console.error(err);
      } finally {
        setLoading(false);
      }
    };
    loadDetails();
  }, [id]);

  useEffect(() => {
    if (!property?.id || !moveInDate || !stayDurationMonths) return undefined;
    let active = true;
    const refreshAvailability = () => {
      setAvailabilityLoading(true);
      setAvailabilityError('');
      roomService.getPropertyRooms(property.id, {
        moveInDate,
        stayDurationMonths,
      }).then((updatedRooms) => {
        if (!active) return;
        const availableRoom = updatedRooms.find(
          (room) => room.status === 'ACTIVE' && room.beds?.some((bed) => bed.available),
        );
        const availableBed = availableRoom?.beds.find((bed) => bed.available);
        setRooms(updatedRooms);
        setSelectedRoom(availableRoom || null);
        setSelectedBedId(availableBed?.id || null);
      }).catch((error) => {
        if (active) {
          console.error('Failed to refresh bed availability:', error);
          setAvailabilityError(error.message || 'Bed availability could not be loaded.');
        }
      }).finally(() => {
        if (active) setAvailabilityLoading(false);
      });
    };
    refreshAvailability();
    window.addEventListener('focus', refreshAvailability);
    return () => {
      active = false;
      window.removeEventListener('focus', refreshAvailability);
    };
  }, [property?.id, moveInDate, stayDurationMonths]);

  if (loading) {
    return (
      <div className="flex items-center justify-center min-h-[60vh]">
        <div className="text-center space-y-3">
          <div className="w-10 h-10 border-4 border-[#09251C] border-t-transparent rounded-full animate-spin mx-auto" />
          <p className="text-xs text-[#647168]">Loading property details...</p>
        </div>
      </div>
    );
  }

  if (!property) {
    return (
      <div className="text-center py-20 bg-white rounded-3xl border border-[#E8D8C5]">
        <h3 className="text-lg font-bold text-[#09251C]">Property Not Found</h3>
        <p className="text-xs text-[#647168] mt-1 mb-4">The property listing you requested does not exist or has been removed.</p>
        <Button variant="primary" size="sm" onClick={() => navigate('/student/find')}>
          Back to Search
        </Button>
      </div>
    );
  }

  const images = property.images && property.images.length > 0
    ? property.images
    : ['https://images.unsplash.com/photo-1555854877-bab0e564b8d5?auto=format&fit=crop&w=1200&q=80'];
  const hasCoordinates = Number.isFinite(property.latitude) && Number.isFinite(property.longitude);
  const searchLatitude = searchParams.get('latitude');
  const searchLongitude = searchParams.get('longitude');
  const hasSearchOrigin = Boolean(searchLatitude?.trim() && searchLongitude?.trim());
  const distanceKm = hasSearchOrigin
    ? calculateHaversineDistanceKm(
      Number(searchLatitude),
      Number(searchLongitude),
      property.latitude,
      property.longitude,
    )
    : property.searchDistanceKm != null
      ? Number(property.searchDistanceKm)
      : calculatePropertyCampusDistanceKm(property);
  const activeRooms = rooms.filter((room) => room.status === 'ACTIVE');
  const selectedBed = selectedRoom?.beds?.find((bed) => bed.id === selectedBedId);
  const studentGender = String(user?.gender || '').trim().toUpperCase();
  const propertyGender = String(property.genderCategory || '').trim().toUpperCase();
  const isMixedProperty = ['MIXED', 'ANY', 'ANY/MIXED'].includes(propertyGender);
  const genderCompatible = studentGender === 'MALE'
    ? isMixedProperty || ['MALE', 'BOYS', 'MALE/BOYS'].includes(propertyGender)
    : studentGender === 'FEMALE'
      ? isMixedProperty || ['FEMALE', 'GIRLS', 'FEMALE/GIRLS'].includes(propertyGender)
      : false;
  const propertyVerified = property.isVerified === true
    || String(property.verificationStatus || '').toUpperCase() === 'APPROVED';
  const propertyBookable = String(property.status || '').toUpperCase() === 'ACTIVE'
    && String(property.verificationStatus || '').toUpperCase() === 'APPROVED';
  const canRequestBooking = propertyBookable && genderCompatible
    && selectedRoom?.status === 'ACTIVE' && selectedBed?.available
    && !availabilityLoading && !availabilityError;
  const bookingRestrictionMessage = !studentGender
    ? 'Add your gender to your student profile before booking.'
    : !propertyGender
      ? "This boarding's accommodation preference is unavailable, so it cannot be booked."
      : !genderCompatible
        ? 'This boarding is not available for your gender.'
        : !propertyBookable
          ? 'This property is not currently bookable.'
          : availabilityError
            ? 'Bed availability could not be verified. Please try again.'
            : !availabilityLoading && !selectedBed
              ? 'No beds are available for the selected dates.'
              : null;
  const distanceLabel = Number.isFinite(distanceKm)
    ? `~${distanceKm.toFixed(2)} km (approx. straight-line)`
    : 'Distance unavailable';
  const mapUrl = hasCoordinates
    ? `https://www.openstreetmap.org/export/embed.html?bbox=${property.longitude - 0.008}%2C${property.latitude - 0.006}%2C${property.longitude + 0.008}%2C${property.latitude + 0.006}&layer=mapnik&marker=${property.latitude}%2C${property.longitude}`
    : null;

  const handleCreateBooking = async (e) => {
    e.preventDefault();
    if (!canRequestBooking) return;
    if (bookingLoading) return;
    setBookingErrors({});
    const dateError = validateDateRange({ moveInDate, durationMonths: stayDurationMonths });
    if (dateError) {
      setBookingErrors({ [dateError.field]: dateError.message });
      return;
    }
    if (specialNotes.length > 3000) {
      setBookingErrors({ specialNotes: 'Special notes must be no more than 3000 characters.' });
      return;
    }
    if (!['ONLINE', 'PHYSICAL'].includes(preferredPaymentOption)) {
      setBookingErrors({ paymentOption: 'Choose a supported payment preference.' });
      return;
    }
    setBookingLoading(true);

    try {
      const booking = await bookingService.createBookingRequest({
        propertyId: property.id,
        roomId: selectedRoom.id,
        bedId: selectedBedId,
        moveInDate,
        stayDurationMonths: Number(stayDurationMonths),
        paymentOption: preferredPaymentOption,
        specialNotes,
      });
      const checkout = await paymentService.createBookingHoldingFeeCheckout(booking.id);
      if (!checkout.checkoutUrl) {
        throw new Error('Stripe did not return a holding-fee checkout URL.');
      }
      window.location.assign(checkout.checkoutUrl);
    } catch (err) {
      const mapped = getApiFieldErrors(err);
      setBookingErrors(mapped);
      if (!Object.keys(mapped).length) {
        setBookingErrors({
          general: `${getApiErrorMessage(err, 'Failed to start the holding-fee checkout.')} If your booking was created, you can retry the Rs. 200 payment from My Bookings.`,
        });
      }
    } finally {
      setBookingLoading(false);
    }
  };

  const handleReportProperty = async (e) => {
    e.preventDefault();
    setReportErrors({});
    const descriptionError = validateTextLength(reportDescription, { required: true, min: 10, max: 5000, label: 'Report description' });
    if (descriptionError) { setReportErrors({ description: descriptionError }); return; }
    try {
      await complaintService.submitComplaint({
        category: reportCategory,
        targetName: property.name,
        targetId: property.id,
        title: `Report on ${property.name}: ${reportCategory}`,
        description: reportDescription,
      });
      setReportSuccess(true);
      setTimeout(() => {
        setReportModalOpen(false);
        setReportSuccess(false);
        setReportDescription('');
      }, 2000);
    } catch (err) {
      const mapped = getApiFieldErrors(err);
      setReportErrors(mapped);
      if (!Object.keys(mapped).length) setReportErrors({ general: getApiErrorMessage(err, 'Unable to report property.') });
    }
  };

  return (
    <div className="space-y-8 pb-16 max-w-6xl mx-auto">
      {/* Top Breadcrumb & Navigation */}
      <div className="flex items-center justify-between">
        <button
          type="button"
          onClick={() => navigate('/student/find')}
          className="text-xs font-bold text-[#09251C] hover:underline flex items-center gap-1.5 cursor-pointer"
        >
          <ChevronLeft className="w-4 h-4" /> Back to Boarding Discovery
        </button>

        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => toggleFavorite(property.id).catch((error) => window.alert(error.message))}
            className="px-3.5 py-1.5 rounded-xl border border-[#E8D8C5] bg-white text-xs font-bold flex items-center gap-2 hover:bg-gray-50 transition-colors shadow-2xs cursor-pointer"
          >
            <Heart
              className={`w-4 h-4 ${
                isFavorite(property.id) ? 'fill-rose-500 text-rose-500' : 'text-gray-500'
              }`}
            />
            <span>{isFavorite(property.id) ? 'Saved' : 'Save to Wishlist'}</span>
          </button>

          <button
            type="button"
            onClick={() => setReportModalOpen(true)}
            className="px-3 py-1.5 rounded-xl border border-gray-200 bg-white text-xs text-[#647168] hover:text-rose-600 transition-colors flex items-center gap-1 cursor-pointer"
          >
            <AlertTriangle className="w-3.5 h-3.5" /> Report Listing
          </button>
        </div>
      </div>

      {/* 1. Large Image Gallery */}
      <div className="space-y-3">
        <div className="relative h-[340px] sm:h-[460px] rounded-3xl overflow-hidden bg-gray-100 border border-[#E8D8C5] shadow-sm">
          <img
            src={images[activeImageIdx]}
            alt={property.name}
            className="w-full h-full object-cover transition-all duration-300"
          />

          {images.length > 1 && (
            <div className="absolute inset-0 flex items-center justify-between px-4 pointer-events-none">
              <button
                type="button"
                onClick={() => setActiveImageIdx((prev) => (prev - 1 + images.length) % images.length)}
                className="w-10 h-10 rounded-full bg-white/90 text-[#09251C] flex items-center justify-center hover:bg-white shadow-md pointer-events-auto cursor-pointer"
              >
                <ChevronLeft className="w-5 h-5" />
              </button>
              <button
                type="button"
                onClick={() => setActiveImageIdx((prev) => (prev + 1) % images.length)}
                className="w-10 h-10 rounded-full bg-white/90 text-[#09251C] flex items-center justify-center hover:bg-white shadow-md pointer-events-auto cursor-pointer"
              >
                <ChevronRight className="w-5 h-5" />
              </button>
            </div>
          )}

          <div className="absolute top-4 left-4 flex gap-2 flex-wrap">
            {propertyVerified && (
              <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-white/95 text-emerald-800 text-xs font-bold shadow-xs">
                <CheckCircle className="w-4 h-4 text-emerald-600" /> Utility Bill Verified
              </span>
            )}
            <span className="px-3 py-1 rounded-full bg-black/70 text-white text-xs font-semibold backdrop-blur-xs">
              {property.genderCategory}
            </span>
          </div>

          <div className="absolute bottom-4 right-4 px-3 py-1 rounded-full bg-black/60 text-white text-xs font-medium backdrop-blur-xs">
            Photo {activeImageIdx + 1} of {images.length}
          </div>
        </div>

        {/* Thumbnails row */}
        {images.length > 1 && (
          <div className="flex gap-2.5 overflow-x-auto pb-1">
            {images.map((img, idx) => (
              <button
                key={idx}
                type="button"
                onClick={() => setActiveImageIdx(idx)}
                className={`relative w-20 h-14 rounded-xl overflow-hidden shrink-0 border-2 transition-all cursor-pointer ${
                  activeImageIdx === idx ? 'border-[#09251C] scale-105' : 'border-transparent opacity-70 hover:opacity-100'
                }`}
              >
                <img src={img} alt={`Thumb ${idx}`} className="w-full h-full object-cover" />
              </button>
            ))}
          </div>
        )}
      </div>

      {/* 2. Main Details and Booking Sidebar Layout */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
        {/* Left 2 Cols: Description, Amenities, Rooms, Map, Reviews */}
        <div className="lg:col-span-2 space-y-8">
          {/* Header info */}
          <div className="bg-white rounded-3xl p-6 sm:p-8 border border-[#E8D8C5] shadow-xs space-y-4">
            <div className="flex items-center justify-between text-xs text-[#647168]">
              <span className="font-semibold text-[#09251C]">{property.nearestUniversity}</span>
              <div className="flex items-center gap-1.5">
                <StarRating rating={property.rating} />
                <span className="text-[#647168]">({reviews.length} reviews)</span>
              </div>
            </div>

            <h1 className="text-2xl sm:text-3xl font-extrabold text-[#09251C] leading-tight">
              {property.name}
            </h1>
            {property.propertyType && (
              <span className="inline-flex rounded-full border border-[#E8D8C5] bg-[#F8EADC] px-3 py-1 text-[11px] font-semibold text-[#647168]">
                {property.propertyType.replaceAll('_', ' ')}
              </span>
            )}

            <div className="flex items-center gap-2 text-xs text-[#647168]">
              <MapPin className="w-4 h-4 text-[#A55704] shrink-0" />
              <span>{property.address}</span>
            </div>
            {property.area && (
              <p className="text-xs font-semibold text-[#647168]">Area: {property.area}</p>
            )}

            <div className="pt-4 border-t border-gray-100">
              <h4 className="text-xs font-bold text-[#647168] uppercase tracking-wider mb-2">Description</h4>
              <p className="text-xs sm:text-sm text-[#09251C] leading-relaxed">
                {property.description}
              </p>
            </div>
          </div>

          {/* Property location */}
          <div className="bg-white rounded-3xl p-6 sm:p-8 border border-[#E8D8C5] shadow-xs space-y-4">
            <h3 className="text-base font-bold text-[#09251C] flex items-center gap-2">
              <MapPin className="w-4 h-4 text-[#A55704]" /> Property Location
            </h3>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div className="p-3.5 rounded-2xl bg-[#F8EADC] border border-[#E8D8C5] text-center">
                <div className="text-[10px] uppercase font-bold text-[#647168]">Listed Campus Distance</div>
                <div className="text-base font-extrabold text-[#09251C] mt-1">{distanceLabel}</div>
              </div>
              {availabilityLoading && (
                <p role="status" className="text-xs text-[#647168]">Checking bed availability for these dates...</p>
              )}
              {availabilityError && (
                <p role="alert" className="text-xs text-rose-700">{availabilityError}</p>
              )}
              <div className="p-3.5 rounded-2xl bg-[#F8EADC] border border-[#E8D8C5] text-center">
                <div className="text-[10px] uppercase font-bold text-[#647168]">Address</div>
                <div className="text-sm font-extrabold text-[#09251C] mt-1">{property.address}</div>
                {property.area && (
                  <div className="text-xs font-semibold text-[#647168] mt-1">Area: {property.area}</div>
                )}
              </div>
            </div>

            {mapUrl ? (
              <div className="space-y-2">
                <iframe
                  title={`Map showing ${property.name}`}
                  src={mapUrl}
                  loading="lazy"
                  referrerPolicy="no-referrer"
                  className="h-64 w-full rounded-2xl border border-[#E8D8C5]"
                />
                <p className="text-[11px] text-[#647168]">
                  Map pin shows the listed property coordinates. No walking or driving route distance is calculated.
                </p>
              </div>
            ) : (
              <p className="rounded-2xl bg-[#F8EADC] p-4 text-xs text-[#647168]">
                A map is unavailable because this listing has no coordinates.
              </p>
            )}
          </div>

          {/* Amenities checklist */}
          <div className="bg-white rounded-3xl p-6 sm:p-8 border border-[#E8D8C5] shadow-xs space-y-4">
            <h3 className="text-base font-bold text-[#09251C]">Facilities & Amenities</h3>
            <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
              {property.amenities &&
                property.amenities.map((item, idx) => (
                  <div
                    key={idx}
                    className="flex items-center gap-2 p-2.5 rounded-xl bg-[#F8EADC] border border-[#E8D8C5] text-xs font-medium text-[#09251C]"
                  >
                    <Check className="w-3.5 h-3.5 text-emerald-600 shrink-0" />
                    <span>{item}</span>
                  </div>
                ))}
            </div>
          </div>

          {/* Rooms and bed availability breakdown */}
          <div className="bg-white rounded-3xl p-6 sm:p-8 border border-[#E8D8C5] shadow-xs space-y-4">
            <h3 className="text-base font-bold text-[#09251C] flex items-center gap-2">
              <Bed className="w-4 h-4 text-[#A55704]" /> Available Rooms & Beds Breakdown
            </h3>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <label className="text-xs font-semibold text-[#09251C]">
                Move-in date
                <input
                  type="date"
                  min={new Date().toLocaleDateString('en-CA')}
                  value={moveInDate}
                  onChange={(event) => setMoveInDate(event.target.value)}
                  className="mt-1 w-full px-3 py-2 rounded-xl border border-[#E8D8C5]"
                />
              </label>
              <label className="text-xs font-semibold text-[#09251C]">
                Stay duration
                <select
                  value={stayDurationMonths}
                  onChange={(event) => setStayDurationMonths(Number(event.target.value))}
                  className="mt-1 w-full px-3 py-2 rounded-xl border border-[#E8D8C5]"
                >
                  <option value="3">3 months</option>
                  <option value="6">6 months</option>
                  <option value="12">12 months</option>
                </select>
              </label>
            </div>

            <div className="divide-y divide-gray-100 border border-[#E8D8C5] rounded-2xl overflow-hidden">
              {activeRooms.length > 0 ? (
                activeRooms.map((room) => (
                  <div
                    key={room.id}
                    className="p-4 space-y-3"
                  >
                    <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                      <div className="space-y-0.5">
                      <div className="flex items-center gap-2 text-xs">
                        <span className="font-bold text-[#09251C]">{room.roomNumber}</span>
                        <span className="text-[#647168]">({room.type})</span>
                        {room.hasAttachedBath && (
                          <span className="text-[10px] text-emerald-700 font-semibold bg-emerald-50 px-2 py-0.5 rounded-full">
                            Attach Bath
                          </span>
                        )}
                      </div>
                      <div className="text-[11px] text-[#647168]">
                        Total beds: {room.totalBeds} • {room.occupiedBeds} occupied •{' '}
                        <strong className="text-emerald-700">{room.availableBeds} available</strong>
                      </div>
                      </div>
                      <div className="text-right">
                        <span className="text-sm font-extrabold text-[#09251C]">
                          {Number.isFinite(Number(room.pricePerBed)) && Number(room.pricePerBed) > 0
                            ? `LKR ${Number(room.pricePerBed).toLocaleString()}`
                            : 'Price not available'}
                        </span>
                        <span className="text-[10px] text-[#647168] block">per bed / month</span>
                      </div>
                    </div>
                    <div className="space-y-2">
                      <div className="text-[11px] font-semibold text-[#647168]">
                        {getRoomDisplayName(room.roomNumber)} photos
                      </div>
                      <RoomPhotoGallery
                        images={room.images || []}
                        roomLabel={getRoomDisplayName(room.roomNumber)}
                      />
                    </div>
                    <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
                      {(room.beds || []).map((bed) => {
                        const selected = selectedBedId === bed.id;
                        return (
                          <button
                            key={bed.id}
                            type="button"
                            disabled={!bed.available}
                            onClick={() => {
                              setSelectedRoom(room);
                              setSelectedBedId(bed.id);
                            }}
                            className={`p-2.5 rounded-xl border text-xs font-semibold flex items-center justify-between gap-2 ${
                              selected
                                ? 'border-[#09251C] bg-[#F8EADC] text-[#09251C]'
                                : bed.available
                                  ? 'border-[#E8D8C5] text-[#09251C] hover:border-[#09251C]'
                                  : 'border-gray-200 bg-gray-50 text-gray-400 cursor-not-allowed'
                            }`}
                          >
                            <span>Bed {bed.number}</span>
                            <span className={bed.available ? 'text-emerald-700' : 'text-rose-600'}>
                              {bed.available ? (selected ? <Check className="w-4 h-4" /> : 'Available') : 'Unavailable'}
                            </span>
                          </button>
                        );
                      })}
                    </div>
                  </div>
                ))
              ) : (
                <p className="p-4 text-xs text-[#647168]">No active rooms are currently listed.</p>
              )}
            </div>
          </div>

          {/* Reviews section */}
          <div className="bg-white rounded-3xl p-6 sm:p-8 border border-[#E8D8C5] shadow-xs space-y-6">
            <div className="flex items-center justify-between">
              <div>
                <h3 className="text-base font-bold text-[#09251C]">
                  Student Reviews & Ratings ({reviews.length})
                </h3>
                <p className="text-xs text-[#647168]">Feedback from undergraduates with confirmed stays</p>
              </div>
              <div className="flex items-center gap-1.5">
                <span className="text-xl font-black text-[#09251C]">{property.rating || '5.0'}</span>
                <span className="text-xs text-[#647168]">/ 5</span>
              </div>
            </div>

            {reviews.length === 0 ? (
              <div className="text-center py-6 text-xs text-[#647168]">
                No student reviews yet for this listing.
              </div>
            ) : (
              <div className="space-y-4">
                {reviews.map((rev) => (
                  <div key={rev.id} className="p-4 rounded-2xl bg-[#F8EADC] border border-[#E8D8C5] space-y-2">
                    <div className="flex items-center justify-between">
                      <div className="flex items-center gap-2.5">
                        <img
                          src={rev.studentAvatar || 'https://images.unsplash.com/photo-1539571696357-5a69c17a67c6?auto=format&fit=crop&w=150&q=80'}
                          alt={rev.studentName}
                          className="w-8 h-8 rounded-full object-cover"
                        />
                        <div>
                          <div className="text-xs font-bold text-[#09251C] flex items-center gap-2">
                            {rev.studentName}
                            {rev.verifiedStay && (
                              <span className="text-[9px] font-bold text-emerald-800 bg-emerald-50 px-1.5 py-0.5 rounded-md border border-emerald-200">
                                Verified Stay
                              </span>
                            )}
                          </div>
                          <div className="text-[10px] text-[#647168]">
                            {new Date(rev.createdAt).toLocaleDateString()}
                          </div>
                        </div>
                      </div>

                      <StarRating rating={rev.rating} size="w-3.5 h-3.5" />
                    </div>

                    {rev.title && <h5 className="text-xs font-bold text-[#09251C]">{rev.title}</h5>}
                    <p className="text-xs text-[#647168] leading-relaxed">{rev.comment}</p>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>

        {/* Right 1 Col: Booking Card and Owner Info */}
        <div className="space-y-6">
          {/* Booking Request Box */}
          <div className="bg-white rounded-3xl p-6 border border-[#E8D8C5] shadow-lg sticky top-24 space-y-5">
            <div className="flex items-baseline justify-between pb-4 border-b border-gray-100">
              <div>
                <span className="text-2xl font-black text-[#09251C]">
                  {selectedRoom && Number.isFinite(Number(selectedRoom.pricePerBed))
                    && Number(selectedRoom.pricePerBed) > 0
                    ? `LKR ${Number(selectedRoom.pricePerBed).toLocaleString()}`
                    : 'Select an available room'}
                </span>
                {selectedRoom && (
                  <span className="text-xs text-[#647168] ml-1">/ bed / month</span>
                )}
              </div>
              <span className="text-[11px] font-bold text-emerald-700 bg-emerald-50 px-2.5 py-1 rounded-full">
                Zero Commission
              </span>
            </div>

            <div className="space-y-3 text-xs">
              <div className="p-3 rounded-xl bg-[#F8EADC] border border-[#E8D8C5] space-y-1">
                <span className="text-[10px] uppercase font-bold text-[#647168]">Selected Accommodation</span>
                <div className="font-bold text-[#09251C]">
                  {selectedRoom
                    ? `${selectedRoom.roomNumber} - ${selectedRoom.type}, Bed ${selectedBed?.number}`
                    : 'No available bed'}
                </div>
                <div className="text-[11px] text-[#647168]">Refundable Deposit: Rs. {Number(property.depositAmount || property.monthlyPrice).toLocaleString()}</div>
              </div>

              <div className="flex items-center justify-between text-xs text-[#647168]">
                <span>Category</span>
                <strong className="text-[#09251C]">{property.genderCategory}</strong>
              </div>
              <div className="flex items-center justify-between text-xs text-[#647168]">
                <span>Campus Distance</span>
                <strong className="text-[#09251C]">{distanceLabel}</strong>
              </div>
            </div>

            <Button
              variant="primary"
              size="lg"
              className="w-full font-bold shadow-md cursor-pointer"
              disabled={!canRequestBooking}
              onClick={() => canRequestBooking && setBookingModalOpen(true)}
            >
              Request Bed Booking
            </Button>

            {bookingRestrictionMessage ? (
              <p role="status" className="text-[11px] text-center text-amber-800">
                {bookingRestrictionMessage}
              </p>
            ) : (
              <p className="text-[11px] text-center text-[#647168]">
                You will not be charged now. The house owner will review and accept your request first.
              </p>
            )}

            {/* Owner Info Summary */}
            <div className="pt-4 border-t border-gray-100 space-y-3">
              <div className="text-xs font-bold text-[#647168] uppercase tracking-wider">House Owner</div>
              <div className="flex items-center gap-3">
                <div className="w-10 h-10 rounded-full bg-[#F8EADC] text-[#09251C] flex items-center justify-center font-bold">
                  <User className="w-5 h-5" />
                </div>
                <div>
                  <h4 className="text-xs font-bold text-[#09251C] flex items-center gap-1.5">
                    {property.ownerName}
                    <CheckCircle className="w-3.5 h-3.5 text-emerald-600" />
                  </h4>
                  <p className="text-[11px] text-[#647168] flex items-center gap-1 mt-0.5">
                    {property.ownerPhone && (
                      <span className="flex items-center gap-1">
                        <Phone className="w-3 h-3 text-[#A55704]" /> {property.ownerPhone}
                      </span>
                    )}
                  </p>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      {/* Booking Request Modal */}
      <Modal
        isOpen={bookingModalOpen}
        onClose={() => setBookingModalOpen(false)}
        title="Request Student Boarding"
        subtitle={`Submit your reservation request for ${property.name}`}
        maxWidth="max-w-lg"
      >
        <form onSubmit={handleCreateBooking} className="space-y-4">
            <div className="p-3 rounded-xl bg-[#F8EADC] border border-[#E8D8C5] text-xs space-y-1">
              <div className="flex justify-between font-bold text-[#09251C]">
                <span>{property.name}</span>
                <span>
                  LKR {selectedRoom ? Number(selectedRoom.pricePerBed).toLocaleString() : '—'} / bed / month
                </span>
              </div>
              <div className="text-[#647168]">
                Selected: {selectedRoom?.roomNumber} ({selectedRoom?.type}), Bed {selectedBed?.number}
              </div>
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-bold text-[#09251C] mb-1">
                  Expected Move-in Date *
                </label>
                <input
                  type="date"
                  required
                  min={(() => {
                    const today = new Date();
                    return `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}-${String(today.getDate()).padStart(2, '0')}`;
                  })()}
                  aria-invalid={Boolean(bookingErrors.moveInDate)}
                  aria-describedby={bookingErrors.moveInDate ? 'booking-move-in-error' : undefined}
                  value={moveInDate}
                  onChange={(e) => setMoveInDate(e.target.value)}
                  className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] focus:outline-none focus:ring-1 focus:ring-[#09251C]"
                />
                <FieldError id="booking-move-in-error" message={bookingErrors.moveInDate} />
              </div>

              <div>
                <label className="block text-xs font-bold text-[#09251C] mb-1">
                  Stay Duration (Months) *
                </label>
                <select
                  value={stayDurationMonths}
                  onChange={(e) => setStayDurationMonths(e.target.value)}
                  aria-invalid={Boolean(bookingErrors.stayDurationMonths)}
                  aria-describedby={bookingErrors.stayDurationMonths ? 'booking-duration-error' : undefined}
                  className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] focus:outline-none focus:ring-1 focus:ring-[#09251C] cursor-pointer"
                >
                  <option value="3">3 Months (Short Term)</option>
                  <option value="6">6 Months (One Semester)</option>
                  <option value="12">12 Months (Full Academic Year)</option>
                </select>
                <FieldError id="booking-duration-error" message={bookingErrors.stayDurationMonths} />
              </div>
            </div>

            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">
                Post-Visit Rental Payment Preference *
              </label>
              <div className="grid grid-cols-2 gap-2 text-xs">
                <label className={`p-2.5 rounded-xl border flex items-center gap-2 cursor-pointer transition-all ${
                  preferredPaymentOption === 'ONLINE' ? 'border-[#09251C] bg-[#F8EADC]/50 font-bold text-[#09251C]' : 'border-[#E8D8C5]'
                }`}>
                  <input
                    type="radio"
                    name="payOpt"
                    checked={preferredPaymentOption === 'ONLINE'}
                    onChange={() => setPreferredPaymentOption('ONLINE')}
                  />
                  <span>Online via Website (After Visit)</span>
                </label>
                <label className={`p-2.5 rounded-xl border flex items-center gap-2 cursor-pointer transition-all ${
                  preferredPaymentOption === 'PHYSICAL' ? 'border-[#09251C] bg-[#F8EADC]/50 font-bold text-[#09251C]' : 'border-[#E8D8C5]'
                }`}>
                  <input
                    type="radio"
                    name="payOpt"
                    checked={preferredPaymentOption === 'PHYSICAL'}
                    onChange={() => setPreferredPaymentOption('PHYSICAL')}
                  />
                  <span>Physical Cash to Owner</span>
                </label>
              </div>
            </div>

            {/* Holding Fee Notice */}
            <div className="p-3.5 rounded-xl bg-amber-50/80 border border-amber-200 text-amber-900 space-y-1">
              <div className="flex justify-between items-center font-bold text-xs">
                <span>Booking Holding Fee:</span>
                <span className="text-sm font-extrabold text-[#09251C]">Rs. 200.00</span>
              </div>
              <p className="text-[11px] text-amber-800">
                A non-refundable Rs. 200 reservation holding fee is charged now to protect owners against frivolous reservations. Once paid, your booking moves to <strong>Requested</strong> status and is dispatched directly to the house owner's dashboard.
              </p>
            </div>

            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">
                Special Requests or Notes for Owner
              </label>
              <textarea
                rows="3"
                maxLength={3000}
                aria-invalid={Boolean(bookingErrors.specialNotes)}
                aria-describedby={bookingErrors.specialNotes ? 'booking-notes-error' : undefined}
                value={specialNotes}
                onChange={(e) => setSpecialNotes(e.target.value)}
                placeholder="Mention your university department, quiet study hours, or vehicle parking needs..."
                className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] focus:outline-none focus:ring-1 focus:ring-[#09251C]"
              />
              <FieldError id="booking-notes-error" message={bookingErrors.specialNotes} />
            </div>
            <FieldError id="booking-general-error" message={bookingErrors.general} />

            <div className="flex justify-end gap-2 pt-2 border-t border-[#E8D8C5]">
              <Button
                variant="outline"
                size="md"
                onClick={() => setBookingModalOpen(false)}
                disabled={bookingLoading}
              >
                Cancel
              </Button>
              <Button
                type="submit"
                variant="primary"
                size="md"
                loading={bookingLoading}
              >
                Pay Rs. 200 & Dispatch Request
              </Button>
            </div>
        </form>
      </Modal>

      {/* Report Listing Modal */}
      <Modal
        isOpen={reportModalOpen}
        onClose={() => setReportModalOpen(false)}
        title="Report Boarding Listing"
        subtitle="Submit a formal complaint or report to university administrators"
        maxWidth="max-w-md"
      >
        {reportSuccess ? (
          <div className="text-center py-6 space-y-2">
            <CheckCircle className="w-10 h-10 text-emerald-600 mx-auto" />
            <h4 className="text-sm font-bold text-[#09251C]">Report Submitted</h4>
            <p className="text-xs text-[#647168]">Our compliance officers will review this listing within 24 hours.</p>
          </div>
        ) : (
          <form onSubmit={handleReportProperty} className="space-y-4">
            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">Issue Category *</label>
              <select
                value={reportCategory}
                onChange={(e) => setReportCategory(e.target.value)}
                className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] focus:ring-1 focus:ring-[#09251C]"
              >
                <option value="Misleading Information">Misleading Photos / Details</option>
                <option value="Price Discrepancy">Price / Deposit Discrepancy</option>
                <option value="Unsafe Premises">Safety or Security Concern</option>
                <option value="Inappropriate Owner Behavior">Inappropriate Owner Behavior</option>
              </select>
            </div>

            <div>
              <label className="block text-xs font-bold text-[#09251C] mb-1">Detailed Description *</label>
              <textarea
                required
                rows="4"
                value={reportDescription}
                onChange={(e) => setReportDescription(e.target.value)}
                placeholder="Describe what occurred or what was inaccurate..."
                className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] focus:ring-1 focus:ring-[#09251C]"
              />
            </div>

            <div className="flex justify-end gap-2 pt-2">
              <Button variant="outline" size="sm" onClick={() => setReportModalOpen(false)}>
                Cancel
              </Button>
              <Button type="submit" variant="danger" size="sm">
                Submit Report
              </Button>
            </div>
          </form>
        )}
      </Modal>
    </div>
  );
};

export default PropertyDetails;
