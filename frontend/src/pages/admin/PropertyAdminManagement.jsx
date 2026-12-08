import React, { useCallback, useEffect, useState } from 'react';
import { Building, Eye, Search } from 'lucide-react';
import Badge from '../../components/common/Badge';
import ConfirmDialog from '../../components/common/ConfirmDialog';
import Modal from '../../components/common/Modal';
import adminService from '../../services/adminService';
import verificationService from '../../services/verificationService';
import FieldError from '../../components/common/FieldError';
import { validateTextLength, getApiFieldErrors } from '../../utils/validation';

const evidenceFiles = [
  ['nicImageUrl', 'Owner identity document'],
  ['houseDeedUrl', 'House deed / title'],
  ['documentUrl', 'Utility bill'],
];

export const PropertyAdminManagement = () => {
  const [properties, setProperties] = useState([]);
  const [search, setSearch] = useState('');
  const [moderationFilter, setModerationFilter] = useState('All');
  const [listingFilter, setListingFilter] = useState('All');
  const [loading, setLoading] = useState(true);
  const [actionLoading, setActionLoading] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [selectedProperty, setSelectedProperty] = useState(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [evidenceLoading, setEvidenceLoading] = useState(false);
  const [detailError, setDetailError] = useState('');
  const [ownerVerification, setOwnerVerification] = useState(null);
  const [evidenceUrls, setEvidenceUrls] = useState({});
  const [actionTarget, setActionTarget] = useState(null);
  const [rejectionTarget, setRejectionTarget] = useState(null);
  const [rejectionReason, setRejectionReason] = useState('');
  const [rejectionErrors, setRejectionErrors] = useState({});

  const loadProperties = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await adminService.getProperties({
        search,
        moderationStatus: moderationFilter,
        listingStatus: listingFilter,
      });
      setProperties(data);
    } catch (requestError) {
      setError(requestError.message || 'Unable to load properties.');
    } finally {
      setLoading(false);
    }
  }, [search, moderationFilter, listingFilter]);

  useEffect(() => {
    loadProperties();
  }, [loadProperties]);

  useEffect(() => {
    if (!selectedProperty) return undefined;
    let cancelled = false;
    const createdUrls = [];

    const loadEvidence = async () => {
      setEvidenceLoading(true);
      setOwnerVerification(null);
      setEvidenceUrls({});
      setDetailError('');
      try {
        const verification = await verificationService.getVerificationByOwnerId(selectedProperty.ownerId);
        if (cancelled) return;
        setOwnerVerification(verification);

        const urls = {};
        for (const [field, label] of evidenceFiles) {
          const fileId = verification?.[field];
          if (!fileId) continue;
          const blob = await verificationService.getVerificationFile(fileId);
          if (cancelled) return;
          const url = URL.createObjectURL(blob);
          createdUrls.push(url);
          urls[label] = url;
          setEvidenceUrls({ ...urls });
        }
      } catch (requestError) {
        if (requestError.response?.status === 404) {
          setOwnerVerification(null);
        } else if (!cancelled) {
          setDetailError(requestError.message || 'Unable to load owner verification evidence.');
        }
      } finally {
        if (!cancelled) setEvidenceLoading(false);
      }
    };

    loadEvidence();
    return () => {
      cancelled = true;
      createdUrls.forEach((url) => URL.revokeObjectURL(url));
    };
  }, [selectedProperty?.id, selectedProperty?.ownerId]);

  const openDetails = async (property) => {
    setDetailLoading(true);
    setDetailError('');
    try {
      const details = await adminService.getPropertyDetails(property.id);
      setSelectedProperty(details);
    } catch (requestError) {
      setError(requestError.message || 'Unable to load property details.');
    } finally {
      setDetailLoading(false);
    }
  };

  const confirmAction = async () => {
    if (!actionTarget) return;
    setActionLoading(true);
    setError('');
    setSuccess('');
    try {
      if (actionTarget.type === 'approve') {
        await adminService.approveProperty(actionTarget.property.id);
        setSuccess(`"${actionTarget.property.name}" approved.`);
      } else {
        const nextStatus = actionTarget.property.status === 'Active' ? 'Suspended' : 'Active';
        await adminService.togglePropertyListing(actionTarget.property.id, nextStatus);
        setSuccess(`"${actionTarget.property.name}" listing updated.`);
      }
      setActionTarget(null);
      await loadProperties();
    } catch (requestError) {
      setError(requestError.message || 'The property action could not be completed.');
    } finally {
      setActionLoading(false);
    }
  };

  const submitRejection = async (event) => {
    event.preventDefault();
    if (!rejectionTarget || actionLoading) return;
    setRejectionErrors({});
    const reasonError = validateTextLength(rejectionReason, { required: true, min: 5, max: 2000, label: 'Rejection reason' });
    if (reasonError) { setRejectionErrors({ rejectionReason: reasonError }); return; }
    setActionLoading(true);
    setError('');
    setSuccess('');
    try {
      await adminService.rejectProperty(rejectionTarget.id, rejectionReason);
      setSuccess(`"${rejectionTarget.name}" rejected.`);
      setRejectionTarget(null);
      setRejectionReason('');
      await loadProperties();
    } catch (requestError) {
      const mapped = getApiFieldErrors(requestError);
      setRejectionErrors(mapped);
      setError(Object.keys(mapped).length ? 'Please correct the highlighted fields.' : requestError.message || 'The property could not be rejected.');
    } finally {
      setActionLoading(false);
    }
  };

  return (
    <div className="space-y-6 pb-16">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-[#09251C] tracking-tight">
            Platform Property Listings
          </h1>
          <p className="text-xs text-[#647168] mt-0.5">
            Review properties independently from owner verification and listing activation.
          </p>
        </div>
        <span className="text-xs font-semibold text-[#09251C] bg-[#F8EADC] px-3.5 py-1.5 rounded-xl border border-[#09251C]/20">
          {properties.length} Properties
        </span>
      </div>

      {error && <p role="alert" className="rounded-xl bg-rose-50 p-3 text-sm text-rose-700">{error}</p>}
      {success && <p role="status" className="rounded-xl bg-emerald-50 p-3 text-sm text-emerald-800">{success}</p>}

      <div className="bg-white rounded-2xl p-4 border border-[#E8D8C5] shadow-xs flex flex-col lg:flex-row items-center gap-3">
        <label className="relative flex-1 w-full">
          <span className="sr-only">Search properties</span>
          <Search className="w-4 h-4 text-[#647168] absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="search"
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            placeholder="Search property, town, or university..."
            className="w-full pl-10 pr-4 py-2 text-xs rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#09251C]"
          />
        </label>
        <label className="w-full lg:w-auto">
          <span className="sr-only">Moderation status</span>
          <select
            aria-label="Moderation status"
            value={moderationFilter}
            onChange={(event) => setModerationFilter(event.target.value)}
            className="text-xs font-bold text-[#09251C] bg-[#F8EADC] border border-[#E8D8C5] rounded-xl px-3 py-2 w-full"
          >
            <option value="All">All moderation statuses</option>
            <option value="PENDING">Pending</option>
            <option value="APPROVED">Approved</option>
            <option value="REJECTED">Rejected</option>
          </select>
        </label>
        <label className="w-full lg:w-auto">
          <span className="sr-only">Listing status</span>
          <select
            aria-label="Listing status"
            value={listingFilter}
            onChange={(event) => setListingFilter(event.target.value)}
            className="text-xs font-bold text-[#09251C] bg-[#F8EADC] border border-[#E8D8C5] rounded-xl px-3 py-2 w-full"
          >
            <option value="All">All listing statuses</option>
            <option value="Active">Active</option>
            <option value="Hidden">Hidden</option>
            <option value="Suspended">Suspended</option>
          </select>
        </label>
      </div>

      <div className="bg-white rounded-3xl border border-[#E8D8C5] shadow-xs overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs border-collapse">
            <thead>
              <tr className="border-b border-[#E8D8C5] text-[#647168] font-bold uppercase text-[10px] tracking-wider bg-[#F8EADC]">
                <th className="py-4 px-6">Property</th>
                <th className="py-4 px-6">Owner</th>
                <th className="py-4 px-6">Owner verification</th>
                <th className="py-4 px-6">Moderation</th>
                <th className="py-4 px-6">Listing</th>
                <th className="py-4 px-6 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {properties.map((property) => (
                <tr key={property.id} data-testid={`property-row-${property.id}`} className="hover:bg-gray-50/50">
                  <td className="py-4 px-6">
                    <div className="flex items-center gap-3">
                      {property.images?.[0] ? (
                        <img
                          src={property.images[0]}
                          alt={`${property.name} property`}
                          className="w-10 h-10 rounded-xl object-cover border"
                        />
                      ) : (
                        <span className="w-10 h-10 rounded-xl border bg-[#F8EADC] flex items-center justify-center">
                          <Building className="w-4 h-4 text-[#647168]" />
                        </span>
                      )}
                      <div>
                        <div className="font-bold text-[#09251C] text-sm">{property.name}</div>
                        <div className="text-[11px] text-[#647168]">{property.address}</div>
                      </div>
                    </div>
                  </td>
                  <td className="py-4 px-6">
                    <div className="font-semibold text-[#09251C]">{property.ownerName}</div>
                    <div className="text-[10px] text-[#647168]">{property.ownerEmail}</div>
                  </td>
                  <td className="py-4 px-6"><Badge status={property.verificationStatus || 'Unknown'} /></td>
                  <td className="py-4 px-6">
                    <Badge status={property.moderationStatus || 'PENDING'} />
                    {property.moderationReason && (
                      <p className="mt-1 max-w-48 text-[10px] text-rose-700">{property.moderationReason}</p>
                    )}
                  </td>
                  <td className="py-4 px-6"><Badge status={property.status} /></td>
                  <td className="py-4 px-6 text-right">
                    <div className="flex flex-wrap justify-end gap-2">
                      <button
                        type="button"
                        data-testid={`property-details-${property.id}`}
                        onClick={() => openDetails(property)}
                        className="px-3 py-1.5 rounded-xl border border-[#E8D8C5] text-[#09251C] font-semibold"
                      >
                        <Eye className="inline w-3 h-3 mr-1" /> Details
                      </button>
                      {property.moderationStatus === 'PENDING' && (
                        <>
                          <button
                            type="button"
                            onClick={() => setActionTarget({ type: 'approve', property })}
                            className="px-3 py-1.5 rounded-xl border border-emerald-200 text-emerald-700 bg-emerald-50 font-semibold"
                          >
                            Approve
                          </button>
                          <button
                            type="button"
                            onClick={() => {
                              setRejectionTarget(property);
                              setRejectionReason('');
                            }}
                            className="px-3 py-1.5 rounded-xl border border-rose-200 text-rose-600 font-semibold"
                          >
                            Reject
                          </button>
                        </>
                      )}
                      {property.moderationStatus === 'APPROVED' && (
                        <button
                          type="button"
                          onClick={() => setActionTarget({ type: 'listing', property })}
                          className={`px-3 py-1.5 rounded-xl text-xs font-semibold border ${
                            property.status === 'Active'
                              ? 'border-rose-200 text-rose-600 hover:bg-rose-50'
                              : 'border-emerald-200 text-emerald-700 bg-emerald-50 hover:bg-emerald-100'
                          }`}
                        >
                          {property.status === 'Active' ? 'Suspend listing' : 'Activate listing'}
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
              {!loading && properties.length === 0 && (
                <tr><td colSpan="6" className="py-12 text-center text-sm text-[#647168]">No properties match these filters.</td></tr>
              )}
              {loading && (
                <tr><td colSpan="6" className="py-12 text-center text-sm text-[#647168]">Loading properties...</td></tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      <ConfirmDialog
        isOpen={Boolean(actionTarget)}
        onClose={() => setActionTarget(null)}
        onConfirm={confirmAction}
        title={actionTarget?.type === 'approve'
          ? 'Approve property'
          : actionTarget?.property.status === 'Active' ? 'Suspend property listing' : 'Activate property listing'}
        message={actionTarget?.type === 'approve'
          ? `Approve "${actionTarget?.property.name}" for moderation? This will not activate the listing or verify its owner.`
          : `Change the listing status for "${actionTarget?.property.name}"?`}
        confirmText={actionTarget?.type === 'approve'
          ? 'Approve property'
          : actionTarget?.property.status === 'Active' ? 'Suspend listing' : 'Activate listing'}
        variant={actionTarget?.type === 'approve' ? 'info' : 'danger'}
        loading={actionLoading}
      />

      <Modal
        isOpen={Boolean(rejectionTarget)}
        onClose={() => setRejectionTarget(null)}
        title="Reject property"
        subtitle={rejectionTarget?.name}
      >
        <form onSubmit={submitRejection} className="space-y-4">
          <label className="block text-sm font-semibold text-[#09251C]" htmlFor="property-rejection-reason">
            Rejection reason
          </label>
          <textarea
            id="property-rejection-reason"
            required
            maxLength={500}
            value={rejectionReason}
            onChange={(event) => setRejectionReason(event.target.value)}
            rows={4}
            className="w-full rounded-xl border border-[#E8D8C5] p-3 text-sm focus:outline-none focus:ring-1 focus:ring-[#09251C]"
          />
          <p className="text-right text-xs text-[#647168]">{rejectionReason.length}/500</p>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setRejectionTarget(null)} className="rounded-xl border px-4 py-2 text-sm">
              Cancel
            </button>
            <button
              type="submit"
              disabled={actionLoading || !rejectionReason.trim()}
              className="rounded-xl bg-rose-700 px-4 py-2 text-sm font-semibold text-white disabled:opacity-50"
            >
              {actionLoading ? 'Rejecting...' : 'Reject property'}
            </button>
          </div>
        </form>
      </Modal>

      <Modal
        isOpen={Boolean(selectedProperty) || detailLoading}
        onClose={() => setSelectedProperty(null)}
        title={selectedProperty?.name || 'Property details'}
        subtitle={selectedProperty?.address}
        maxWidth="max-w-4xl"
      >
        {detailLoading && <p className="text-sm text-[#647168]">Loading property details...</p>}
        {selectedProperty && (
          <div className="space-y-6">
            {detailError && <p role="alert" className="rounded-xl bg-rose-50 p-3 text-sm text-rose-700">{detailError}</p>}
            <section className="grid gap-3 rounded-2xl bg-[#F8EADC] p-4 text-sm sm:grid-cols-2">
              <p><strong>Owner:</strong> {selectedProperty.ownerName}</p>
              <p><strong>Email:</strong> {selectedProperty.ownerEmail || 'Not provided'}</p>
              <p><strong>Phone:</strong> {selectedProperty.ownerPhone || 'Not provided'}</p>
              <p><strong>Owner verification:</strong> {selectedProperty.verificationStatus}</p>
              <p><strong>Moderation:</strong> {selectedProperty.moderationStatus}</p>
              <p><strong>Listing:</strong> {selectedProperty.status}</p>
              <p><strong>Accommodation:</strong> {selectedProperty.genderCategory || 'Not specified'}</p>
              <p><strong>Area:</strong> {selectedProperty.area || 'Not specified'}</p>
              <p><strong>Monthly rent:</strong> {selectedProperty.monthlyPrice ?? 'Not specified'}</p>
              <p><strong>Coordinates:</strong> {selectedProperty.latitude ?? 'Unavailable'}, {selectedProperty.longitude ?? 'Unavailable'}</p>
              <p><strong>Campus proximity:</strong> {selectedProperty.distanceDisplay || (selectedProperty.distanceKm == null ? 'Unavailable' : `${selectedProperty.distanceKm} km`)}</p>
              {selectedProperty.latitude != null && selectedProperty.longitude != null && (
                <p>
                  <a
                    href={`https://www.openstreetmap.org/?mlat=${selectedProperty.latitude}&mlon=${selectedProperty.longitude}#map=16/${selectedProperty.latitude}/${selectedProperty.longitude}`}
                    target="_blank"
                    rel="noreferrer"
                    className="font-bold text-[#09251C] underline"
                  >
                    View geocoded location
                  </a>
                </p>
              )}
              <p className="sm:col-span-2"><strong>Description:</strong> {selectedProperty.description || 'No description supplied.'}</p>
              {selectedProperty.moderationReason && (
                <p className="sm:col-span-2"><strong>Rejection reason:</strong> {selectedProperty.moderationReason}</p>
              )}
            </section>

            <section>
              <h2 className="mb-3 text-sm font-bold text-[#09251C]">Submitted property images</h2>
              {selectedProperty.images?.length ? (
                <div className="grid grid-cols-2 gap-3 sm:grid-cols-3">
                  {selectedProperty.images.map((image, index) => (
                    <a href={image} target="_blank" rel="noreferrer" key={image}>
                      <img src={image} alt={`${selectedProperty.name} image ${index + 1}`} className="h-40 w-full rounded-xl border object-cover" />
                    </a>
                  ))}
                </div>
              ) : <p className="text-sm text-[#647168]">No property images were submitted.</p>}
            </section>

            <section>
              <h2 className="mb-3 text-sm font-bold text-[#09251C]">Owner verification evidence</h2>
              {evidenceLoading ? <p className="text-sm text-[#647168]">Loading evidence...</p>
                : Object.keys(evidenceUrls).length ? (
                  <div className="grid gap-4 sm:grid-cols-3">
                    {Object.entries(evidenceUrls).map(([label, url]) => (
                      <a href={url} target="_blank" rel="noreferrer" key={label} className="text-xs font-semibold text-[#09251C]">
                        <img src={url} alt={label} className="mb-2 h-36 w-full rounded-xl border object-cover" />
                        {label}
                      </a>
                    ))}
                  </div>
                ) : (
                  <p className="text-sm text-[#647168]">
                    {ownerVerification ? 'No verification files were attached to the owner request.' : 'No owner verification evidence was submitted.'}
                  </p>
                )}
            </section>
          </div>
        )}
      </Modal>
    </div>
  );
};

export default PropertyAdminManagement;
