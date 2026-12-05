package com.example.smartboarding.property.search;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.time.Instant;
import java.util.Date;
import java.util.Objects;
import java.util.regex.Pattern;

import org.bson.Document;
import org.bson.types.Decimal128;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.BasicQuery;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import com.example.smartboarding.facility.FacilityService;
import com.example.smartboarding.property.GenderPreference;
import com.example.smartboarding.property.Property;
import com.example.smartboarding.property.PropertyService;
import com.example.smartboarding.property.PropertyStatus;
import com.example.smartboarding.property.dto.PropertyResponse;
import com.example.smartboarding.property.dto.PropertySearchPageResponse;
import com.example.smartboarding.room.Room;
import com.example.smartboarding.security.UserPrincipal;

@Service
public class PropertySearchService {
	private static final int DEFAULT_PAGE_SIZE = 12;
	private static final int MAX_PAGE_SIZE = 50;
	private static final List<String> ACTIVE_BOOKING_STATUSES =
			List.of("PENDING", "APPROVED", "CONFIRMED", "CHECKED_IN");
	private static final double EARTH_RADIUS_KM = 6371.0088;

	private final MongoTemplate mongoTemplate;
	private final FacilityService facilityService;
	private final PropertyService propertyService;

	public PropertySearchService(
			MongoTemplate mongoTemplate,
			FacilityService facilityService,
			PropertyService propertyService) {
		this.mongoTemplate = mongoTemplate;
		this.facilityService = facilityService;
		this.propertyService = propertyService;
	}

	public PropertySearchPageResponse search(Map<String, String> filters, UserPrincipal principal) {
		var queryFilters = filters == null ? Map.<String, String>of() : filters;
		var page = integerFilter(queryFilters.get("page"), 0, 0, Integer.MAX_VALUE, "page");
		var size = integerFilter(queryFilters.get("size"), DEFAULT_PAGE_SIZE, 1, MAX_PAGE_SIZE, "size");
		var requestedMinAvailableBeds = integerFilter(
				queryFilters.get("minAvailableBeds"), null, 1, 1000, "minAvailableBeds");
		var origin = searchOrigin(queryFilters);
		var maximumDistance = doubleFilter(queryFilters.get("maxDistance"));
		var minimumPricePerBed = decimalFilter(queryFilters.get("minPricePerBed"), "minimum price per bed");
		var maximumPricePerBed = decimalFilter(queryFilters.get("maxPricePerBed"), "maximum price per bed");
		if (minimumPricePerBed != null && maximumPricePerBed != null
				&& minimumPricePerBed.compareTo(maximumPricePerBed) > 0) {
			throw new IllegalArgumentException("Minimum price per bed cannot exceed maximum price per bed.");
		}
		validateRatingFilters(queryFilters);
		var sortByRoomPrice = "price-per-bed-asc".equalsIgnoreCase(queryFilters.get("sortBy"));
		var minAvailableBeds = requestedMinAvailableBeds != null
				? requestedMinAvailableBeds
				: minimumPricePerBed != null || maximumPricePerBed != null || sortByRoomPrice ? 1 : null;

		if (!mongoTemplate.collectionExists("properties")) {
			return emptyPage(page, size);
		}

		var publicOwnerIds = findEligibleOwnerIds();
		if (publicOwnerIds.isEmpty()) {
			return emptyPage(page, size);
		}

		var match = buildMatch(queryFilters, publicOwnerIds, origin, maximumDistance);
		var sort = sortFor(queryFilters.get("sortBy"), origin != null);
		var result = minAvailableBeds == null && origin == null
				&& minimumPricePerBed == null && maximumPricePerBed == null && !sortByRoomPrice
				? findPage(match, sort, page, size)
				: findAggregatedPage(
						match, queryFilters, sort, page, size, minAvailableBeds, origin, maximumDistance,
						minimumPricePerBed, maximumPricePerBed, sortByRoomPrice);
		var responses = propertyService.getPublicResponses(result.properties());
		if (origin != null) {
			responses = responses.stream()
					.map(response -> response.withSearchDistanceKm(
							result.searchDistancesKm().get(response.id())))
					.toList();
		}
		var totalPages = result.totalElements() == 0
				? 0 : Math.toIntExact((result.totalElements() + size - 1) / size);

		return new PropertySearchPageResponse(
				responses,
				page,
				size,
				result.totalElements(),
				totalPages,
				page == 0,
				totalPages == 0 || page >= totalPages - 1);
	}

