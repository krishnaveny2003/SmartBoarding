import React, { useState, useEffect } from 'react';
import { useAuth } from '../../context/AuthContext';
import propertyService from '../../services/propertyService';
import roomService from '../../services/roomService';
import Badge from '../../components/common/Badge';
import EmptyState from '../../components/common/EmptyState';
import RoomPhotoGallery from '../../components/common/RoomPhotoGallery';
import { getRoomDisplayName } from '../../utils/roomDisplayName';
import { BedDouble } from 'lucide-react';

const allowedRoomImageTypes = new Set(['image/jpeg', 'image/png', 'image/webp']);
const maximumRoomImageSize = 5 * 1024 * 1024;
const maximumRoomImageBatch = 5;

export const RoomsAvailability = () => {
  const { user } = useAuth();
  const [properties, setProperties] = useState([]);
  const [selectedPropId, setSelectedPropId] = useState('');
  const [loading, setLoading] = useState(true);
  const [roomPhotoAction, setRoomPhotoAction] = useState(null);
  const [roomPhotoProgress, setRoomPhotoProgress] = useState(0);
  const [roomPhotoMessages, setRoomPhotoMessages] = useState({});

  const loadData = async () => {
    setLoading(true);
    try {
      const ownerId = user?.id;
      const props = await propertyService.getProperties({ ownerId });
      const withRooms = await Promise.all(props.map(async (property) => ({
        ...property,
        rooms: await roomService.getPropertyRooms(property.id),
      })));
      setProperties(withRooms);
      if (props.length > 0 && !selectedPropId) {
        setSelectedPropId(props[0].id);
      }
    } catch (error) {
      alert(error.message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, [user]);

  const activeProperty = properties.find((p) => p.id === selectedPropId);

  const handleToggleRoomStatus = async (room) => {
    try {
      const updatedRoom = room.status === 'ACTIVE'
        ? await roomService.deactivateManagedRoom(room.id)
        : await roomService.activateManagedRoom(room.id);
      setProperties((current) => current.map((property) => property.id === activeProperty?.id
        ? { ...property, rooms: property.rooms.map((item) => item.id === room.id ? updatedRoom : item) }
        : property));
    } catch (error) {
      alert(error.message);
    }
  };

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
    if (files.some((file) => (
      !allowedRoomImageTypes.has(file.type) || file.size === 0 || file.size > maximumRoomImageSize
    ))) {
      setRoomPhotoMessage(room.id, 'Use non-empty JPEG, PNG, or WebP images no larger than 5 MB each.');
      return;
    }

    setRoomPhotoMessage(room.id, '');
    setRoomPhotoProgress(0);
    setRoomPhotoAction({ roomId: room.id, type: 'upload' });
    try {
      await roomService.uploadRoomImages(room.id, files, setRoomPhotoProgress);
      setRoomPhotoMessage(room.id, `${files.length} photo${files.length === 1 ? '' : 's'} uploaded.`);
      await loadData();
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
      await loadData();
    } catch (deleteError) {
      setRoomPhotoMessage(room.id, deleteError.message || 'Unable to delete the room photo.');
    } finally {
      setRoomPhotoAction(null);
    }
  };

  return (
    <div className="space-y-6 pb-16">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-[#09251C] tracking-tight">
            Rooms & Bed Availability Manager
          </h1>
          <p className="text-xs text-[#647168] mt-0.5">
            Occupancy is derived from pending and approved bookings; edit room inventory in your property listing.
          </p>
        </div>

        {properties.length > 1 && (
          <div className="flex items-center gap-2">
            <span className="text-xs text-[#647168] font-medium">Select Property:</span>
            <select
              value={selectedPropId}
              onChange={(e) => setSelectedPropId(e.target.value)}
              className="text-xs font-bold text-[#09251C] bg-white border border-[#E8D8C5] rounded-xl px-3 py-2 shadow-2xs cursor-pointer"
            >
              {properties.map((p) => (
                <option key={p.id} value={p.id}>
                  {p.name}
                </option>
              ))}
            </select>
          </div>
        )}
      </div>

      {loading ? (
        <div className="py-20 text-center text-xs text-[#647168]">Loading room inventory...</div>
      ) : !activeProperty ? (
        <EmptyState
          icon={BedDouble}
          title="No properties available"
          description="You have not created any property listings yet."
        />
      ) : (
        <div className="space-y-6">
          {/* Active Property Banner */}
          <div className="bg-white rounded-3xl p-6 border border-[#E8D8C5] shadow-xs flex flex-col sm:flex-row sm:items-center justify-between gap-4">
            <div>
              <div className="text-[10px] uppercase font-bold text-[#647168]">Managing Inventory for</div>
              <h2 className="text-lg font-bold text-[#09251C]">{activeProperty.name}</h2>
              <p className="text-xs text-[#647168]">{activeProperty.address}</p>
            </div>

            <div className="flex items-center gap-4 text-center">
              <div className="px-4 py-2 bg-[#F8EADC] rounded-2xl border border-[#E8D8C5]">
                <div className="text-[10px] text-[#647168]">Total Rooms</div>
                <div className="text-base font-extrabold text-[#09251C]">
                  {activeProperty.rooms?.length || 0}
                </div>
              </div>
              <div className="px-4 py-2 bg-[#F8EADC] rounded-2xl border border-[#E8D8C5]">
                <div className="text-[10px] text-[#647168]">Total Beds</div>
                <div className="text-base font-extrabold text-[#09251C]">
                  {activeProperty.rooms?.reduce((acc, r) => acc + r.totalBeds, 0) || 0}
                </div>
              </div>
              <div className="px-4 py-2 bg-emerald-50 rounded-2xl border border-emerald-200">
                <div className="text-[10px] text-emerald-800">Open Beds</div>
                <div className="text-base font-extrabold text-emerald-800">
                  {activeProperty.rooms?.reduce((acc, r) => acc + r.availableBeds, 0) || 0}
                </div>
              </div>
            </div>
          </div>

          {/* Rooms Grid / Table */}
          <div className="bg-white rounded-3xl border border-[#E8D8C5] shadow-xs overflow-hidden">
            <table className="w-full text-left text-xs border-collapse">
              <thead>
                <tr className="border-b border-[#E8D8C5] text-[#647168] font-bold uppercase text-[10px] tracking-wider bg-[#F8EADC]">
                  <th className="py-4 px-6">Room Identifier</th>
                  <th className="py-4 px-6">Room Type</th>
                  <th className="py-4 px-6">Total Beds</th>
                  <th className="py-4 px-6">Occupied</th>
                  <th className="py-4 px-6">Available</th>
                  <th className="py-4 px-6">Monthly Rate</th>
                  <th className="py-4 px-6 text-center">Room Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {activeProperty.rooms?.map((room) => {
                  const isFull = room.availableBeds === 0;
                  return (
                    <tr key={room.id} className="hover:bg-gray-50/50">
                      <td className="py-4 px-6">
                        <div className="font-bold text-[#09251C] text-sm">{room.roomNumber}</div>
                        {room.hasAttachedBath && (
                          <span className="text-[10px] font-semibold text-emerald-700">Attach Bath</span>
                        )}
                      </td>
                      <td className="py-4 px-6 font-medium text-[#09251C]">{room.type}</td>
                      <td className="py-4 px-6 font-bold">{room.totalBeds} beds</td>
                      <td className="py-4 px-6 font-semibold text-[#647168]">{room.occupiedBeds} beds</td>
                      <td className="py-4 px-6">
                        <span
                          className={`font-bold px-2 py-0.5 rounded-full text-[11px] ${
                            isFull
                              ? 'bg-rose-50 text-rose-700 border border-rose-200'
                              : 'bg-emerald-50 text-emerald-700 border border-emerald-200'
                          }`}
                        >
                          {room.availableBeds} {room.availableBeds === 1 ? 'bed' : 'beds'} open
                        </span>
                      </td>
                      <td className="py-4 px-6 font-extrabold text-[#09251C]">
                        Rs. {Number(room.pricePerBed).toLocaleString()}
                        <span className="text-[10px] font-normal text-[#647168] block">per bed/mo</span>
                      </td>
                      <td className="py-4 px-6 text-center">
                        <div className="flex items-center justify-center gap-2">
                          <Badge status={room.status} />
                          <button
                            type="button"
                            onClick={() => handleToggleRoomStatus(room)}
                            className="text-[10px] font-semibold text-[#09251C] underline"
                          >
                            {room.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                          </button>
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>

          <div className="space-y-3">
            <h3 className="text-sm font-bold text-[#09251C]">Room photos</h3>
            {activeProperty.rooms?.map((room) => (
              <section key={room.id} className="rounded-2xl border border-[#E8D8C5] bg-white p-4">
                <div className="flex flex-wrap items-center justify-between gap-3">
                  <div className="text-sm font-bold text-[#09251C]">
                    {getRoomDisplayName(room.roomNumber)} – {room.type}
                  </div>
                  <label className={`cursor-pointer rounded-lg border border-[#E8D8C5] px-3 py-1.5 text-xs font-semibold text-[#09251C] ${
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
                  <div className="mt-3 flex items-center gap-2">
                    <div className="h-1.5 flex-1 overflow-hidden rounded-full bg-gray-200">
                      <div
                        className="h-full bg-[#09251C] transition-all"
                        style={{ width: `${roomPhotoProgress}%` }}
                      />
                    </div>
                    <span className="text-[10px] text-[#647168]">{roomPhotoProgress}%</span>
                  </div>
                )}
                <div className="mt-3">
                  <RoomPhotoGallery
                    images={room.images || []}
                    roomLabel={getRoomDisplayName(room.roomNumber)}
                    onDeleteImage={(image) => { void handleDeleteRoomPhoto(room, image); }}
                    deletingImageId={roomPhotoAction?.roomId === room.id
                      ? roomPhotoAction.imageId || 'busy'
                      : null}
                  />
                </div>
                {roomPhotoMessages[room.id] && (
                  <p
                    className={`mt-2 text-[11px] ${
                      roomPhotoMessages[room.id].includes('uploaded')
                      || roomPhotoMessages[room.id].includes('deleted')
                        ? 'text-emerald-700'
                        : 'text-rose-700'
                    }`}
                    aria-live="polite"
                  >
                    {roomPhotoMessages[room.id]}
                  </p>
                )}
                <p className="mt-2 text-[10px] text-[#647168]">
                  JPEG, PNG, or WebP · up to 5 MB each · up to 5 per upload
                </p>
              </section>
            ))}
          </div>
        </div>
      )}
    </div>
  );
};

export default RoomsAvailability;
