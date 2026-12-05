import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useApp } from '../../context/AppContext';
import propertyService from '../../services/propertyService';
import PropertyCard from '../../components/cards/PropertyCard';
import EmptyState from '../../components/common/EmptyState';
import { Heart, ArrowRight } from 'lucide-react';

export const Favorites = () => {
  const navigate = useNavigate();
  const { favorites } = useApp();
  const [favoriteProperties, setFavoriteProperties] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    const loadFavs = async () => {
      setLoading(true);
      setError('');
      try {
        const properties = await propertyService.getFavoriteProperties();
        setFavoriteProperties(properties);
      } catch (loadError) {
        setFavoriteProperties([]);
        setError(loadError.message || 'Unable to load your saved properties.');
      } finally {
        setLoading(false);
      }
    };
    loadFavs();
  }, [favorites]);

  return (
    <div className="space-y-6 pb-16">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-black text-[#09251C] tracking-tight">
            Saved Accommodations (Wishlist)
          </h1>
          <p className="text-xs text-[#647168] mt-0.5">
            You have saved {favoriteProperties.length} boarding places for quick access
          </p>
        </div>

        {favoriteProperties.length > 0 && (
          <button
            type="button"
            onClick={() => navigate('/student/compare')}
            className="px-3.5 py-2 rounded-xl bg-[#09251C] text-white text-xs font-bold hover:bg-[#061913] transition-colors flex items-center gap-1.5 shadow-xs cursor-pointer"
          >
            Compare Saved Properties <ArrowRight className="w-3.5 h-3.5" />
          </button>
        )}
      </div>

      {error && (
        <p role="alert" className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-xs text-red-700">
          {error}
        </p>
      )}

      {loading ? (
        <div className="py-20 text-center text-xs text-[#647168]">Loading your saved wishlist...</div>
      ) : favoriteProperties.length === 0 ? (
        <EmptyState
          icon={Heart}
          title="Your wishlist is empty"
          description="Click the heart icon on any boarding property card in the discovery page to save it here for easy comparison and booking."
          actionLabel="Discover Student Boarding"
          onAction={() => navigate('/student/find')}
        />
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
          {favoriteProperties.map((property) => (
            <div key={property.id} className="relative group">
              <PropertyCard property={property} />
            </div>
          ))}
        </div>
      )}
    </div>
  );
};

export default Favorites;