	public List<PropertyResponse> findPublicPropertyCandidatesForComparison(String requestedName) {
		return propertyService.findPublicPropertyCandidatesForComparison(requestedName);
	}

	private List<ObjectId> findEligibleOwnerIds() {
		return propertyService.findEligiblePublicOwnerIds();
	}

	private static SearchOrigin searchOrigin(Map<String, String> filters) {
		var latitude = filters.get("latitude");
		var longitude = filters.get("longitude");
		var hasLatitude = latitude != null && !latitude.isBlank();
		var hasLongitude = longitude != null && !longitude.isBlank();
		if (!hasLatitude && !hasLongitude) {
			return null;
		}
		if (!hasLatitude || !hasLongitude) {
			throw new IllegalArgumentException("Provide both latitude and longitude for a search location.");
		}
		return new SearchOrigin(
				coordinateFilter(latitude, -90, 90, "latitude"),
				coordinateFilter(longitude, -180, 180, "longitude"));
	}

	private static Document haversineDistanceExpression(SearchOrigin origin) {
		var propertyLatitude = new Document("$degreesToRadians", "$latitude");
		var propertyLongitude = new Document("$degreesToRadians", "$longitude");
		var originLatitude = Math.toRadians(origin.latitude());
		var originLongitude = Math.toRadians(origin.longitude());
		var latitudeDifference = new Document("$subtract", List.of(originLatitude, propertyLatitude));
		var longitudeDifference = new Document("$subtract", List.of(originLongitude, propertyLongitude));
		var halfLatitudeSine = new Document("$sin", new Document("$divide", List.of(latitudeDifference, 2)));
		var halfLongitudeSine = new Document("$sin", new Document("$divide", List.of(longitudeDifference, 2)));
		var haversine = new Document("$add", List.of(
				new Document("$pow", List.of(halfLatitudeSine, 2)),
				new Document("$multiply", List.of(
						new Document("$cos", propertyLatitude),
						new Document("$cos", originLatitude),
						new Document("$pow", List.of(halfLongitudeSine, 2))))));
		var centralAngle = new Document("$asin",
				new Document("$sqrt", new Document("$min", List.of(1, haversine))));
		return new Document("$multiply", List.of(2 * EARTH_RADIUS_KM, centralAngle));
	}

