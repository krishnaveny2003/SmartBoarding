import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import propertyService from '../../services/propertyService';
import propertyImageService from '../../services/propertyImageService';
import roomService from '../../services/roomService';
import ownerDashboardService from '../../services/ownerDashboardService';
import facilityService from '../../services/facilityService';
import { formatAvailableBedPriceRange } from '../../utils/propertyPricing';
import Badge from '../../components/common/Badge';
import Button from '../../components/common/Button';
import Modal from '../../components/common/Modal';
import ConfirmDialog from '../../components/common/ConfirmDialog';
import EmptyState from '../../components/common/EmptyState';
import RoomPhotoGallery from '../../components/common/RoomPhotoGallery';
import FieldError from '../../components/common/FieldError';
import { validateFileList, getApiFieldErrors, getApiErrorMessage } from '../../utils/validation';
import {
  Building,
  Plus,
  Trash2,
  Eye,
  EyeOff,
  MapPin,
  Upload,
  Check,
  X,
  AlertCircle,
  Image as ImageIcon,
  Star,
} from 'lucide-react';

const FALLBACK_PROPERTY_IMAGE =
  'https://images.unsplash.com/photo-1555854877-bab0e564b8d5?auto=format&fit=crop&w=400&q=80';
const maximumRoomImageBatch = 5;

