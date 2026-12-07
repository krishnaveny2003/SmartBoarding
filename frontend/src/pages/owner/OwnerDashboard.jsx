import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import ownerDashboardService from '../../services/ownerDashboardService';
import reviewService from '../../services/reviewService';
import roomService from '../../services/roomService';
import MetricCard from '../../components/cards/MetricCard';
import Badge from '../../components/common/Badge';
import Button from '../../components/common/Button';
import RoomPhotoGallery from '../../components/common/RoomPhotoGallery';
import StarRating from '../../components/common/StarRating';
import { formatAvailableBedPriceRange } from '../../utils/propertyPricing';
import { getRoomDisplayName } from '../../utils/roomDisplayName';
import {
  Activity,
  AlertCircle,
  BedDouble,
  Building,
  Clock,
  Plus,
  ShieldCheck,
} from 'lucide-react';

const verificationLabels = {
  PENDING: 'Pending',
  APPROVED: 'Approved',
  REJECTED: 'Rejected',
  UNKNOWN: 'Unknown',
};

const activityLabels = {
  CREATED: 'Property created',
  UPDATED: 'Property updated',
};
const allowedRoomImageTypes = new Set(['image/jpeg', 'image/png', 'image/webp']);
const maximumRoomImageSize = 5 * 1024 * 1024;
const maximumRoomImageBatch = 5;