	private Document buildMatch(
			Map<String, String> filters,
			Collection<ObjectId> ownerIds,
			SearchOrigin origin,
			Double maximumDistance) {
		var clauses = new ArrayList<Document>();
		clauses.add(new Document("status", PropertyStatus.ACTIVE.name()));
		clauses.add(new Document("ownerId", new Document("$in", ownerIds)));
		clauses.add(new Document("$or", List.of(
				new Document("moderationStatus", "APPROVED"),
				new Document("moderationStatus", new Document("$exists", false)))));
		if (origin != null) {
			clauses.add(new Document("latitude", new Document("$gte", -90).append("$lte", 90)));
			clauses.add(new Document("longitude", new Document("$gte", -180).append("$lte", 180)));
		}
		var keyword = textFilter(filters, "keyword");
		if (!keyword.isEmpty()) {
			clauses.add(new Document("$or", List.of(
					regexClause("propertyName", keyword),
					regexClause("description", keyword),
					regexClause("address", keyword),
					regexClause("city", keyword),
					regexClause("district", keyword),
					regexClause("nearestUniversity", keyword))));
		}
		var propertyNames = List.of("propertyName", "propertyName1", "propertyName2").stream()
				.map(key -> textFilter(filters, key))
				.filter(name -> !name.isEmpty())
				.toList();
		if (propertyNames.size() == 1) {
			clauses.add(regexClause("propertyName", propertyNames.get(0)));
		} else if (!propertyNames.isEmpty()) {
			clauses.add(new Document("$or", propertyNames.stream()
					.map(name -> regexClause("propertyName", name))
					.toList()));
		}
		var location = textFilter(filters, "location");
		if (!location.isEmpty()) {
			clauses.add(new Document("$or", List.of(
					regexClause("city", location),
					regexClause("district", location),
					regexClause("address", location))));
		}
		addRegexFilter(clauses, filters, "city", "city");
		addRegexFilter(clauses, filters, "district", "district");
		addRegexFilter(clauses, filters, "university", "nearestUniversity");

		var propertyType = textFilter(filters, "propertyType");
		if (!propertyType.isEmpty() && !propertyType.equalsIgnoreCase("all")) {
			clauses.add(new Document("propertyType", propertyType));
		}
		var roomType = textFilter(filters, "roomType");
		var roomNumber = textFilter(filters, "roomNumber");
		if (!roomType.isEmpty() || !roomNumber.isEmpty()) {
			var roomCriteria = Criteria.where("status").is("ACTIVE");
			if (!roomType.isEmpty()) {
				roomCriteria.and("type").regex(Pattern.compile(Pattern.quote(roomType), Pattern.CASE_INSENSITIVE));
			}
			if (!roomNumber.isEmpty()) {
				roomCriteria.and("roomNumber").regex(
						Pattern.compile(Pattern.quote(roomNumber), Pattern.CASE_INSENSITIVE));
			}
			var roomQuery = Query.query(roomCriteria);
			var matchingPropertyIds = mongoTemplate.find(roomQuery, Room.class).stream()
					.map(Room::getPropertyId)
					.filter(Objects::nonNull)
					.distinct()
					.toList();
			clauses.add(new Document("_id", new Document("$in", matchingPropertyIds)));
		}
		var gender = textFilter(filters, "gender");
		if (!gender.isEmpty() && !gender.equalsIgnoreCase("all")) {
			try {
				clauses.add(new Document("genderType", GenderPreference.fromFrontend(gender).name()));
			} catch (IllegalArgumentException exception) {
				throw new IllegalArgumentException("Choose a supported accommodation category.");
			}
		}

		var minimumPrice = decimalFilter(filters.get("minPrice"), "minimum price");
		var maximumPrice = decimalFilter(filters.get("maxPrice"), "maximum price");
		if (minimumPrice != null && maximumPrice != null && minimumPrice.compareTo(maximumPrice) > 0) {
			throw new IllegalArgumentException("Minimum price cannot exceed maximum price.");
		}
		if (minimumPrice != null || maximumPrice != null) {
			var rent = new Document();
			if (minimumPrice != null) {
				rent.append("$gte", new Decimal128(minimumPrice));
			}
			if (maximumPrice != null) {
				rent.append("$lte", new Decimal128(maximumPrice));
			}
			clauses.add(new Document("monthlyRent", rent));
		}

		if (origin == null && maximumDistance != null) {
			clauses.add(new Document("distanceKm", new Document("$lte", maximumDistance)));
		}

		var minimumRating = ratingFilter(filters.get("minRating"));
		if (minimumRating != null) {
			clauses.add(new Document("rating", new Document("$gte", minimumRating)));
		}

		var requestedAmenities = extractAmenityFilters(filters);
		if (!requestedAmenities.isEmpty()) {
			clauses.add(new Document("amenities",
					new Document("$all", facilityService.validateSelection(requestedAmenities))));
		}

		return new Document("$and", clauses);
	}

	private SearchResult findPage(Document match, Sort sort, int page, int size) {
		var collection = mongoTemplate.getCollection("properties");
		var totalElements = collection.countDocuments(match);
		var properties = mongoTemplate.find(
				new BasicQuery(match)
						.with(sort)
						.skip(Math.multiplyExact((long) page, size))
						.limit(size),
				Property.class);
		return new SearchResult(properties, totalElements, Map.of());
	}

