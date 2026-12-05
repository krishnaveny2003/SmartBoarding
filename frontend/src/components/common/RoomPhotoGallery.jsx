import React, { useState } from 'react';
import { Trash2 } from 'lucide-react';
import Modal from './Modal';

export const RoomPhotoGallery = ({
  images = [],
  roomLabel,
  onDeleteImage,
  deletingImageId = null,
}) => {
  const [previewImage, setPreviewImage] = useState(null);

  return (
    <>
      {images.length > 0 ? (
        <div className="flex flex-wrap gap-2">
          {images.map((image, index) => (
            <div key={image.imageId} className="relative">
              <button
                type="button"
                onClick={() => setPreviewImage(image)}
                aria-label={`Preview ${roomLabel} photo ${index + 1}`}
                className="block h-20 w-28 overflow-hidden rounded-lg border border-[#E8D8C5] bg-gray-100"
              >
                <img
                  src={image.imageUrl}
                  alt={`${roomLabel} photo ${index + 1}`}
                  className="h-full w-full object-cover"
                />
              </button>
              {onDeleteImage && (
                <button
                  type="button"
                  disabled={Boolean(deletingImageId)}
                  onClick={() => onDeleteImage(image)}
                  aria-label={`Delete ${roomLabel} photo ${index + 1}`}
                  className="absolute right-1 top-1 rounded-full bg-white/90 p-1 text-rose-700 shadow disabled:opacity-50"
                >
                  <Trash2 className="h-3.5 w-3.5" />
                </button>
              )}
            </div>
          ))}
        </div>
      ) : (
        <p className="text-xs text-[#647168]">No photos available.</p>
      )}
      <Modal
        isOpen={Boolean(previewImage)}
        onClose={() => setPreviewImage(null)}
        title={`${roomLabel} photo`}
        maxWidth="max-w-3xl"
      >
        {previewImage && (
          <img
            src={previewImage.imageUrl}
            alt={`${roomLabel} preview`}
            className="mx-auto max-h-[70vh] w-full rounded-xl object-contain"
          />
        )}
      </Modal>
    </>
  );
};

export default RoomPhotoGallery;