export const PropertyManagement = () => {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [properties, setProperties] = useState([]);
  const [registrationProperty, setRegistrationProperty] = useState(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [registrationPropertyError, setRegistrationPropertyError] = useState('');
  const [registrationPropertyLoading, setRegistrationPropertyLoading] = useState(true);
  const [availableFacilities, setAvailableFacilities] = useState([]);
  const [facilityLoadError, setFacilityLoadError] = useState('');

  // Multi-step Property Modal (Add / Edit)
  const [modalOpen, setModalOpen] = useState(false);
  const [currentStep, setCurrentStep] = useState(1);
  const [editingPropertyId, setEditingPropertyId] = useState(null);
  const [editingProperty, setEditingProperty] = useState(null);
  const [originalImageIds, setOriginalImageIds] = useState([]);
  const [savingProperty, setSavingProperty] = useState(false);
  const [propertyErrors, setPropertyErrors] = useState({});
  const [uploadingRoomId, setUploadingRoomId] = useState(null);
  const [roomUploadProgress, setRoomUploadProgress] = useState(0);

  // Multi-step form state
  const [formData, setFormData] = useState({
    name: '',
    description: '',
    address: '',
    buildingNumber: '',
    streetName: '',
    area: '',
    city: '',
    nearestUniversity: '',
    propertyType: 'BOARDING_HOUSE',
    genderCategory: '',
    monthlyPrice: '',
    depositAmount: '',
    latitude: '',
    longitude: '',
    amenities: [],
    rooms: [],
    images: [],
  });

  // Delete Dialog state
  const [deleteDialogOpen, setDeleteDialogOpen] = useState(false);
  const [propertyToDelete, setPropertyToDelete] = useState(null);
  const [deleteLoading, setDeleteLoading] = useState(false);

  const loadProperties = async () => {
    setLoading(true);
    try {
      const ownerId = user?.id;
      setProperties(await propertyService.getProperties({ ownerId }));
      setLoadError('');
    } catch (error) {
      setLoadError(error.message || 'Unable to load your property details.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadProperties();
  }, [user]);

  useEffect(() => {
    let active = true;
    facilityService.getFacilities()
      .then((facilities) => {
        if (active) setAvailableFacilities(facilities);
      })
      .catch((error) => {
        if (active) setFacilityLoadError(error.message || 'Unable to load the facilities catalog.');
      });
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    let active = true;
    setRegistrationPropertyLoading(true);
    ownerDashboardService.getDashboard()
      .then((dashboard) => {
        if (active) {
          setRegistrationProperty(dashboard.registrationProperty || null);
          setRegistrationPropertyError('');
        }
      })
      .catch((error) => {
        if (active) {
          setRegistrationPropertyError(error.message || 'Unable to load your registered property details.');
        }
      })
      .finally(() => {
        if (active) setRegistrationPropertyLoading(false);
      });
    return () => {
      active = false;
    };
  }, [user]);

  const handlePhotoUpload = (e) => {
    const files = Array.from(e.target.files || []);
    if (files.length === 0) return;
    const fileError = formData.images.length + files.length > 5
      ? 'You can attach up to 5 property photos.'
      : validateFileList(files, { maxFiles: 5 });
    if (fileError) {
      setPropertyErrors((previous) => ({ ...previous, images: fileError }));
      e.target.value = '';
      return;
    }
    const previews = files.map((file) => ({ file, url: URL.createObjectURL(file) }));
    setFormData((prev) => ({ ...prev, images: [...prev.images, ...previews] }));
    e.target.value = '';
  };

  const handleRemovePhoto = (idxToRemove) => {
    const image = formData.images[idxToRemove];
    if (image?.file) URL.revokeObjectURL(image.url);
    setFormData((prev) => ({
      ...prev,
      images: prev.images.filter((_, idx) => idx !== idxToRemove),
    }));
  };

  const handleMakeCoverPhoto = (idx) => {
    setFormData((prev) => {
      const nextImages = [...prev.images];
      const [selected] = nextImages.splice(idx, 1);
      return { ...prev, images: [selected, ...nextImages] };
    });
  };

  const handleOpenAdd = async () => {
    if (loading || registrationPropertyLoading) return;
    if (properties.length > 0) {
      navigate('/owner/properties');
      return;
    }
    setRegistrationPropertyLoading(true);
    try {
      const dashboard = await ownerDashboardService.getDashboard();
      const property = dashboard.registrationProperty || null;
      setRegistrationProperty(property);
      setRegistrationPropertyError('');
      setEditingPropertyId(null);
      setEditingProperty(null);
      setOriginalImageIds([]);
      setCurrentStep(1);
      setFormData({
        name: property?.name || '',
        description: property?.description || '',
        address: property?.address || '',
        buildingNumber: property?.buildingNumber || '',
        streetName: property?.streetName || '',
        area: property?.area || '',
        city: property?.city || '',
        nearestUniversity: property?.nearestUniversity || '',
        propertyType: property?.propertyType || 'BOARDING_HOUSE',
        genderCategory: property?.genderCategory || '',
        monthlyPrice: property?.monthlyPrice ?? '',
        depositAmount: property?.depositAmount ?? '',
        latitude: property?.latitude ?? '',
        longitude: property?.longitude ?? '',
        amenities: property?.amenities || [],
        rooms: [],
        images: [],
      });
      setModalOpen(true);
    } catch (error) {
      setRegistrationPropertyError(error.message || 'Unable to load your registered property details.');
      alert(error.message || 'Unable to load your registered property details.');
    } finally {
      setRegistrationPropertyLoading(false);
    }
  };

  const handleOpenEdit = async (prop) => {
    setEditingPropertyId(prop.id);
    setEditingProperty(prop);
    setCurrentStep(1);
    try {
      const [propertyImages, propertyRooms] = await Promise.all([
        propertyImageService.getPropertyImages(prop.id),
        roomService.getPropertyRooms(prop.id),
      ]);
      setOriginalImageIds(propertyImages.map((image) => image.id));
      setFormData({
        name: prop.name || '',
        description: prop.description || '',
        address: prop.address || '',
        buildingNumber: prop.buildingNumber || '',
        streetName: prop.streetName || '',
        area: prop.area || '',
        city: prop.city || '',
        nearestUniversity: prop.nearestUniversity || '',
        propertyType: prop.propertyType || 'BOARDING_HOUSE',
        genderCategory: prop.genderCategory || '',
        monthlyPrice: prop.monthlyPrice ?? '',
        depositAmount: prop.depositAmount ?? '',
        latitude: prop.latitude ?? '',
        longitude: prop.longitude ?? '',
        amenities: prop.amenities || [],
        rooms: propertyRooms.map((room) => ({ ...room, pendingImages: [] })),
        images: propertyImages,
      });
      setModalOpen(true);
    } catch (err) {
      const mapped = getApiFieldErrors(err);
      setPropertyErrors(Object.keys(mapped).length
        ? mapped
        : { general: getApiErrorMessage(err, 'Property changes could not be saved.') });
    }
  };

  const handleToggleStatus = async (prop, e) => {
    e.stopPropagation();
    const newStatus = prop.status === 'Active' ? 'Hidden' : 'Active';
    try {
      await propertyService.updateProperty(prop.id, { status: newStatus });
      loadProperties();
    } catch (error) {
      alert(error.message);
    }
  };

  const handleDeletePrompt = (prop, e) => {
    e.stopPropagation();
    setPropertyToDelete(prop);
    setDeleteDialogOpen(true);
  };

  const handleConfirmDelete = async () => {
    if (!propertyToDelete) return;
    setDeleteLoading(true);
    try {
      await propertyService.deleteProperty(propertyToDelete.id);
      setDeleteDialogOpen(false);
      loadProperties();
    } catch (err) {
      alert(err.message);
    } finally {
      setDeleteLoading(false);
    }
  };

  const handleAddRoom = () => {
    const nextRoomNum = 'Room ' + (100 + formData.rooms.length + 1);
    const newRoom = {
      id: 'r-' + Date.now(),
      roomNumber: nextRoomNum,
      type: '2-Bed Shared',
      totalBeds: 2,
      pricePerBed: formData.monthlyPrice || '',
      hasAttachedBath: true,
      images: [],
      pendingImages: [],
    };
    setFormData({ ...formData, rooms: [...formData.rooms, newRoom] });
  };

  const handleRemoveRoom = (idx) => {
    (formData.rooms[idx]?.pendingImages || []).forEach((image) => URL.revokeObjectURL(image.url));
    setFormData({ ...formData, rooms: formData.rooms.filter((_, i) => i !== idx) });
  };

  const handleRoomPhotoSelect = (roomIndex, event) => {
    const files = Array.from(event.target.files || []);
    event.target.value = '';
    if (files.length === 0) return;

    const room = formData.rooms[roomIndex];
    const pendingImages = room.pendingImages || [];
    const roomFileError = pendingImages.length + files.length > maximumRoomImageBatch
      ? `Choose no more than ${maximumRoomImageBatch} room photos per room.`
      : validateFileList(files, { maxFiles: maximumRoomImageBatch });
    if (roomFileError) {
      setPropertyErrors((previous) => ({ ...previous, roomImages: roomFileError }));
      return;
    }

    const selectedImages = files.map((file) => ({ file, url: URL.createObjectURL(file) }));
    setFormData((previous) => ({
      ...previous,
      rooms: previous.rooms.map((currentRoom, index) => (
        index === roomIndex
          ? { ...currentRoom, pendingImages: [...(currentRoom.pendingImages || []), ...selectedImages] }
          : currentRoom
      )),
    }));
  };

  const handleRemovePendingRoomPhoto = (roomIndex, imageIndex) => {
    const image = formData.rooms[roomIndex]?.pendingImages?.[imageIndex];
    if (image?.url) URL.revokeObjectURL(image.url);
    setFormData((previous) => ({
      ...previous,
      rooms: previous.rooms.map((room, index) => (
        index === roomIndex
          ? { ...room, pendingImages: (room.pendingImages || []).filter((_, itemIndex) => itemIndex !== imageIndex) }
          : room
      )),
    }));
  };

  const handleSaveProperty = async (e) => {
    e.preventDefault();
    if (savingProperty) return;
    setPropertyErrors({});
    if (formData.images.length === 0) {
      setPropertyErrors({ images: 'Upload at least one general property image before saving.' });
      return;
    }
    const latitude = Number(formData.latitude);
    const longitude = Number(formData.longitude);
    if (!editingPropertyId && (
      formData.latitude !== '' && (!Number.isFinite(latitude) || latitude < -90 || latitude > 90)
      || formData.longitude !== '' && (!Number.isFinite(longitude) || longitude < -180 || longitude > 180)
    )) {
      alert('The registered property location contains invalid coordinates. Update it from the owner dashboard.');
      return;
    }
    setSavingProperty(true);
    try {
      const { images, rooms, ...propertyData } = formData;
      const propertyRequest = {
        ...propertyData,
        name: propertyData.name?.trim() || null,
        description: propertyData.description?.trim() || null,
        address: propertyData.address?.trim() || null,
        city: propertyData.city?.trim() || null,
        nearestUniversity: propertyData.nearestUniversity?.trim() || null,
        genderCategory: propertyData.genderCategory || null,
        monthlyPrice: propertyData.monthlyPrice === '' || propertyData.monthlyPrice == null
          ? null : Number(propertyData.monthlyPrice),
        depositAmount: propertyData.depositAmount === '' || propertyData.depositAmount == null
          ? null : Number(propertyData.depositAmount),
        distanceKm: null,
        distanceDisplay: propertyData.distanceDisplay || null,
        latitude: propertyData.latitude === '' || propertyData.latitude == null
          ? null : Number(propertyData.latitude),
        longitude: propertyData.longitude === '' || propertyData.longitude == null
          ? null : Number(propertyData.longitude),
      };
      const photoItems = images;
      let savedProperty;
      if (editingPropertyId) {
        savedProperty = properties.find((property) => property.id === editingPropertyId)
          || (editingProperty?.id === editingPropertyId ? editingProperty : null);
        if (!savedProperty) throw new Error('The property could not be reloaded. Refresh and try again.');
        const previousAmenities = savedProperty.amenities || [];
        const nextAmenities = propertyRequest.amenities || [];
        if (previousAmenities.length !== nextAmenities.length
          || previousAmenities.some((amenity, index) => amenity !== nextAmenities[index])) {
          await propertyService.updateProperty(savedProperty.id, { amenities: nextAmenities });
        }
      } else {
        if (!propertyRequest.name || !propertyRequest.address || !propertyRequest.genderCategory) {
          alert('Add your property name, accommodation type, and address on the Owner Dashboard before saving this draft.');
          return;
        }
        savedProperty = await propertyService.createProperty(propertyRequest);
        setEditingPropertyId(savedProperty.id);
        setEditingProperty(savedProperty);
      }

      const existingRooms = await roomService.getPropertyRooms(savedProperty.id);
      const existingRoomIds = new Set(existingRooms.map((room) => room.id));
      const submittedRoomIds = new Set(rooms.filter((room) => existingRoomIds.has(room.id)).map((room) => room.id));
      for (const room of rooms) {
        const roomRequest = {
          roomNumber: room.roomNumber,
          type: room.type,
          totalBeds: Number(room.totalBeds),
          pricePerBed: Number(room.pricePerBed),
          hasAttachedBath: room.hasAttachedBath,
          genderRestriction: room.genderRestriction,
          facilities: room.facilities,
          description: room.description,
          floorNumber: room.floorNumber,
        };
        const savedRoom = existingRoomIds.has(room.id)
          ? await roomService.updateManagedRoom(room.id, roomRequest)
          : await roomService.createPropertyRoom(savedProperty.id, roomRequest);
        setFormData((previous) => ({
          ...previous,
          rooms: previous.rooms.map((currentRoom) => currentRoom.id === room.id
            ? {
              ...savedRoom,
              images: room.images || savedRoom.images || [],
              pendingImages: room.pendingImages || [],
            }
            : currentRoom),
        }));
        const pendingRoomFiles = room.pendingImages || [];
        if (pendingRoomFiles.length > 0) {
          setUploadingRoomId(savedRoom.id);
          setRoomUploadProgress(0);
          let uploadedRoomImages;
          try {
            uploadedRoomImages = await roomService.uploadRoomImages(
              savedRoom.id,
              pendingRoomFiles.map((image) => image.file),
              setRoomUploadProgress,
            );
          } finally {
            setUploadingRoomId(null);
            setRoomUploadProgress(0);
          }
          pendingRoomFiles.forEach((image) => URL.revokeObjectURL(image.url));
          setFormData((previous) => ({
            ...previous,
            rooms: previous.rooms.map((currentRoom) => currentRoom.id === savedRoom.id
              ? {
                ...currentRoom,
                images: [...(currentRoom.images || []), ...uploadedRoomImages],
                pendingImages: [],
              }
              : currentRoom),
          }));
        }
      }
      for (const room of existingRooms) {
        if (!submittedRoomIds.has(room.id)) {
          await roomService.deleteManagedRoom(room.id);
        }
      }

      const newFiles = images.filter((image) => image.file).map((image) => image.file);
      const uploadedImages = newFiles.length
        ? await propertyImageService.uploadImages(savedProperty.id, newFiles)
        : [];
      if (uploadedImages.some((image) => !image.id)) {
        throw new Error('The server did not confirm all uploaded property photos. Reload the property before retrying.');
      }
      let uploadIndex = 0;
      const orderedImages = images.map((image) => (
        image.file ? uploadedImages[uploadIndex++] : image
      ));
      setFormData((prev) => ({ ...prev, images: orderedImages }));

      let trackedImageIds = [...new Set([...originalImageIds, ...uploadedImages.map((image) => image.id)])];
      setOriginalImageIds(trackedImageIds);
      const currentImageIds = orderedImages.filter((image) => image.id).map((image) => image.id);
      const currentImageIdSet = new Set(currentImageIds);
      const removedImageIds = originalImageIds.filter((imageId) => !currentImageIdSet.has(imageId));
      for (const imageId of removedImageIds) {
        await propertyImageService.deleteImage(savedProperty.id, imageId);
        trackedImageIds = trackedImageIds.filter((trackedId) => trackedId !== imageId);
        setOriginalImageIds(trackedImageIds);
      }

      const persistedImages = await propertyImageService.getPropertyImages(savedProperty.id);
      const persistedImageIds = persistedImages.map((image) => image.id);
      if (currentImageIds.length !== persistedImageIds.length
        || new Set(currentImageIds).size !== currentImageIds.length
        || currentImageIds.some((imageId) => !persistedImageIds.includes(imageId))) {
        throw new Error('The saved photo gallery changed unexpectedly. Reload the property before retrying.');
      }
      const orderChanged = currentImageIds.some((imageId, index) => imageId !== persistedImageIds[index]);
      if (orderChanged) {
        await propertyImageService.updateOrder(savedProperty.id, currentImageIds);
      }
      const savedImages = await propertyImageService.getPropertyImages(savedProperty.id);
      setFormData((prev) => ({ ...prev, images: savedImages }));
      setOriginalImageIds(currentImageIds);
      photoItems.filter((image) => image.file).forEach((image) => URL.revokeObjectURL(image.url));
      setModalOpen(false);
      loadProperties();
    } catch (err) {
      alert(err.message);
    } finally {
      setSavingProperty(false);
    }
  };

  const handleCloseModal = () => {
    if (savingProperty) return;
    formData.images.filter((image) => image.file).forEach((image) => URL.revokeObjectURL(image.url));
    formData.rooms.flatMap((room) => room.pendingImages || [])
      .forEach((image) => URL.revokeObjectURL(image.url));
    setModalOpen(false);
  };

  return (
    <div className="space-y-6 pb-16">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-[#09251C] tracking-tight">
            My Boarding Properties
          </h1>
          <p className="text-xs text-[#647168] mt-0.5">
            View read-only property details, manage rooms and photos, and control visibility
          </p>
        </div>

        {properties.length === 0 && (
          <Button
            variant="primary"
            size="sm"
            icon={Plus}
            onClick={handleOpenAdd}
            disabled={loading || registrationPropertyLoading}
          >
            Add Your Property
          </Button>
        )}
      </div>

      {loadError && (
        <p role="alert" className="rounded-xl border border-rose-200 bg-rose-50 p-3 text-xs text-rose-700">
          {loadError}
        </p>
      )}

      {loading ? (
        <div className="py-20 text-center text-xs text-[#647168]">Loading properties...</div>
      ) : properties.length === 0 ? (
        <EmptyState
          icon={Building}
          title="No properties listed yet"
          description="Create your first boarding property listing to start receiving student reservation requests."
          actionLabel={registrationPropertyLoading ? undefined : 'Add Property'}
          onAction={registrationPropertyLoading ? undefined : handleOpenAdd}
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {properties.map((prop) => (
            <div
              key={prop.id}
              className="bg-white rounded-3xl border border-[#E8D8C5] overflow-hidden shadow-xs hover:border-[#09251C]/30 transition-all flex flex-col justify-between"
            >
              <div>
                {/* Photo Preview */}
                <div className="relative h-44 bg-gray-100 overflow-hidden">
                  <img
                    src={prop.images?.[0] || FALLBACK_PROPERTY_IMAGE}
                    alt={prop.name}
                    className="w-full h-full object-cover"
                    onError={(event) => {
                      if (event.currentTarget.dataset.fallbackApplied) return;
                      event.currentTarget.dataset.fallbackApplied = 'true';
                      event.currentTarget.src = FALLBACK_PROPERTY_IMAGE;
                    }}
                  />
                  <div className="absolute top-3 left-3 flex gap-1.5">
                    <Badge status={prop.status} />
                    {(prop.isVerified === true
                      || String(prop.verificationStatus || '').toUpperCase() === 'APPROVED') && (
                      <span className="px-2 py-0.5 rounded-full bg-white/95 text-emerald-800 text-[10px] font-bold shadow-xs">
                        Verified
                      </span>
                    )}
                  </div>
                  <div className="absolute bottom-2 right-2 px-2 py-0.5 rounded-md bg-black/60 text-white text-[10px] backdrop-blur-xs">
                    {prop.genderCategory}
                  </div>
                </div>

                <div className="p-4 space-y-2">
                  <h3 className="font-bold text-sm text-[#09251C] line-clamp-1">{prop.name}</h3>
                  <div className="flex items-center gap-1 text-xs text-[#647168]">
                    <MapPin className="w-3.5 h-3.5 text-[#A55704]" />
                    <span className="truncate">{prop.address}</span>
                  </div>
                  <div className="flex items-center justify-between text-xs">
                    <span className="text-[#647168]">Price / bed:</span>
                    <strong className="text-base font-extrabold text-[#09251C]">
                      {formatAvailableBedPriceRange(prop)}
                    </strong>
                  </div>
                </div>
              </div>

              {/* Action Toolbar */}
              <div className="p-4 pt-3 border-t border-[#E8D8C5] bg-[#F8EADC] flex items-center justify-between gap-2">
                <button
                  type="button"
                  onClick={(e) => handleToggleStatus(prop, e)}
                  className={`text-xs font-semibold px-2.5 py-1.5 rounded-xl border flex items-center gap-1 transition-colors ${
                    prop.status === 'Active'
                      ? 'border-gray-200 text-[#647168] hover:bg-gray-100'
                      : 'border-emerald-200 bg-emerald-50 text-emerald-800'
                  }`}
                  title={prop.status === 'Active' ? 'Hide listing from discovery' : 'Activate listing'}
                >
                  {prop.status === 'Active' ? <EyeOff className="w-3.5 h-3.5" /> : <Eye className="w-3.5 h-3.5" />}
                  <span>{prop.status === 'Active' ? 'Hide' : 'Activate'}</span>
                </button>

                <div className="flex items-center gap-1.5">
                  <button
                    type="button"
                    onClick={() => handleOpenEdit(prop)}
                    className="p-1.5 rounded-lg border border-[#E8D8C5] bg-white text-[#09251C] hover:bg-gray-50"
                    title="Manage facilities, rooms, and photos"
                    aria-label="Manage facilities, rooms, and photos"
                  >
                    <Building className="w-4 h-4" />
                  </button>
                  <button
                    type="button"
                    onClick={(e) => handleDeletePrompt(prop, e)}
                    className="p-1.5 rounded-lg border border-rose-200 bg-white text-rose-600 hover:bg-rose-50"
                    title="Delete Property"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Manage rooms and photos for the owner's single property */}
      <Modal
        isOpen={modalOpen}
        onClose={handleCloseModal}
        title={editingPropertyId ? 'Manage Facilities, Rooms & Photos' : 'Add Property'}
        subtitle={`Step ${currentStep} of 3: ${
          currentStep === 1
            ? 'Registered Details'
            : currentStep === 2
            ? 'Rooms & Beds'
            : 'General Images & Final Review'
        }`}
        maxWidth="max-w-2xl"
      >
        <form onSubmit={handleSaveProperty} className="space-y-5 text-xs">
          <FieldError id="property-general-error" message={propertyErrors.general || propertyErrors.images} />
          {currentStep === 1 && !editingPropertyId && (
            <div className="rounded-xl bg-[#F8EADC]/60 border border-[#09251C]/20 p-3 text-[#09251C]">
              {registrationProperty
                ? `Using ${registrationProperty.name || 'your registered property'} from owner registration. The listing stays hidden until the required details and owner verification are complete.`
                : 'Registration property details are required before creating a property record.'}
              {registrationPropertyError && <div role="alert" className="mt-1 text-rose-700">{registrationPropertyError}</div>}
            </div>
          )}

          {/* Step indicators */}
          <div className="flex items-center justify-between pb-3 border-b border-gray-100">
            {[1, 2, 3].map((step) => (
              <button
                key={step}
                type="button"
                onClick={() => setCurrentStep(step)}
                disabled={savingProperty}
                className={`flex items-center gap-1.5 font-bold transition-all cursor-pointer ${
                  currentStep === step
                    ? 'text-[#09251C]'
                    : currentStep > step
                    ? 'text-emerald-700 hover:text-emerald-900'
                    : 'text-gray-400 hover:text-gray-600'
                }`}
              >
                <div
                  className={`w-6 h-6 rounded-full flex items-center justify-center text-xs transition-colors ${
                    currentStep === step
                      ? 'bg-[#09251C] text-white'
                      : currentStep > step
                      ? 'bg-emerald-100 text-emerald-800'
                      : 'bg-gray-100 text-gray-400'
                  }`}
                >
                  {currentStep > step ? <Check className="w-3.5 h-3.5" /> : step}
                </div>
                <span className="hidden sm:inline">
                  {step === 1 ? 'Registered Details' : step === 2 ? 'Rooms' : 'General Images'}
                </span>
              </button>
            ))}
          </div>

          {/* Registered property details */}
          {currentStep === 1 && (
            <div className="space-y-4">
              <p className="text-xs text-[#647168]">
                Basic property details are fixed at registration. Manage facilities, rooms, and photos here.
              </p>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 rounded-xl border border-[#E8D8C5] bg-[#F8EADC] p-4">
                <div><span className="text-[#647168]">Property</span><p className="font-bold">{formData.name || 'Not specified'}</p></div>
                <div><span className="text-[#647168]">Type</span><p className="font-bold">{formData.propertyType?.replaceAll('_', ' ') || 'Not specified'}</p></div>
                <div><span className="text-[#647168]">Accommodation</span><p className="font-bold">{formData.genderCategory || 'Not specified'}</p></div>
                <div><span className="text-[#647168]">Address</span><p className="font-bold">{formData.address || 'Not specified'}</p></div>
                <div><span className="text-[#647168]">Area</span><p className="font-bold">{formData.area || 'Not specified'}</p></div>
                <div><span className="text-[#647168]">City / area</span><p className="font-bold">{formData.city || 'Not specified'}</p></div>
                <div><span className="text-[#647168]">Nearest university</span><p className="font-bold">{formData.nearestUniversity || 'Not specified'}</p></div>
                <div><span className="text-[#647168]">Monthly rent</span><p className="font-bold">{formData.monthlyPrice ? `LKR ${Number(formData.monthlyPrice).toLocaleString()}` : 'Not specified'}</p></div>
                <div><span className="text-[#647168]">Deposit</span><p className="font-bold">{formData.depositAmount ? `LKR ${Number(formData.depositAmount).toLocaleString()}` : 'Not specified'}</p></div>
                <div className="sm:col-span-2">
                  <span className="text-[#647168]">Description</span>
                  <p className="whitespace-pre-wrap font-bold">{formData.description || 'Not specified'}</p>
                </div>
                <div className="sm:col-span-2">
                  <span className="text-[#647168]">Facilities</span>
                  {facilityLoadError && (
                    <p role="alert" className="mt-1 text-[11px] text-rose-700">{facilityLoadError}</p>
                  )}
                  {availableFacilities.length === 0 ? (
                    <p className="mt-1 font-bold">
                      {facilityLoadError ? 'Facilities could not be loaded.' : 'No facilities are available in the catalog.'}
                    </p>
                  ) : (
                    <div className="mt-2 grid grid-cols-2 gap-2">
                      {availableFacilities.map((facility) => (
                        <label
                          key={facility.id}
                          className="flex items-center gap-2 rounded-xl border border-[#E8D8C5] bg-white p-2.5 text-[11px]"
                        >
                          <input
                            type="checkbox"
                            checked={formData.amenities.includes(facility.name)}
                            onChange={() => setFormData((current) => ({
                              ...current,
                              amenities: current.amenities.includes(facility.name)
                                ? current.amenities.filter((amenity) => amenity !== facility.name)
                                : [...current.amenities, facility.name],
                            }))}
                            className="rounded text-[#09251C]"
                          />
                          <span>{facility.name}</span>
                        </label>
                      ))}
                    </div>
                  )}
                </div>
              </div>
            </div>
          )}

          {/* STEP 2: Rooms & Bed Inventory */}
          {currentStep === 2 && (
            <div className="space-y-4">
              <div className="flex items-center justify-between">
                <span className="text-xs font-bold text-[#09251C]">Room & Bed Configurations</span>
                <button
                  type="button"
                  onClick={handleAddRoom}
                  className="px-2.5 py-1 rounded-lg bg-[#09251C] text-white text-xs font-bold flex items-center gap-1"
                >
                  <Plus className="w-3.5 h-3.5" /> Add Room
                </button>
              </div>

              <div className="space-y-2.5 max-h-96 overflow-y-auto pr-1">
                {formData.rooms.map((room, idx) => (
                  <div key={room.id} className="p-3 rounded-xl border border-[#E8D8C5] bg-[#F8EADC] space-y-2">
                    <div className="flex items-center justify-between">
                      <input
                        type="text"
                        value={room.roomNumber}
                        onChange={(e) => {
                          const updated = [...formData.rooms];
                          updated[idx].roomNumber = e.target.value;
                          setFormData({ ...formData, rooms: updated });
                        }}
                        className="font-bold text-xs bg-white px-2 py-1 rounded border w-28"
                      />
                      {formData.rooms.length > 1 && (
                        <button
                          type="button"
                          onClick={() => handleRemoveRoom(idx)}
                          className="text-rose-600 hover:text-rose-800"
                        >
                          <X className="w-4 h-4" />
                        </button>
                      )}
                    </div>

                    <div className="grid grid-cols-3 gap-2">
                      <div>
                        <label className="text-[10px] text-[#647168]">Room Type</label>
                        <select
                          value={room.type || ''}
                          onChange={(e) => {
                            const updated = [...formData.rooms];
                            updated[idx].type = e.target.value;
                            setFormData({ ...formData, rooms: updated });
                          }}
                          className="w-full p-1 text-[11px] rounded border"
                        >
                          <option value="Single Private">Single Private</option>
                          <option value="2-Bed Shared">2-Bed Shared</option>
                          <option value="3-Bed Shared">3-Bed Shared</option>
                          <option value="4-Bed Shared">4-Bed Shared</option>
                        </select>
                      </div>

                      <div>
                        <label className="text-[10px] text-[#647168]">Total Beds</label>
                        <input
                          type="number"
                          min="1"
                          value={room.totalBeds}
                          onChange={(e) => {
                            const updated = [...formData.rooms];
                            updated[idx].totalBeds = Number(e.target.value);
                            setFormData({ ...formData, rooms: updated });
                          }}
                          className="w-full p-1 text-[11px] rounded border"
                        />
                      </div>

                      <div>
                        <label className="text-[10px] text-[#647168]">Price / Bed (LKR)</label>
                        <input
                          type="number"
                          min="0.01"
                          step="0.01"
                          value={room.pricePerBed}
                          onChange={(e) => {
                            const updated = [...formData.rooms];
                            updated[idx].pricePerBed = Number(e.target.value);
                            setFormData({ ...formData, rooms: updated });
                          }}
                          className="w-full p-1 text-[11px] rounded border"
                        />
                      </div>
                    </div>

                    <div className="space-y-2 border-t border-[#E8D8C5] pt-2">
                      <div className="flex items-center justify-between gap-2">
                        <div>
                          <label className="text-[11px] font-semibold text-[#09251C]">
                            Photos for {room.roomNumber || 'this room'}
                          </label>
                          <p className="text-[10px] text-[#647168]">
                            JPEG, PNG, or WebP · up to 5 MB each · up to 5 per room. Uploaded when saved.
                          </p>
                        </div>
                        <label className="shrink-0 cursor-pointer rounded-lg border border-[#E8D8C5] bg-white px-2.5 py-1.5 text-[11px] font-semibold text-[#09251C] hover:bg-[#F8EADC]">
                          <span className="flex items-center gap-1">
                            <Upload className="h-3 w-3" />
                            Add photos
                          </span>
                          <input
                            type="file"
                            multiple
                            accept="image/jpeg,image/png,image/webp"
                            disabled={savingProperty}
                            onChange={(event) => handleRoomPhotoSelect(idx, event)}
                            className="hidden"
                          />
                        </label>
                      </div>

                      {room.images?.length > 0 && (
                        <RoomPhotoGallery
                          images={room.images}
                          roomLabel={room.roomNumber}
                        />
                      )}
                      {uploadingRoomId === room.id && (
                        <div className="flex items-center gap-2">
                          <div className="h-1.5 flex-1 overflow-hidden rounded-full bg-gray-200">
                            <div
                              className="h-full bg-[#09251C] transition-all"
                              style={{ width: `${roomUploadProgress}%` }}
                            />
                          </div>
                          <span className="text-[10px] text-[#647168]">{roomUploadProgress}%</span>
                        </div>
                      )}

                      {room.pendingImages?.length > 0 && (
                        <div className="flex flex-wrap gap-2">
                          {room.pendingImages.map((image, imageIndex) => (
                            <div key={image.url} className="relative">
                              <img
                                src={image.url}
                                alt={`${room.roomNumber} selected photo ${imageIndex + 1}`}
                                className="h-16 w-20 rounded-lg border border-[#E8D8C5] object-cover"
                              />
                              <button
                                type="button"
                                onClick={() => handleRemovePendingRoomPhoto(idx, imageIndex)}
                                aria-label={`Remove selected photo ${imageIndex + 1} for ${room.roomNumber}`}
                                className="absolute -right-1 -top-1 rounded-full bg-rose-600 p-1 text-white"
                              >
                                <X className="h-3 w-3" />
                              </button>
                            </div>
                          ))}
                        </div>
                      )}
                      {(!room.images || room.images.length === 0)
                        && (!room.pendingImages || room.pendingImages.length === 0) && (
                          <p className="text-[10px] text-[#647168]">No room photos selected.</p>
                        )}
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* STEP 3: Photos & Review */}
          {currentStep === 3 && (
            <div className="space-y-5">
              {/* Photos Header & Count */}
              <div className="flex items-center justify-between">
                <div>
                  <label className="block font-bold text-sm text-[#09251C] flex items-center gap-1.5">
                    <ImageIcon className="w-4 h-4 text-[#09251C]" />
                    General Property Images *
                  </label>
                  <p className="text-[11px] text-[#647168]">
                    Add property-wide photos such as the exterior, entrance, shared spaces, and facilities. Add room photos in Step 2.
                  </p>
                </div>
                <span className="text-[11px] font-bold text-[#09251C] bg-[#F8EADC] px-2.5 py-1 rounded-full">
                  {formData.images.length} {formData.images.length === 1 ? 'Photo' : 'Photos'} Attached
                </span>
              </div>

              {/* Device File Upload Zone */}
              <label
                htmlFor="property-photo-upload"
                className="flex flex-col items-center justify-center p-8 border-2 border-dashed border-[#09251C]/40 rounded-2xl bg-[#F8EADC] hover:bg-[#F8EADC]/50 transition-all cursor-pointer text-center group border-spacing-2"
              >
                <div className="w-12 h-12 rounded-2xl bg-[#F8EADC] text-[#09251C] flex items-center justify-center mb-2.5 group-hover:scale-105 transition-transform shadow-xs">
                  <Upload className="w-6 h-6 text-[#09251C]" />
                </div>
                <span className="font-extrabold text-sm text-[#09251C]">
                  Click to Upload General Images
                </span>
                <span className="text-[11px] text-[#647168] mt-1">
                  Property-wide images only (JPG, PNG, WebP). Room-specific photos belong under Rooms & Beds.
                </span>
                <input
                  id="property-photo-upload"
                  type="file"
                  multiple
                  accept="image/jpeg,image/png,image/webp"
                  onChange={handlePhotoUpload}
                  className="hidden"
                />
              </label>

              {/* Photo Gallery Grid with Controls */}
              {formData.images.length > 0 ? (
                <div className="space-y-2">
                  <div className="flex items-center justify-between text-[11px] text-[#647168]">
                    <span>Current General Gallery ({formData.images.length})</span>
                    <span className="text-[#A55704] font-semibold">★ First image is used as the cover</span>
                  </div>
                  <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
                    {formData.images.map((img, idx) => (
                      <div
                        key={img.id || img.url || idx}
                        className={`relative rounded-xl overflow-hidden border group shadow-2xs ${
                          idx === 0 ? 'ring-2 ring-[#A55704] border-[#A55704]' : 'border-gray-200'
                        }`}
                      >
                        <img
                          src={img.url}
                          alt={`Property photo ${idx + 1}`}
                          className="w-full h-24 object-cover"
                        />

                        {/* Top Badges & Actions */}
                        <div className="absolute top-1.5 left-1.5 flex items-center gap-1">
                          {idx === 0 ? (
                            <span className="text-[9px] font-extrabold uppercase px-1.5 py-0.5 rounded bg-[#A55704] text-[#09251C] shadow-xs flex items-center gap-1">
                              <Star className="w-2.5 h-2.5 fill-current" /> Cover
                            </span>
                          ) : (
                            <button
                              type="button"
                              onClick={() => handleMakeCoverPhoto(idx)}
                              className="text-[9px] font-bold px-1.5 py-0.5 rounded bg-black/60 text-white opacity-0 group-hover:opacity-100 hover:bg-[#09251C] transition-all cursor-pointer"
                              title="Set as cover image"
                            >
                              Make Cover
                            </button>
                          )}
                        </div>

                        {/* Delete Button */}
                        <button
                          type="button"
                          onClick={() => handleRemovePhoto(idx)}
                          className="absolute top-1.5 right-1.5 p-1 rounded-full bg-rose-600/90 text-white hover:bg-rose-700 transition-colors shadow-xs cursor-pointer opacity-90 group-hover:opacity-100"
                          title="Remove photo"
                        >
                          <Trash2 className="w-3 h-3" />
                        </button>
                      </div>
                    ))}
                  </div>
                </div>
              ) : (
                <div className="p-4 rounded-xl bg-amber-50 border border-amber-200 text-amber-800 text-xs flex items-center gap-2">
                  <AlertCircle className="w-4 h-4 shrink-0 text-amber-600" />
                  <span>No photos attached yet. Please upload at least 1 photo for your listing.</span>
                </div>
              )}

              {/* Final Listing Summary */}
              <div className="p-4 rounded-xl bg-[#F8EADC] border border-[#E8D8C5] space-y-1">
                <div className="font-bold text-[#09251C] text-sm">{formData.name || 'Unnamed Property'}</div>
                <div className="text-[#647168]">{formData.address || registrationProperty?.address}</div>
                <div className="text-[#647168]">
                  {editingPropertyId
                    ? `Rs. ${Number(formData.monthlyPrice).toLocaleString()} / month`
                    : 'Hidden draft — required listing details and owner verification are needed before activation.'}
                </div>
              </div>
            </div>
          )}

          {/* Modal Footer Step Navigation */}
          <div className="flex justify-between items-center pt-3 border-t border-[#E8D8C5]">
            {currentStep > 1 ? (
              <Button
                variant="outline"
                size="sm"
                onClick={() => setCurrentStep((prev) => prev - 1)}
                disabled={savingProperty}
              >
                Back
              </Button>
            ) : (
              <div />
            )}

            <div className="flex gap-2">
              <Button
                variant="outline"
                size="sm"
                onClick={handleCloseModal}
                disabled={savingProperty}
              >
                Cancel
              </Button>

              {currentStep < 3 ? (
                <Button
                  variant="primary"
                  size="sm"
                  onClick={() => setCurrentStep((prev) => prev + 1)}
                >
                  Next Step
                </Button>
              ) : (
                <Button type="submit" variant="accent" size="sm" disabled={savingProperty}>
                  {savingProperty
                    ? 'Saving...'
                    : editingPropertyId ? 'Save Room & Photo Changes' : 'Create Property & Upload Photos'}
                </Button>
              )}
            </div>
          </div>
        </form>
      </Modal>

      {/* Delete Confirmation Dialog */}
      <ConfirmDialog
        isOpen={deleteDialogOpen}
        onClose={() => setDeleteDialogOpen(false)}
        onConfirm={handleConfirmDelete}
        title="Delete Property Listing"
        message={`Are you sure you want to permanently delete "${propertyToDelete?.name}"? All associated room configurations will be removed.`}
        confirmText="Delete Listing"
        variant="danger"
        loading={deleteLoading}
      />
    </div>
  );
};

export default PropertyManagement;