	private SearchResult findAggregatedPage(
			Document match,
			Map<String, String> filters,
			Sort sort,
			int page,
			int size,
			Integer minAvailableBeds,
			SearchOrigin origin,
			Double maximumDistance,
			BigDecimal minimumPricePerBed,
			BigDecimal maximumPricePerBed,
			boolean sortByRoomPrice) {
		if ((minAvailableBeds != null || minimumPricePerBed != null || maximumPricePerBed != null)
				&& !mongoTemplate.collectionExists("rooms")) {
			return new SearchResult(List.of(), 0, Map.of());
		}

		var pipeline = new ArrayList<Document>();
		pipeline.add(new Document("$match", match));
		if (origin != null) {
			pipeline.add(new Document("$addFields",
					new Document("searchDistanceKm", haversineDistanceExpression(origin))));
			if (maximumDistance != null) {
				pipeline.add(new Document("$match",
						new Document("searchDistanceKm", new Document("$lte", maximumDistance))));
			}
		}
		if (minAvailableBeds != null || minimumPricePerBed != null || maximumPricePerBed != null
				|| sortByRoomPrice) {
			var roomPipeline = new ArrayList<Document>();
			var roomMatch = new Document("status", "ACTIVE")
					.append("$expr", new Document("$eq", List.of("$propertyId", "$$propertyId")));
			addRoomPipelineTextFilter(roomMatch, "type", filters.get("roomType"));
			addRoomPipelineTextFilter(roomMatch, "roomNumber", filters.get("roomNumber"));
			addRoomPipelinePriceFilter(roomMatch, minimumPricePerBed, maximumPricePerBed);
			if (sortByRoomPrice) {
				roomMatch.append("pricePerBed", new Document("$gt", new Decimal128(BigDecimal.ZERO)));
			}
			roomPipeline.add(new Document("$match", roomMatch));
			var hasBookings = mongoTemplate.collectionExists("bookings");
			if (hasBookings) {
				roomPipeline.add(new Document("$lookup",
						new Document("from", "bookings")
								.append("localField", "_id")
								.append("foreignField", "roomId")
								.append("pipeline", List.of(new Document("$match",
										new Document("bedId", null)
												.append("$or", List.of(
														new Document("bookingStatus",
																new Document("$in", ACTIVE_BOOKING_STATUSES)),
														new Document("status",
																new Document("$in", ACTIVE_BOOKING_STATUSES)))))))
								.append("as", "activeBookings")));
			}
			var reservationExpiryMissing = new Document("$eq", List.of(
					new Document("$ifNull", List.of("$$reservation.expiresAt", false)), false));
			var reservationExpiryIsFuture = new Document("$gt", List.of(
					"$$reservation.expiresAt", Date.from(Instant.now())));
			var activeReservationCondition = new Document("$or",
					List.of(reservationExpiryMissing, reservationExpiryIsFuture));
			var activeBedReservations = new Document("$filter",
					new Document("input", new Document("$ifNull", List.of("$bedReservations", List.of())))
							.append("as", "reservation")
							.append("cond", activeReservationCondition));
			var reservedBedIds = new Document("$setUnion", List.of(
					new Document("$map", new Document("input", activeBedReservations)
							.append("as", "reservation")
							.append("in", "$$reservation.bedId")),
					List.of()));
			var assignedBookings = new Document("$size", reservedBedIds);
			var unassignedBookings = hasBookings ? new Document("$size", "$activeBookings") : 0;
			var occupiedBeds = new Document("$add", List.of(assignedBookings, unassignedBookings));
			roomPipeline.add(new Document("$addFields",
					new Document("derivedAvailableBeds",
							new Document("$max", List.of(0,
									new Document("$subtract", List.of(
											new Document("$ifNull", List.of("$totalBeds", 0)),
											occupiedBeds)))))));
			roomPipeline.add(new Document("$addFields", new Document("availableRoomPrice",
					new Document("$cond", Arrays.asList(
							new Document("$and", List.of(
									new Document("$gt", List.of("$derivedAvailableBeds", 0)),
									new Document("$gt", List.of(
											new Document("$ifNull", List.of("$pricePerBed", 0)), 0)))),
							"$pricePerBed",
							null)))));
			roomPipeline.add(new Document("$group",
					new Document("_id", "$propertyId")
							.append("availableBeds", new Document("$sum", "$derivedAvailableBeds"))
							.append("matchingRooms", new Document("$sum", 1))
							.append("availableRoomPrices", new Document("$push", "$availableRoomPrice"))));
			roomPipeline.add(new Document("$addFields", new Document("minAvailablePricePerBed",
					new Document("$min", new Document("$filter",
							new Document("input", "$availableRoomPrices")
									.append("as", "price")
									.append("cond", new Document("$ne", Arrays.asList("$$price", null))))))));
			pipeline.add(new Document("$lookup", new Document("from", "rooms")
					.append("let", new Document("propertyId", "$_id"))
					.append("pipeline", roomPipeline)
					.append("as", "bedAvailability")));
			pipeline.add(new Document("$addFields", new Document("searchAvailableBeds",
					new Document("$ifNull", List.of(
							new Document("$arrayElemAt", List.of("$bedAvailability.availableBeds", 0)),
							0)))));
			if (minAvailableBeds != null) {
				pipeline.add(new Document("$match", new Document("searchAvailableBeds",
						new Document("$gte", minAvailableBeds))));
			}
			if (minimumPricePerBed != null || maximumPricePerBed != null
					|| !textFilter(filters, "roomType").isEmpty()
					|| !textFilter(filters, "roomNumber").isEmpty() || sortByRoomPrice) {
				pipeline.add(new Document("$match", new Document("bedAvailability.0.matchingRooms",
						new Document("$gt", 0))));
			}
		}

		if (sortByRoomPrice) {
			pipeline.add(new Document("$addFields", new Document("searchPricePerBed",
					new Document("$arrayElemAt", List.of("$bedAvailability.minAvailablePricePerBed", 0)))));
		}

		var sortDocument = new Document();
		sort.forEach(order -> sortDocument.append(
				order.getProperty(), order.isAscending() ? 1 : -1));
		sortDocument.append("_id", 1);

		var facet = new Document("$facet", new Document("content", List.of(
				new Document("$sort", sortDocument),
				new Document("$skip", Math.multiplyExact((long) page, size)),
				new Document("$limit", size)))
				.append("metadata", List.of(new Document("$count", "totalElements"))));
		pipeline.add(facet);
		var result = mongoTemplate.getCollection("properties").aggregate(pipeline).first();
		if (result == null) {
			return new SearchResult(List.of(), 0, Map.of());
		}

		var content = result.getList("content", Document.class, List.of());
		var ids = new ArrayList<String>();
		var searchDistancesKm = new HashMap<String, Double>();
		for (var document : content) {
			var id = document.getObjectId("_id");
			if (id != null) {
				var idValue = id.toHexString();
				ids.add(idValue);
				if (document.get("searchDistanceKm") instanceof Number distance) {
					searchDistancesKm.put(idValue, distance.doubleValue());
				}
			}
		}
		var propertiesById = new HashMap<String, Property>();
		if (!ids.isEmpty()) {
			var objectIds = ids.stream().map(ObjectId::new).toList();
			mongoTemplate.find(new BasicQuery(new Document("_id", new Document("$in", objectIds))), Property.class)
					.forEach(property -> propertiesById.put(property.getId(), property));
		}
		var properties = ids.stream().map(propertiesById::get).filter(Objects::nonNull).toList();
		var metadata = result.getList("metadata", Document.class, List.of());
		var totalElements = metadata.isEmpty()
				? 0L : ((Number) metadata.get(0).get("totalElements")).longValue();
		return new SearchResult(properties, totalElements, Map.copyOf(searchDistancesKm));
	}

