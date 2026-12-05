import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useApp } from '../../context/AppContext';
import propertyService from '../../services/propertyService';
import Button from '../../components/common/Button';
import EmptyState from '../../components/common/EmptyState';
import {
  SlidersHorizontal,
  X,
  Plus,
  Check,
  CheckCircle,
  TrendingDown,
  Navigation,
} from 'lucide-react';
import { AMENITIES_LIST } from '../../constants';

export const PropertyComparison = () => {
  const navigate = useNavigate();
  const { compareList, removeFromCompare, addToCompare, clearCompare } = useApp();
  const [allProperties, setAllProperties] = useState([]);
  const [showAddPicker, setShowAddPicker] = useState(false);

  useEffect(() => {
    const loadProps = async () => {
      const data = await propertyService.getProperties({ isPublicDiscovery: true });
      setAllProperties(data);
    };
    loadProps();
  }, []);

  if (compareList.length === 0) {
    return (
      <EmptyState
        icon={SlidersHorizontal}
        title="No Properties Selected for Comparison"
        description="Select at least two properties from the Boarding Discovery page to compare monthly rent, campus distance, and amenities side-by-side."
        actionLabel="Browse Verified Boarding"
        onAction={() => navigate('/student/find')}
      />
    );
  }

  // Calculate lowest price and shortest distance separately
  const minPriceValue = Math.min(...compareList.map((p) => p.monthlyPrice));
  const minDistanceValue = Math.min(...compareList.map((p) => p.distanceKm));

  return (
    <div className="space-y-6 pb-16">
      {/* Header and Actions */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-[#09251C] tracking-tight">
            Side-by-Side Property Comparison
          </h1>
          <p className="text-xs text-[#647168] mt-0.5">
            Comparing {compareList.length} properties. Lowest price and shortest distance are highlighted independently.
          </p>
        </div>

        <div className="flex items-center gap-2">
          {compareList.length < 4 && (
            <button
              type="button"
              onClick={() => setShowAddPicker(!showAddPicker)}
              className="px-3.5 py-2 rounded-xl bg-[#09251C] text-white text-xs font-bold hover:bg-[#061913] transition-colors flex items-center gap-1.5 cursor-pointer shadow-xs"
            >
              <Plus className="w-4 h-4" /> Add Another Property
            </button>
          )}

          <Button variant="outline" size="sm" onClick={clearCompare}>
            Clear Table
          </Button>
        </div>
      </div>

      {/* Add Property Dropdown / Selector if requested */}
      {showAddPicker && (
        <div className="p-4 bg-white rounded-2xl border border-[#E8D8C5] shadow-md space-y-3">
          <div className="text-xs font-bold text-[#09251C]">
            Select an additional property to add to comparison:
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-2">
            {allProperties
              .filter((p) => !compareList.some((c) => c.id === p.id))
              .slice(0, 6)
              .map((p) => (
                <button
                  key={p.id}
                  type="button"
                  onClick={async () => {
                    if (await addToCompare(p)) setShowAddPicker(false);
                  }}
                  className="p-2.5 rounded-xl border border-[#E8D8C5] hover:bg-[#F8EADC]/50 text-left text-xs transition-colors cursor-pointer"
                >
                  <div className="font-bold text-[#09251C] truncate">{p.name}</div>
                  <div className="text-[11px] text-[#647168]">
                    Rs. {p.monthlyPrice?.toLocaleString()} • {p.distanceKm} km
                  </div>
                </button>
              ))}
          </div>
        </div>
      )}

      {/* Professional Comparison Matrix Table */}
      <div className="bg-white rounded-3xl border border-[#E8D8C5] overflow-hidden shadow-xs overflow-x-auto">
        <table className="w-full text-left border-collapse">
          {/* Properties Header Cards */}
          <thead>
            <tr className="border-b border-[#E8D8C5] bg-[#F8EADC]">
              <th className="p-4 sm:p-6 w-48 text-xs font-bold text-[#647168] uppercase tracking-wider bg-white border-r border-[#E8D8C5]">
                Attribute
              </th>
              {compareList.map((prop) => (
                <th key={prop.id} className="p-4 sm:p-6 min-w-[240px] align-top relative border-r border-[#E8D8C5] last:border-r-0">
                  <button
                    type="button"
                    onClick={() => removeFromCompare(prop.id)}
                    className="absolute top-3 right-3 p-1 rounded-full text-[#647168] hover:text-rose-600 hover:bg-rose-50"
                    title="Remove from comparison"
                  >
                    <X className="w-4 h-4" />
                  </button>

                  <div className="space-y-2">
                    <img
                      src={prop.images?.[0] || 'https://images.unsplash.com/photo-1555854877-bab0e564b8d5?auto=format&fit=crop&w=400&q=80'}
                      alt={prop.name}
                      className="w-full h-32 object-cover rounded-xl border border-gray-100"
                    />
                    <div className="font-extrabold text-sm text-[#09251C] line-clamp-1">{prop.name}</div>
                    <div className="text-[11px] text-[#647168] truncate">{prop.nearestUniversity}</div>
                    <button
                      type="button"
                      onClick={() => navigate(`/student/properties/${prop.id}`)}
                      className="w-full py-1.5 rounded-lg bg-[#09251C] text-white text-xs font-bold hover:bg-[#061913] transition-colors"
                    >
                      View Details
                    </button>
                  </div>
                </th>
              ))}
            </tr>
          </thead>

          <tbody className="divide-y divide-gray-100 text-xs">
            {/* 1. Monthly Rent (with lowest price highlight) */}
            <tr className="hover:bg-gray-50/50">
              <td className="p-4 sm:p-5 font-bold text-[#09251C] bg-gray-50/50 border-r border-[#E8D8C5]">
                Monthly Rental (LKR)
              </td>
              {compareList.map((prop) => {
                const isLowest = prop.monthlyPrice === minPriceValue;
                return (
                  <td key={prop.id} className="p-4 sm:p-5 border-r border-[#E8D8C5] last:border-r-0">
                    <div className="flex items-center gap-2">
                      <span className="text-base font-extrabold text-[#09251C]">
                        Rs. {Number(prop.monthlyPrice).toLocaleString()}
                      </span>
                      {isLowest && (
                        <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-md bg-emerald-100 text-emerald-800 text-[10px] font-bold">
                          <TrendingDown className="w-3 h-3 text-emerald-600" /> Lowest Price
                        </span>
                      )}
                    </div>
                  </td>
                );
              })}
            </tr>

            {/* 2. Campus Distance (with shortest distance highlight) */}
            <tr className="hover:bg-gray-50/50">
              <td className="p-4 sm:p-5 font-bold text-[#09251C] bg-gray-50/50 border-r border-[#E8D8C5]">
                Campus Distance
              </td>
              {compareList.map((prop) => {
                const isShortest = prop.distanceKm === minDistanceValue;
                return (
                  <td key={prop.id} className="p-4 sm:p-5 border-r border-[#E8D8C5] last:border-r-0">
                    <div className="flex items-center gap-2">
                      <span className="font-semibold text-[#09251C]">
                        {prop.distanceDisplay || `${prop.distanceKm} km`}
                      </span>
                      {isShortest && (
                        <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-md bg-blue-100 text-blue-800 text-[10px] font-bold">
                          <Navigation className="w-3 h-3 text-blue-600" /> Shortest Distance
                        </span>
                      )}
                    </div>
                  </td>
                );
              })}
            </tr>

            {/* 3. Gender Category */}
            <tr className="hover:bg-gray-50/50">
              <td className="p-4 sm:p-5 font-bold text-[#09251C] bg-gray-50/50 border-r border-[#E8D8C5]">
                Gender Category
              </td>
              {compareList.map((prop) => (
                <td key={prop.id} className="p-4 sm:p-5 font-semibold text-[#09251C] border-r border-[#E8D8C5] last:border-r-0">
                  {prop.genderCategory}
                </td>
              ))}
            </tr>

            {/* 4. Verification Status */}
            <tr className="hover:bg-gray-50/50">
              <td className="p-4 sm:p-5 font-bold text-[#09251C] bg-gray-50/50 border-r border-[#E8D8C5]">
                Verification Status
              </td>
              {compareList.map((prop) => (
                <td key={prop.id} className="p-4 sm:p-5 border-r border-[#E8D8C5] last:border-r-0">
                  <span className="inline-flex items-center gap-1 text-[11px] font-bold text-emerald-800 bg-emerald-50 px-2 py-0.5 rounded-full border border-emerald-200">
                    <CheckCircle className="w-3.5 h-3.5 text-emerald-600" /> CEB Verified
                  </span>
                </td>
              ))}
            </tr>

            {/* 5. Rating & Reviews */}
            <tr className="hover:bg-gray-50/50">
              <td className="p-4 sm:p-5 font-bold text-[#09251C] bg-gray-50/50 border-r border-[#E8D8C5]">
                Student Rating
              </td>
              {compareList.map((prop) => (
                <td key={prop.id} className="p-4 sm:p-5 border-r border-[#E8D8C5] last:border-r-0">
                  <div className="font-bold text-[#09251C]">
                    ⭐ {prop.rating ?? '—'} <span className="text-[#647168] font-normal">({prop.reviewCount || 0} reviews)</span>
                  </div>
                </td>
              ))}
            </tr>

            {/* 6. Available Beds */}
            <tr className="hover:bg-gray-50/50">
              <td className="p-4 sm:p-5 font-bold text-[#09251C] bg-gray-50/50 border-r border-[#E8D8C5]">
                Available Beds
              </td>
              {compareList.map((prop) => {
                const totalAvail = prop.rooms
                  ? prop.rooms.reduce((acc, r) => acc + (r.availableBeds || 0), 0)
                  : 1;
                return (
                  <td key={prop.id} className="p-4 sm:p-5 font-semibold text-[#09251C] border-r border-[#E8D8C5] last:border-r-0">
                    {totalAvail} {totalAvail === 1 ? 'bed' : 'beds'} open
                  </td>
                );
              })}
            </tr>

            {/* 7. Facilities Checklist Row by Row */}
            {AMENITIES_LIST.map((amenity) => (
              <tr key={amenity} className="hover:bg-gray-50/50">
                <td className="p-3 sm:p-4 text-[#647168] bg-gray-50/30 border-r border-[#E8D8C5]">
                  {amenity}
                </td>
                {compareList.map((prop) => {
                  const hasAmenity = prop.amenities && prop.amenities.includes(amenity);
                  return (
                    <td key={prop.id} className="p-3 sm:p-4 text-center border-r border-[#E8D8C5] last:border-r-0">
                      {hasAmenity ? (
                        <div className="w-5 h-5 rounded-full bg-emerald-100 text-emerald-700 flex items-center justify-center mx-auto">
                          <Check className="w-3.5 h-3.5" />
                        </div>
                      ) : (
                        <span className="text-gray-300 font-bold">—</span>
                      )}
                    </td>
                  );
                })}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
};

export default PropertyComparison;
