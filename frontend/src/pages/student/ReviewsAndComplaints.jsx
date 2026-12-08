import React, { useState, useEffect } from 'react';
import { useAuth } from '../../context/AuthContext';
import reviewService from '../../services/reviewService';
import complaintService from '../../services/complaintService';
import bookingService from '../../services/bookingService';
import StarRating from '../../components/common/StarRating';
import Badge from '../../components/common/Badge';
import Button from '../../components/common/Button';
import Modal from '../../components/common/Modal';
import EmptyState from '../../components/common/EmptyState';
import FieldError from '../../components/common/FieldError';
import { validateTextLength, isNumberInRange, validateFile, getApiFieldErrors, getApiErrorMessage } from '../../utils/validation';
import {
  MessageSquare,
  AlertTriangle,
  Star,
  Plus,
  Clock,
  Pencil,
  Trash2,
} from 'lucide-react';

export const ReviewsAndComplaints = () => {
  const { user } = useAuth();
  const [activeTab, setActiveTab] = useState('reviews'); // 'reviews' | 'complaints'
  const [reviews, setReviews] = useState([]);
  const [complaints, setComplaints] = useState([]);
  const [eligibleBookings, setEligibleBookings] = useState([]);
  const [complaintProperties, setComplaintProperties] = useState([]);
  const [complaintPropertyId, setComplaintPropertyId] = useState('');

  // Review Form Modal
  const [reviewModalOpen, setReviewModalOpen] = useState(false);
  const [editingReviewId, setEditingReviewId] = useState(null);
  const [selectedBookingId, setSelectedBookingId] = useState('');
  const [rating, setRating] = useState(5);
  const [reviewTitle, setReviewTitle] = useState('');
  const [reviewComment, setReviewComment] = useState('');
  const [reviewSubmitting, setReviewSubmitting] = useState(false);
  const [reviewErrors, setReviewErrors] = useState({});
  const [complaintErrors, setComplaintErrors] = useState({});

  // Complaint Form Modal
  const [complaintModalOpen, setComplaintModalOpen] = useState(false);
  const [complaintCategory, setComplaintCategory] = useState('Maintenance');
  const [complaintTitle, setComplaintTitle] = useState('');
  const [complaintDescription, setComplaintDescription] = useState('');
  const [complaintSubmitting, setComplaintSubmitting] = useState(false);
  const [complaintEvidence, setComplaintEvidence] = useState(null);
  const downloadComplaintEvidence = async (complaintId, evidence) => {
    try {
      const blob = await complaintService.downloadEvidence(complaintId, evidence.objectPath);
      const url = URL.createObjectURL(blob);
      window.open(url, '_blank', 'noopener,noreferrer');
      setTimeout(() => URL.revokeObjectURL(url), 30000);
    } catch (error) {
      alert(error.message);
    }
  };

  const loadData = async () => {
    try {
      const [myReviews, userComplaints, userBookings] = await Promise.all([
        reviewService.getMyReviews(),
        complaintService.getMyComplaints(),
        bookingService.getBookings(),
      ]);
      const propertyNames = new Map(
        userBookings
          .filter((booking) => booking.propertyId && booking.propertyName)
          .map((booking) => [booking.propertyId, booking.propertyName]),
      );
      setReviews(myReviews.map((review) => ({
        ...review,
        propertyName: propertyNames.get(review.propertyId) || 'Boarding property',
      })));
      setComplaints(userComplaints);

      // The backend performs the authoritative COMPLETED booking eligibility check.
      const eligible = userBookings.filter(
        (b) => String(b.status || '').trim().toUpperCase() === 'COMPLETED'
      );
      setEligibleBookings(eligible);
      const propertyById = new Map(
        userBookings
          .filter((booking) => booking.propertyId && booking.propertyName)
          .map((booking) => [booking.propertyId, {
            id: booking.propertyId,
            name: booking.propertyName,
          }]),
      );
      const nextComplaintProperties = Array.from(propertyById.values());
      setComplaintProperties(nextComplaintProperties);
      setComplaintPropertyId((current) => (
        nextComplaintProperties.some((property) => property.id === current)
          ? current
          : nextComplaintProperties[0]?.id || ''
      ));
      if (eligible.length > 0) {
        setSelectedBookingId(eligible[0].id);
      }
    } catch (err) {
      console.error(err);
    }
  };

  useEffect(() => {
    loadData();
  }, [user]);

  const handleSubmitReview = async (e) => {
    e.preventDefault();
    if (reviewSubmitting) return;
    setReviewErrors({});
    const nextErrors = {};
    if (!editingReviewId && !selectedBookingId) nextErrors.bookingId = 'Select an eligible boarding stay.';
    if (!isNumberInRange(rating, 1, 5)) nextErrors.rating = 'Rating must be between 1 and 5.';
    const titleError = validateTextLength(reviewTitle, { required: true, max: 150, label: 'Review headline' });
    if (titleError) nextErrors.title = titleError;
    const commentError = validateTextLength(reviewComment, { required: true, max: 3000, label: 'Review feedback' });
    if (commentError) nextErrors.comment = commentError;
    if (Object.keys(nextErrors).length) { setReviewErrors(nextErrors); return; }
    const targetBooking = editingReviewId
      ? null
      : eligibleBookings.find((b) => b.id === selectedBookingId);
    if (!editingReviewId && !targetBooking) return;

    setReviewSubmitting(true);
    try {
      if (editingReviewId) {
        await reviewService.updateReview(editingReviewId, {
          rating,
          title: reviewTitle,
          comment: reviewComment,
        });
      } else {
        await reviewService.submitReview({
          bookingId: targetBooking.id,
          propertyId: targetBooking.propertyId,
          rating,
          title: reviewTitle,
          comment: reviewComment,
        });
      }

      setReviewModalOpen(false);
      setEditingReviewId(null);
      setReviewTitle('');
      setReviewComment('');
      loadData();
    } catch (err) {
      const mapped = getApiFieldErrors(err);
      setReviewErrors(mapped);
      if (!Object.keys(mapped).length) setReviewErrors({ general: getApiErrorMessage(err, 'Unable to submit review.') });
    } finally {
      setReviewSubmitting(false);
    }
  };

  const handleEditReview = (review) => {
    setEditingReviewId(review.id);
    setRating(review.rating);
    setReviewTitle(review.title || '');
    setReviewComment(review.comment || '');
    setReviewModalOpen(true);
  };

  const handleDeleteReview = async (reviewId) => {
    if (!window.confirm('Delete this review?')) return;
    try {
      await reviewService.deleteReview(reviewId);
      await loadData();
    } catch (err) {
      const mapped = getApiFieldErrors(err);
      setComplaintErrors(mapped);
      if (!Object.keys(mapped).length) setComplaintErrors({ general: getApiErrorMessage(err, 'Unable to submit complaint.') });
    }
  };

  const handleSubmitComplaint = async (e) => {
    e.preventDefault();
    if (complaintSubmitting) return;
    setComplaintErrors({});
    const nextErrors = {};
    const titleError = validateTextLength(complaintTitle, { required: true, max: 150, label: 'Complaint title' });
    if (titleError) nextErrors.title = titleError;
    const descriptionError = validateTextLength(complaintDescription, { required: true, min: 10, max: 5000, label: 'Complaint description' });
    if (descriptionError) nextErrors.description = descriptionError;
    if (complaintEvidence) {
      const evidenceError = validateFile(complaintEvidence);
      if (evidenceError) nextErrors.evidence = evidenceError;
    }
    if (Object.keys(nextErrors).length) { setComplaintErrors(nextErrors); return; }
    setComplaintSubmitting(true);
    try {
      const selectedProperty = complaintProperties.find(
        (property) => property.id === complaintPropertyId,
      );

      const submitted = await complaintService.submitComplaint({
        category: complaintCategory,
        targetName: selectedProperty?.name || 'General Complaint',
        targetId: selectedProperty?.id || null,
        title: complaintTitle,
        description: complaintDescription,
      });
      if (complaintEvidence) {
        await complaintService.uploadEvidence(submitted.id, complaintEvidence);
      }

      setComplaintModalOpen(false);
      setComplaintTitle('');
      setComplaintDescription('');
      setComplaintEvidence(null);
      loadData();
    } catch (err) {
      alert(err.message);
    } finally {
      setComplaintSubmitting(false);
    }
  };

  return (
    <div className="space-y-6 pb-16">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-[#09251C] tracking-tight">
            Reviews & Complaint Management
          </h1>
          <p className="text-xs text-[#647168] mt-0.5">
            Submit verified feedback on your university stays and track grievance resolutions
          </p>
        </div>

        <div className="flex items-center gap-2">
          {activeTab === 'reviews' ? (
            <Button
              variant="primary"
              size="sm"
              icon={Plus}
              onClick={() => {
                setEditingReviewId(null);
                setReviewModalOpen(true);
              }}
              disabled={eligibleBookings.length === 0}
              title={eligibleBookings.length === 0 ? 'Requires a completed stay' : ''}
            >
              Write Review
            </Button>
          ) : (
            <Button
              variant="dangerOutline"
              size="sm"
              icon={AlertTriangle}
              onClick={() => setComplaintModalOpen(true)}
            >
              File a Complaint
            </Button>
          )}
        </div>
      </div>

      {/* Tab Switcher */}
      <div className="flex border-b border-[#E8D8C5] gap-4">
        <button
          type="button"
          onClick={() => setActiveTab('reviews')}
          className={`pb-3 text-xs font-bold flex items-center gap-2 border-b-2 transition-all cursor-pointer ${
            activeTab === 'reviews'
              ? 'border-[#09251C] text-[#09251C]'
              : 'border-transparent text-[#647168] hover:text-[#09251C]'
          }`}
        >
          <Star className="w-4 h-4 text-[#A55704]" />
          <span>My Verified Reviews ({reviews.length})</span>
        </button>

        <button
          type="button"
          onClick={() => setActiveTab('complaints')}
          className={`pb-3 text-xs font-bold flex items-center gap-2 border-b-2 transition-all cursor-pointer ${
            activeTab === 'complaints'
              ? 'border-[#09251C] text-[#09251C]'
              : 'border-transparent text-[#647168] hover:text-[#09251C]'
          }`}
        >
          <AlertTriangle className="w-4 h-4 text-rose-500" />
          <span>My Complaints & Reports ({complaints.length})</span>
        </button>
      </div>

      {/* Tab 1: Reviews */}
      {activeTab === 'reviews' && (
        <div className="space-y-4">
          {eligibleBookings.length === 0 && (
            <div className="p-4 rounded-2xl bg-amber-50 border border-amber-200/80 text-amber-900 text-xs flex items-start gap-3">
              <Clock className="w-4 h-4 text-[#A55704] shrink-0 mt-0.5" />
              <div>
                <strong>Eligibility Notice:</strong> To ensure genuine student feedback and prevent false claims, reviews can only be submitted after a <strong>Completed</strong> stay.
              </div>
            </div>
          )}

          {reviews.length === 0 ? (
            <EmptyState
              icon={Star}
              title="No reviews submitted yet"
              description="Share your experience about study environment, Wi-Fi reliability, and owner hospitality once your booking is confirmed."
            />
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              {reviews.map((rev) => (
                <div key={rev.id} className="bg-white rounded-2xl p-5 border border-[#E8D8C5] shadow-xs space-y-2">
                  <div className="flex items-center justify-between">
                    <span className="font-bold text-xs text-[#09251C]">{rev.propertyName}</span>
                    <StarRating rating={rev.rating} />
                  </div>
                  {rev.title && <h4 className="text-xs font-bold text-[#09251C]">{rev.title}</h4>}
                  <p className="text-xs text-[#647168] leading-relaxed">{rev.comment}</p>
                  <div className="pt-2 border-t border-gray-100 flex items-center justify-between text-[10px] text-[#647168]">
                    <span>Verified Academic Stay</span>
                    <span>{new Date(rev.createdAt).toLocaleDateString()}</span>
                  </div>
                  <div className="flex justify-end gap-2">
                    <button
                      type="button"
                      onClick={() => handleEditReview(rev)}
                      className="inline-flex items-center gap-1 rounded-lg border border-[#E8D8C5] px-2.5 py-1.5 text-[11px] font-semibold text-[#09251C]"
                    >
                      <Pencil className="h-3 w-3" /> Edit
                    </button>
                    <button
                      type="button"
                      onClick={() => handleDeleteReview(rev.id)}
                      className="inline-flex items-center gap-1 rounded-lg border border-rose-200 px-2.5 py-1.5 text-[11px] font-semibold text-rose-700"
                    >
                      <Trash2 className="h-3 w-3" /> Delete
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {/* Tab 2: Complaints */}
      {activeTab === 'complaints' && (
        <div className="space-y-4">
          {complaints.length === 0 ? (
            <EmptyState
              icon={MessageSquare}
              title="No complaints filed"
              description="If you experience maintenance failures, quiet hour disruptions, or utility overcharging, you can file a formal complaint tracked by platform administrators."
            />
          ) : (
            <div className="space-y-3">
              {complaints.map((c) => (
                <div key={c.id} className="bg-white rounded-2xl p-5 border border-[#E8D8C5] shadow-xs space-y-3">
                  <div className="flex items-center justify-between">
                    <div className="flex items-center gap-2">
                      <span className="font-mono text-xs font-bold text-[#647168]">{c.complaintNumber}</span>
                      <span className="text-xs font-bold px-2 py-0.5 rounded-md bg-[#F8EADC] border border-[#E8D8C5] text-[#09251C]">
                        {c.category}
                      </span>
                    </div>
                    <Badge status={c.status} />
                  </div>

                  <div>
                    <h4 className="text-sm font-bold text-[#09251C]">{c.title}</h4>
                    <p className="text-xs text-[#647168] mt-1 leading-relaxed">{c.description}</p>
                  </div>

                  {c.evidence?.length > 0 && (
                    <div className="flex flex-wrap gap-2">
                      {c.evidence.map((evidence, index) => (
                        <button
                          type="button"
                          key={`${evidence.objectPath}-${index}`}
                          onClick={() => downloadComplaintEvidence(c.id, evidence)}
                          className="rounded-lg border border-[#E8D8C5] px-2.5 py-1.5 text-[11px] font-semibold text-[#09251C]"
                        >
                          View evidence {index + 1}
                        </button>
                      ))}
                    </div>
                  )}

                  {c.resolutionNotes && (
                    <div className="p-3 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-900 text-xs">
                      <strong>Administrator Resolution Notes:</strong> {c.resolutionNotes}
                    </div>
                  )}

                  {c.status === 'Resolution Submitted' && (
                    <div className="flex flex-wrap gap-2">
                      <Button
                        variant="primary"
                        size="sm"
                        onClick={async () => {
                          try {
                            await complaintService.submitFeedback(c.id, true, 'The issue has been resolved.');
                            loadData();
                          } catch (error) { alert(error.message); }
                        }}
                      >
                        Confirm Resolution
                      </Button>
                      <Button
                        variant="dangerOutline"
                        size="sm"
                        onClick={async () => {
                          const notes = window.prompt('Describe why the issue remains unresolved.');
                          if (!notes) return;
                          try {
                            await complaintService.submitFeedback(c.id, false, notes);
                            loadData();
                          } catch (error) { alert(error.message); }
                        }}
                      >
                        Report Not Resolved
                      </Button>
                    </div>
                  )}

                  {(c.status === 'Completed' || c.status === 'Reopened') && (
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={async () => {
                        const reason = window.prompt('Describe the recurrence or unresolved issue.');
                        if (!reason) return;
                        try {
                          await complaintService.reopenComplaint(c.id, reason);
                          loadData();
                        } catch (error) { alert(error.message); }
                      }}
                    >
                      Reopen Complaint
                    </Button>
                  )}

                  <div className="text-[10px] text-[#647168] pt-1">
                    Filed on {new Date(c.submittedAt).toLocaleDateString()} against {c.targetName}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {/* Review Submission Modal */}
      <Modal
        isOpen={reviewModalOpen}
        onClose={() => {
          setReviewModalOpen(false);
          setEditingReviewId(null);
        }}
        title={editingReviewId ? 'Edit Your Review' : 'Submit Verified Review'}
        subtitle="Your review will help fellow university students choose accommodation"
        maxWidth="max-w-md"
      >
        <form onSubmit={handleSubmitReview} className="space-y-4 text-xs">
          {!editingReviewId && (
          <div>
            <label className="block font-bold text-[#09251C] mb-1">Eligible Boarding Stay *</label>
            <select
              value={selectedBookingId}
              onChange={(e) => setSelectedBookingId(e.target.value)}
              className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] focus:ring-1 focus:ring-[#09251C] cursor-pointer"
            >
              {eligibleBookings.map((b) => (
                <option key={b.id} value={b.id}>
                  {b.propertyName} ({b.roomNumber})
                </option>
              ))}
            </select>
          </div>
          )}

          <div>
            <label className="block font-bold text-[#09251C] mb-1">Star Rating (1 to 5) *</label>
            <div className="p-2 bg-[#F8EADC] rounded-xl border border-[#E8D8C5] inline-block">
              <StarRating
                rating={rating}
                interactive={true}
                onChange={(r) => setRating(r)}
                size="w-6 h-6"
              />
            </div>
          </div>

          <div>
            <label className="block font-bold text-[#09251C] mb-1">Review Headline *</label>
            <input
              type="text"
              required
              value={reviewTitle}
              onChange={(e) => setReviewTitle(e.target.value)}
              placeholder="e.g. Great study environment, quiet & safe"
              className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] focus:ring-1 focus:ring-[#09251C]"
            />
          </div>

          <div>
            <label className="block font-bold text-[#09251C] mb-1">Detailed Feedback *</label>
            <textarea
              required
              rows="4"
              value={reviewComment}
              onChange={(e) => setReviewComment(e.target.value)}
              placeholder="Mention Wi-Fi speed, distance to campus, bathroom cleanliness, owner kindness..."
              className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] focus:ring-1 focus:ring-[#09251C]"
            />
          </div>

          <div className="flex justify-end gap-2 pt-2 border-t border-[#E8D8C5]">
            <Button variant="outline" size="sm" onClick={() => {
              setReviewModalOpen(false);
              setEditingReviewId(null);
            }}>
              Cancel
            </Button>
            <Button type="submit" variant="primary" size="sm" loading={reviewSubmitting}>
              {editingReviewId ? 'Save Changes' : 'Publish Review'}
            </Button>
          </div>
        </form>
      </Modal>

      {/* Complaint Submission Modal */}
      <Modal
        isOpen={complaintModalOpen}
        onClose={() => setComplaintModalOpen(false)}
        title="Submit Grievance / Complaint"
        subtitle="Formal issue report tracked by university platform administrators"
        maxWidth="max-w-md"
      >
        <form onSubmit={handleSubmitComplaint} className="space-y-4 text-xs">
          <div>
            <label className="block font-bold text-[#09251C] mb-1">Complaint Category *</label>
            <select
              value={complaintCategory}
              onChange={(e) => setComplaintCategory(e.target.value)}
              className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] focus:ring-1 focus:ring-[#09251C]"
            >
              <option value="Maintenance">Water / Electricity / Wi-Fi Maintenance</option>
              <option value="House Rules / Quiet Hours">Quiet Hours / Excessive Noise</option>
              <option value="Overcharging">Sub-meter or Utility Overcharging</option>
              <option value="Safety & Security">Safety & Door Lock Concerns</option>
              <option value="Owner Conduct">Unprofessional Owner Conduct</option>
            </select>
          </div>

          <div>
            <label className="block font-bold text-[#09251C] mb-1">Relevant Boarding Property</label>
            <select
              value={complaintPropertyId}
              onChange={(e) => setComplaintPropertyId(e.target.value)}
              className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] focus:ring-1 focus:ring-[#09251C]"
            >
              <option value="">General complaint</option>
              {complaintProperties.map((property) => (
                <option key={property.id} value={property.id}>{property.name}</option>
              ))}
            </select>
          </div>

          <div>
            <label className="block font-bold text-[#09251C] mb-1">Complaint Title *</label>
            <input
              type="text"
              required
              value={complaintTitle}
              onChange={(e) => setComplaintTitle(e.target.value)}
              placeholder="e.g. Low water pressure in common bathroom"
              className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] focus:ring-1 focus:ring-[#09251C]"
            />
          </div>

          <div>
            <label className="block font-bold text-[#09251C] mb-1">Detailed Description *</label>
            <textarea
              required
              rows="4"
              value={complaintDescription}
              onChange={(e) => setComplaintDescription(e.target.value)}
              placeholder="Provide exact dates, times, and details of the issue..."
              className="w-full px-3 py-2 text-xs rounded-xl border border-[#E8D8C5] focus:ring-1 focus:ring-[#09251C]"
            />
          </div>

          <div>
            <label className="block font-bold text-[#09251C] mb-1">Supporting Image (optional)</label>
            <input
              type="file"
              accept="image/jpeg,image/png,image/webp"
              onChange={(event) => setComplaintEvidence(event.target.files?.[0] || null)}
              className="w-full text-xs"
            />
          </div>

          <div className="flex justify-end gap-2 pt-2 border-t border-[#E8D8C5]">
            <Button variant="outline" size="sm" onClick={() => setComplaintModalOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" variant="danger" size="sm" loading={complaintSubmitting}>
              Submit Complaint
            </Button>
          </div>
        </form>
      </Modal>
    </div>
  );
};

export default ReviewsAndComplaints;