	private static void addRoomPipelineTextFilter(Document match, String field, String value) {
		if (value != null && !value.isBlank()) {
			match.append(field, new Document("$regex", Pattern.quote(value.trim())).append("$options", "i"));
		}
	}

	private static void addRoomPipelinePriceFilter(
			Document match,
			BigDecimal minimumPrice,
			BigDecimal maximumPrice) {
		if (minimumPrice == null && maximumPrice == null) return;
		var price = new Document();
		if (minimumPrice != null) price.append("$gte", new Decimal128(minimumPrice));
		if (maximumPrice != null) price.append("$lte", new Decimal128(maximumPrice));
		match.append("pricePerBed", price);
	}

	private static Sort sortFor(String sortByValue, boolean hasSearchOrigin) {
		var sortBy = sortByValue == null ? "" : sortByValue.trim().toLowerCase(Locale.ROOT);
		var sort = switch (sortBy) {
			case "", "price-asc" -> Sort.by(Sort.Direction.ASC, "monthlyRent");
			case "price-per-bed-asc" -> Sort.by(Sort.Direction.ASC, "searchPricePerBed");
			case "price-desc" -> Sort.by(Sort.Direction.DESC, "monthlyRent");
			case "distance-asc" -> Sort.by(
					Sort.Direction.ASC, hasSearchOrigin ? "searchDistanceKm" : "distanceKm");
			case "newest" -> Sort.by(Sort.Direction.DESC, "createdAt");
			case "rating-desc" -> Sort.by(Sort.Direction.DESC, "rating");
			default -> throw new IllegalArgumentException("Choose a supported property sort order.");
		};
		return sort.and(Sort.by(Sort.Direction.ASC, "_id"));
	}