export const OwnerDashboard = () => {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [dashboard, setDashboard] = useState(null);
  const [reviews, setReviews] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [roomPhotoAction, setRoomPhotoAction] = useState(null);
  const [roomPhotoProgress, setRoomPhotoProgress] = useState(0);
  const [roomPhotoMessages, setRoomPhotoMessages] = useState({});

  const loadDashboard = async () => {
    setLoading(true);
    setError('');
    try {
      const [nextDashboard, nextReviews] = await Promise.all([
        ownerDashboardService.getDashboard(),
        reviewService.getOwnerReviews(),
      ]);
      setDashboard(nextDashboard);
      setReviews(nextReviews);
    } catch (loadError) {
      setError(loadError.message || 'Unable to load the owner dashboard.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    const refreshOnFocus = () => { void loadDashboard(); };
    void loadDashboard();
    const refreshInterval = window.setInterval(refreshOnFocus, 30000);
    window.addEventListener('focus', refreshOnFocus);
    return () => {
      window.clearInterval(refreshInterval);
      window.removeEventListener('focus', refreshOnFocus);
    };
  }, [user]);

  if (loading) {
    return <div className="py-20 text-center text-xs text-[#647168]">Loading owner dashboard...</div>;
  }

  if (error || !dashboard) {
    return (
      <div className="rounded-2xl border border-rose-200 bg-rose-50 p-6 text-sm text-rose-800">
        <p>{error || 'Owner dashboard data is unavailable.'}</p>
        <Button variant="outline" size="sm" className="mt-4" onClick={loadDashboard}>Retry</Button>
      </div>
    );
  }

  const verificationStatus = dashboard.ownerVerificationStatus || 'UNKNOWN';
  const verificationLabel = verificationLabels[verificationStatus] || verificationStatus;
  const occupancyRate = dashboard.totalBeds > 0
    ? Math.round((dashboard.occupiedBeds / dashboard.totalBeds) * 100)
    : 0;
  const pendingVerification = dashboard.propertyVerificationTracked
    ? dashboard.pendingPropertyVerification
    : 'Not tracked';
  const properties = dashboard.properties || [];
  const registrationProperty = dashboard.registrationProperty || properties[0] || null;
  const propertyNames = new Map(properties.map((property) => [property.id, property.name]));

  const setRoomPhotoMessage = (roomId, message) => {
    setRoomPhotoMessages((current) => ({ ...current, [roomId]: message }));
  };

  const handleUploadRoomPhotos = async (room, event) => {
    const files = Array.from(event.target.files || []);
    event.target.value = '';
    if (files.length === 0) return;
    if (files.length > maximumRoomImageBatch) {
      setRoomPhotoMessage(room.id, `Upload no more than ${maximumRoomImageBatch} photos at a time.`);
      return;
    }
    const invalidFile = files.find((file) => (
      !allowedRoomImageTypes.has(file.type) || file.size === 0 || file.size > maximumRoomImageSize
    ));
    if (invalidFile) {
      setRoomPhotoMessage(room.id, 'Use non-empty JPEG, PNG, or WebP images no larger than 5 MB each.');
      return;
    }

    setRoomPhotoMessage(room.id, '');
    setRoomPhotoProgress(0);
    setRoomPhotoAction({ roomId: room.id, type: 'upload' });
    try {
      await roomService.uploadRoomImages(room.id, files, setRoomPhotoProgress);
      setRoomPhotoMessage(room.id, `${files.length} photo${files.length === 1 ? '' : 's'} uploaded.`);
      await loadDashboard();
    } catch (uploadError) {
      setRoomPhotoMessage(room.id, uploadError.message || 'Unable to upload room photos.');
    } finally {
      setRoomPhotoAction(null);
    }
  };

  const handleDeleteRoomPhoto = async (room, image) => {
    if (!window.confirm('Delete this room photo?')) return;
    setRoomPhotoMessage(room.id, '');
    setRoomPhotoAction({ roomId: room.id, type: 'delete', imageId: image.imageId });
    try {
      await roomService.deleteRoomImage(room.id, image.imageId);
      setRoomPhotoMessage(room.id, 'Room photo deleted.');
      await loadDashboard();
    } catch (deleteError) {
      setRoomPhotoMessage(room.id, deleteError.message || 'Unable to delete the room photo.');
    } finally {
      setRoomPhotoAction(null);
    }
  };

  return (
    <div className="space-y-7 pb-16">
      <div className="bg-[#09251C] text-white rounded-3xl p-6 sm:p-8 flex flex-col md:flex-row md:items-center justify-between gap-5">
        <div>
          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-white/10 text-[#A55704] text-xs font-bold">
            <ShieldCheck className="w-3.5 h-3.5" /> Owner Portal
          </div>
          <h1 className="mt-3 text-2xl sm:text-3xl font-extrabold">
            Welcome{user?.fullName ? `, ${user.fullName}` : ''}
          </h1>
          <p className="mt-2 text-sm text-[#F8EADC]/85">
            Review your properties, room capacity, and verification status.
          </p>
        </div>
        <div className="flex items-center gap-3">
          <Button variant="accent" size="md" icon={Plus} onClick={() => navigate('/owner/properties')}>
            Add Property
          </Button>
          <Button variant="outline" size="md" onClick={() => navigate('/owner/verification')}>
            Verification: {verificationLabel}
          </Button>
        </div>
      </div>

      {verificationStatus !== 'APPROVED' && (
        <div className={`p-4 rounded-2xl border text-xs flex items-center gap-3 ${
          verificationStatus === 'REJECTED'
            ? 'bg-rose-50 border-rose-200 text-rose-900'
            : 'bg-amber-50 border-amber-200 text-amber-900'
        }`}>
          {verificationStatus === 'REJECTED'
            ? <AlertCircle className="w-5 h-5 shrink-0" />
            : <Clock className="w-5 h-5 shrink-0" />}
          <span>
            Owner verification status: <strong>{verificationLabel}</strong>.
            {' '}Property-level verification is not currently tracked separately.
          </span>
        </div>
      )}

      <section className="bg-white rounded-3xl p-6 border border-[#E8D8C5] space-y-4">
        <div className="flex items-start justify-between gap-4">
          <div>
            <h2 className="text-base font-bold text-[#09251C]">Property from owner registration</h2>
            <p className="text-xs text-[#647168]">Registration details are read-only and loaded from your property record</p>
          </div>
        </div>

        {registrationProperty ? (
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-sm">
            <div>
              <div className="text-[10px] uppercase font-bold text-[#647168]">Property name</div>
              <div className="mt-1 font-semibold text-[#09251C]">{registrationProperty.name}</div>
            </div>
            <div>
              <div className="text-[10px] uppercase font-bold text-[#647168]">Property type</div>
              <div className="mt-1 font-semibold text-[#09251C]">
                {registrationProperty.propertyType?.replaceAll('_', ' ') || 'Not specified'}
              </div>
            </div>
            <div>
              <div className="text-[10px] uppercase font-bold text-[#647168]">Accommodation</div>
              <div className="mt-1 font-semibold text-[#09251C]">
                {registrationProperty.genderCategory || 'Not specified'}
              </div>
            </div>
            <div>
              <div className="text-[10px] uppercase font-bold text-[#647168]">Property address</div>
              <div className="mt-1 font-semibold text-[#09251C]">{registrationProperty.address}</div>
            </div>
            <div>
              <div className="text-[10px] uppercase font-bold text-[#647168]">Area</div>
              <div className="mt-1 font-semibold text-[#09251C]">{registrationProperty.area || 'Not specified'}</div>
            </div>
            <div>
              <div className="text-[10px] uppercase font-bold text-[#647168]">City / area</div>
              <div className="mt-1 font-semibold text-[#09251C]">{registrationProperty.city || 'Not specified'}</div>
            </div>
            <div>
              <div className="text-[10px] uppercase font-bold text-[#647168]">Nearest university</div>
              <div className="mt-1 font-semibold text-[#09251C]">
                {registrationProperty.nearestUniversity || 'Not specified'}
              </div>
            </div>
            <div>
              <div className="text-[10px] uppercase font-bold text-[#647168]">Price per bed</div>
              <div className="mt-1 font-semibold text-[#09251C]">
                {formatAvailableBedPriceRange(registrationProperty)}
              </div>
            </div>
            <div>
              <div className="text-[10px] uppercase font-bold text-[#647168]">Refundable deposit</div>
              <div className="mt-1 font-semibold text-[#09251C]">
                {registrationProperty.depositAmount == null
                  ? 'Not specified'
                  : `LKR ${Number(registrationProperty.depositAmount).toLocaleString()}`}
              </div>
            </div>
            <div className="sm:col-span-2">
              <div className="text-[10px] uppercase font-bold text-[#647168]">Description</div>
              <div className="mt-1 whitespace-pre-wrap font-semibold text-[#09251C]">
                {registrationProperty.description || 'Not specified'}
              </div>
            </div>
            <div className="sm:col-span-2">
              <div className="text-[10px] uppercase font-bold text-[#647168]">Facilities</div>
              <div className="mt-1 font-semibold text-[#09251C]">
                {registrationProperty.amenities?.length
                  ? registrationProperty.amenities.join(', ')
                  : 'No facilities selected'}
              </div>
            </div>
            {registrationProperty.distanceDisplay && (
              <div className="sm:col-span-2">
                <div className="text-[10px] uppercase font-bold text-[#647168]">Location note</div>
                <div className="mt-1 font-semibold text-[#09251C]">{registrationProperty.distanceDisplay}</div>
              </div>
            )}
            {Number.isFinite(registrationProperty.latitude)
              && Number.isFinite(registrationProperty.longitude) && (
                <div className="sm:col-span-2">
                  <a
                    href={`https://www.openstreetmap.org/?mlat=${registrationProperty.latitude}&mlon=${registrationProperty.longitude}#map=16/${registrationProperty.latitude}/${registrationProperty.longitude}`}
                    target="_blank"
                    rel="noreferrer"
                    className="text-xs font-semibold text-[#09251C] hover:underline"
                  >
                    View registered location on OpenStreetMap
                  </a>
                </div>
            )}
          </div>
        ) : (
          <p className="text-xs text-[#647168]">
            No property details are associated with this owner account.
          </p>
        )}
      </section>

      <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
        <MetricCard title="Total Properties" value={dashboard.totalProperties} icon={Building} color="green" />
        <MetricCard title="Active Properties" value={dashboard.activeProperties} icon={Building} color="blue" />
        <MetricCard title="Inactive Properties" value={dashboard.inactiveProperties} icon={Building} color="gold" />
        <MetricCard
          title="Pending Property Verification"
          value={pendingVerification}
          subtitle={dashboard.propertyVerificationTracked ? 'Awaiting review' : 'No property-level review field exists'}
          icon={ShieldCheck}
          color="purple"
        />
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
        <MetricCard title="Total Rooms" value={dashboard.totalRooms} icon={Building} color="green" />
        <MetricCard title="Total Beds" value={dashboard.totalBeds} icon={BedDouble} color="blue" />
        <MetricCard title="Occupied Beds" value={dashboard.occupiedBeds} icon={BedDouble} color="gold" />
        <MetricCard title="Available Beds" value={dashboard.availableBeds} icon={BedDouble} color="purple" />
      </div>

      <section className="bg-white rounded-3xl p-6 border border-[#E8D8C5] space-y-4">
        <div>
          <h2 className="text-base font-bold text-[#09251C]">Your Property Inventory</h2>
          <p className="text-xs text-[#647168]">Property details and room-level bed availability</p>
        </div>
        {properties.length === 0 ? (
          <div className="py-5 text-center text-xs text-[#647168]">
            No property has been listed yet.
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {properties.map((property) => {
              const rooms = property.rooms || [];
              const totalBeds = rooms.reduce((sum, room) => sum + Number(room.totalBeds || 0), 0);
              const availableBeds = rooms.reduce((sum, room) => sum + Number(room.availableBeds || 0), 0);
              return (
                <article key={property.id} className="rounded-2xl border border-[#E8D8C5] p-4">
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <h3 className="font-bold text-sm text-[#09251C]">{property.name}</h3>
                      <p className="mt-1 text-xs text-[#647168]">
                        {property.propertyType?.replaceAll('_', ' ') || 'Boarding House'} · {property.city}
                      </p>
                      <p className="mt-1 text-xs text-[#647168]">{property.address}</p>
                    </div>
                    <Badge status={property.status} />
                  </div>
                  <div className="mt-4 grid grid-cols-3 gap-2 text-center">
                    <div className="rounded-xl bg-[#F8EADC] p-2">
                      <div className="font-bold text-[#09251C]">{rooms.length}</div>
                      <div className="text-[10px] text-[#647168]">Rooms</div>
                    </div>
                    <div className="rounded-xl bg-[#F8EADC] p-2">
                      <div className="font-bold text-[#09251C]">{totalBeds}</div>
                      <div className="text-[10px] text-[#647168]">Total beds</div>
                    </div>
                    <div className="rounded-xl bg-[#F8EADC] p-2">
                      <div className="font-bold text-[#09251C]">{availableBeds}</div>
                      <div className="text-[10px] text-[#647168]">Available</div>
                    </div>
                  </div>
                  <div className="mt-3 flex justify-between text-xs">
                    <span className="text-[#647168]">Price / bed</span>
                    <strong className="text-[#09251C]">
                      {formatAvailableBedPriceRange(property)}
                    </strong>
                  </div>
                  {rooms.length > 0 && (
                    <div className="mt-4 space-y-3 border-t border-[#E8D8C5] pt-3">
                      {rooms.map((room) => (
                        <div key={room.id}>
                          <div className="text-xs font-bold text-[#09251C]">
                            {getRoomDisplayName(room.roomNumber)} – {room.type}
                          </div>
                          <div className="mt-2 space-y-2">
                            <div className="flex items-center justify-between gap-3">
                              <span className="text-[11px] font-semibold text-[#647168]">Room photos</span>
                              <label className={`cursor-pointer rounded-lg border border-[#E8D8C5] px-2.5 py-1 text-[11px] font-semibold text-[#09251C] ${
                                roomPhotoAction ? 'cursor-not-allowed opacity-50' : 'hover:bg-[#F8EADC]'
                              }`}>
                                {roomPhotoAction?.roomId === room.id && roomPhotoAction.type === 'upload'
                                  ? 'Uploading...'
                                  : 'Upload photos'}
                                <input
                                  type="file"
                                  multiple
                                  accept="image/jpeg,image/png,image/webp"
                                  disabled={Boolean(roomPhotoAction)}
                                  onChange={(event) => { void handleUploadRoomPhotos(room, event); }}
                                  className="hidden"
                                />
                              </label>
                            </div>
                            {roomPhotoAction?.roomId === room.id && roomPhotoAction.type === 'upload' && (
                              <div className="flex items-center gap-2">
                                <div className="h-1.5 flex-1 overflow-hidden rounded-full bg-gray-200">
                                  <div
                                    className="h-full bg-[#09251C] transition-all"
                                    style={{ width: `${roomPhotoProgress}%` }}
                                  />
                                </div>
                                <span className="text-[10px] text-[#647168]">{roomPhotoProgress}%</span>
                              </div>
                            )}
                            <RoomPhotoGallery
                              images={room.images || []}
                              roomLabel={getRoomDisplayName(room.roomNumber)}
                              onDeleteImage={(image) => { void handleDeleteRoomPhoto(room, image); }}
                              deletingImageId={roomPhotoAction?.roomId === room.id
                                ? roomPhotoAction.imageId || 'busy'
                                : null}
                            />
                            <p className={`text-[11px] ${
                              roomPhotoMessages[room.id]?.includes('uploaded')
                              || roomPhotoMessages[room.id]?.includes('deleted')
                                ? 'text-emerald-700'
                                : 'text-rose-700'
                            }`} aria-live="polite">
                              {roomPhotoMessages[room.id]}
                            </p>
                            <p className="text-[10px] text-[#647168]">
                              JPEG, PNG, or WebP · up to 5 MB each · up to 5 per upload
                            </p>
                          </div>
                          <div className="mt-2 grid grid-cols-1 sm:grid-cols-2 gap-2">
                            {(room.beds || []).map((bed) => (
                              <div
                                key={bed.id}
                                className={`flex items-center justify-between rounded-lg border px-3 py-2 text-xs ${
                                  bed.available
                                    ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
                                    : 'border-rose-200 bg-rose-50 text-rose-700'
                                }`}
                              >
                                <span>Bed {bed.number}</span>
                                <span className="font-semibold">
                                  {bed.available ? 'Available' : 'Unavailable'}
                                </span>
                              </div>
                            ))}
                          </div>
                        </div>
                      ))}
                    </div>
                  )}
                </article>
              );
            })}
          </div>
        )}
      </section>

      <section className="bg-white rounded-3xl p-6 border border-[#E8D8C5] space-y-4">
        <div>
          <h2 className="text-base font-bold text-[#09251C]">Reviews for Your Properties</h2>
          <p className="text-xs text-[#647168]">Student reviews are read-only</p>
        </div>
        {reviews.length === 0 ? (
          <p className="py-4 text-center text-xs text-[#647168]">No reviews have been submitted for your properties.</p>
        ) : (
          <div className="space-y-3">
            {reviews.map((review) => (
              <article key={review.id} className="rounded-2xl border border-[#E8D8C5] p-4">
                <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2">
                  <div>
                    <h3 className="text-sm font-bold text-[#09251C]">
                      {propertyNames.get(review.propertyId) || 'Your property'}
                    </h3>
                    <p className="text-xs text-[#647168]">{review.studentName}</p>
                  </div>
                  <StarRating rating={review.rating} />
                </div>
                {review.title && <p className="mt-3 text-xs font-bold text-[#09251C]">{review.title}</p>}
                <p className="mt-1 text-xs leading-relaxed text-[#647168]">{review.comment}</p>
              </article>
            ))}
          </div>
        )}
      </section>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <section className="lg:col-span-1 bg-white rounded-3xl p-6 border border-[#E8D8C5] space-y-4">
          <div>
            <h2 className="text-base font-bold text-[#09251C]">Bed Inventory</h2>
            <p className="text-xs text-[#647168]">Occupancy from pending and approved bookings</p>
          </div>
          <div className="text-sm text-[#647168]">
            Occupancy rate <strong className="float-right text-[#09251C]">{occupancyRate}%</strong>
          </div>
          <div className="w-full bg-gray-200 rounded-full h-2.5 overflow-hidden">
            <div className="bg-[#09251C] h-full rounded-full" style={{ width: `${occupancyRate}%` }} />
          </div>
          <Button variant="outline" size="sm" className="w-full" onClick={() => navigate('/owner/rooms')}>
            Manage Rooms
          </Button>
        </section>

        <section className="lg:col-span-2 bg-white rounded-3xl p-6 border border-[#E8D8C5] space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="text-base font-bold text-[#09251C]">Recent Property Activity</h2>
              <p className="text-xs text-[#647168]">Based on property creation and update timestamps</p>
            </div>
            <Activity className="w-5 h-5 text-[#A55704]" />
          </div>
          {dashboard.recentPropertyActivities.length === 0 ? (
            <p className="py-6 text-center text-xs text-[#647168]">No property activity yet.</p>
          ) : (
            <div className="divide-y divide-gray-100">
              {dashboard.recentPropertyActivities.map((activity) => (
                <div key={`${activity.propertyId}-${activity.occurredAt}`} className="py-3 flex items-center justify-between gap-4">
                  <div>
                    <p className="text-sm font-semibold text-[#09251C]">
                      {activityLabels[activity.activityType] || 'Property updated'}: {activity.propertyName}
                    </p>
                    <p className="mt-1 text-xs text-[#647168]">
                      {activity.occurredAt ? new Date(activity.occurredAt).toLocaleString() : 'Time unavailable'}
                    </p>
                  </div>
                  <Badge status={activity.propertyStatus} />
                </div>
              ))}
            </div>
          )}
        </section>
      </div>
    </div>
  );
};

export default OwnerDashboard;