	private static void validateRatingFilters(Map<String, String> filters) {
		ratingFilter(filters.get("minRating"));
	}

	private static Double ratingFilter(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			var rating = Double.valueOf(value);
			if (!Double.isFinite(rating) || rating < 1 || rating > 5) {
				throw new NumberFormatException();
			}
			return rating;
		} catch (NumberFormatException exception) {
			throw new IllegalArgumentException("Minimum rating must be between 1 and 5.");
		}
	}

	private static void addRegexFilter(
			List<Document> clauses,
			Map<String, String> filters,
			String parameter,
			String field) {
		var value = textFilter(filters, parameter);
		if (!value.isEmpty() && !value.equalsIgnoreCase("all")) {
			clauses.add(regexClause(field, value));
		}
	}

	private static Document regexClause(String field, String value) {
		if (value.length() > 120) {
			throw new IllegalArgumentException("Search text must be 120 characters or fewer.");
		}
		return new Document(field, Pattern.compile(Pattern.quote(value), Pattern.CASE_INSENSITIVE));
	}

	private static String textFilter(Map<String, String> filters, String name) {
		var value = filters.get(name);
		if (value == null || value.isBlank()) {
			return "";
		}
		var trimmed = value.trim();
		if (trimmed.length() > 120) {
			throw new IllegalArgumentException(name + " must be 120 characters or fewer.");
		}
		return trimmed;
	}

	private static BigDecimal decimalFilter(String value, String label) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			var amount = new BigDecimal(value);
			if (amount.signum() < 0) {
				throw new NumberFormatException();
			}
			return amount;
		} catch (NumberFormatException exception) {
			throw new IllegalArgumentException("Enter a valid " + label + ".");
		}
	}

	private static Double doubleFilter(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			var parsed = Double.valueOf(value);
			if (!Double.isFinite(parsed) || parsed < 0) {
				throw new NumberFormatException();
			}
			return parsed;
		} catch (NumberFormatException exception) {
			throw new IllegalArgumentException("Enter a valid distance filter.");
		}
	}

	private static double coordinateFilter(String value, double minimum, double maximum, String name) {
		try {
			var parsed = Double.parseDouble(value);
			if (!Double.isFinite(parsed) || parsed < minimum || parsed > maximum) {
				throw new NumberFormatException();
			}
			return parsed;
		} catch (NumberFormatException exception) {
			throw new IllegalArgumentException(
					name + " must be between " + minimum + " and " + maximum + ".");
		}
	}

	private static Integer integerFilter(
			String value,
			Integer defaultValue,
			int minimum,
			int maximum,
			String name) {
		if (value == null || value.isBlank()) {
			return defaultValue;
		}
		try {
			var parsed = Integer.parseInt(value);
			if (parsed < minimum || parsed > maximum) {
				throw new NumberFormatException();
			}
			return parsed;
		} catch (NumberFormatException exception) {
			throw new IllegalArgumentException(
					name + " must be between " + minimum + " and " + maximum + ".");
		}
	}

	private static List<String> extractAmenityFilters(Map<String, String> filters) {
		var amenities = new ArrayList<String>();
		for (var entry : filters.entrySet()) {
			if ((entry.getKey().equals("amenities") || entry.getKey().startsWith("amenities["))
					&& entry.getValue() != null && !entry.getValue().isBlank()) {
				java.util.Arrays.stream(entry.getValue().split(","))
						.map(String::trim)
						.filter(value -> !value.isEmpty())
						.forEach(amenities::add);
			}
		}
		return List.copyOf(amenities);
	}

	private static PropertySearchPageResponse emptyPage(int page, int size) {
		return new PropertySearchPageResponse(List.of(), page, size, 0, 0, page == 0, true);
	}

	private record SearchOrigin(double latitude, double longitude) {
	}

	private record SearchResult(
			List<Property> properties,
			long totalElements,
			Map<String, Double> searchDistancesKm) {
	}
}
