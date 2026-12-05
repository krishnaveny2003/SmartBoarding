package com.example.smartboarding.ai;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

@Component
public final class AiSearchFilterParser {
	private static final String CURRENCY = "(?:lkr\\s*|rupees?\\s*|rs\\.?\\s*|₹\\s*)?";
	private static final Pattern MAX_PRICE = Pattern.compile(
			"(?i)\\b(?:under|below|less than|up to|maximum|max|budget(?:\\s+of)?|"
					+ "within(?=\\s*(?:lkr\\s*|rupees?\\s*|rs\\.?\\s*|₹)))\\s+"
					+ CURRENCY + "([\\d,]+)");
	private static final Pattern MIN_PRICE = Pattern.compile(
			"(?i)\\b(?:above|over|more than|at least|minimum|min)\\s+"
					+ CURRENCY + "([\\d,]+)");
	private static final Pattern PRICE_RANGE = Pattern.compile(
			"(?i)\\b(?:between|from)\\s+" + CURRENCY + "([\\d,]+)\\s+(?:and|to)\\s+"
					+ CURRENCY + "([\\d,]+)");
	private static final Pattern MAX_DISTANCE = Pattern.compile(
			"(?i)\\b(?:within|under|less than|no more than)\\s+(\\d+(?:\\.\\d+)?)\\s*(?:km|kilometers?)\\b");
	private static final Pattern LOCATION = Pattern.compile(
			"(?i)\\b(?:near|around|close\\s+to|in)\\s+(?:the\\s+)?([\\p{L}\\p{N}][\\p{L}\\p{N} .,'-]{0,79})");
	private static final Pattern PROPERTY_REFERENCE = Pattern.compile(
			"(?i)\\b(?:in|at)\\s+(?:the\\s+)?([\\p{L}\\p{N}][\\p{L}\\p{N} .,'-]{0,79})");
	private static final Pattern NAMED_PROPERTY = Pattern.compile(
			"(?i)\\b(?:show|find|search|list|recommend)\\s+(?:(?:me|available|student)\\s+)*"
					+ "(?:rooms?\\s+)?([\\p{L}\\p{N}][\\p{L}\\p{N}'’.-]*"
					+ "(?:\\s+[\\p{L}\\p{N}][\\p{L}\\p{N}'’.-]*){0,3}?)\\s+"
					+ "(?:boarding(?:\\s+houses?)?|accommodations?|properties|property|houses?)\\b");
	private static final Pattern PROPERTY_COMPARISON = Pattern.compile(
			"(?is)^\\s*(?:compare\\s+|show(?:\\s+me)?\\s+(?:the\\s+)?differences\\s+between\\s+"
					+ "|which\\s+(?:one\\s+)?is\\s+better\\s*,?\\s+)(.+?)\\s+"
					+ "(?:and|with|or|vs\\.?|versus)\\s+(.+?)\\s*[.!?]*\\s*$");
	private static final Pattern PROPERTY_TYPE_SUFFIX = Pattern.compile(
			"(?i)\\s+(?:boarding(?:\\s+houses?)?|accommodations?|properties|property|houses?)\\s*$");
	private static final Set<String> GENERIC_PROPERTY_PREFIXES = Set.of(
			"student", "male", "female", "boy", "boys", "girl", "girls", "mixed", "any",
			"available", "verified", "active", "cheap", "cheapest", "affordable", "budget", "nearby",
			"boarding", "house", "houses", "accommodation", "accommodations", "property", "properties");
	private static final Pattern ROOM_NUMBER = Pattern.compile(
			"(?i)\\broom\\s*(?:number|no\\.?\\s*)?#?\\s*(\\d+[a-z]?)\\b");
	private static final Pattern AVAILABLE_BED_COUNT = Pattern.compile(
			"(?i)\\b(\\d+)\\s+(?:available\\s+)?beds?\\b");
	private static final Pattern BARE_BUDGET = Pattern.compile(
			"(?i)^\\s*" + CURRENCY + "([\\d,]+)"
					+ "(?:\\s*(?:lkr|rupees?|rs\\.?))?"
					+ "(?:\\s*(?:per\\s+(?:bed|month)|monthly|/\\s*bed))?\\s*[.!?]*\\s*$");
	private static final Pattern BUDGET_UPDATE = Pattern.compile(
			"(?i)\\b(?:increase|raise|set|change|update)\\b.*?\\b(?:to|at)\\s+"
					+ CURRENCY + "([\\d,]+)(?:\\s*(?:lkr|rupees?|rs\\.?))?"
					+ "(?:\\s*(?:per\\s+bed|/\\s*bed))?");
	private static final Pattern PER_BED_UNIT = Pattern.compile(
			"(?i)(?:\\bper\\s+bed\\b|/\\s*bed\\b)");

	public Map<String, String> parse(String message, List<String> availableFacilities) {
		var filters = new LinkedHashMap<String, String>();
		filters.put("page", "0");
		filters.put("size", "5");
		filters.put("sortBy", "rating-desc");

		var normalized = message.toLowerCase(Locale.ROOT);
		var roomBudget = normalized.matches("(?s).*\\b(rooms?|beds?)\\b.*");
		var perBedPrice = roomBudget || normalized.matches("(?s).*\\bper\\s+bed\\b.*")
				|| normalized.matches("(?s).*\\bbed\\s+price\\b.*");
		var minimumPriceFilter = perBedPrice ? "minPricePerBed" : "minPrice";
		var maximumPriceFilter = perBedPrice ? "maxPricePerBed" : "maxPrice";
		var priceRange = PRICE_RANGE.matcher(message);
		if (priceRange.find()) {
			filters.put(minimumPriceFilter, priceRange.group(1).replace(",", ""));
			filters.put(maximumPriceFilter, priceRange.group(2).replace(",", ""));
		} else {
			addPriceFilter(filters, MAX_PRICE, maximumPriceFilter, message);
			addPriceFilter(filters, MIN_PRICE, minimumPriceFilter, message);
		}
		addMatch(filters, MAX_DISTANCE, "maxDistance", message);
		addLocation(filters, message);
		var comparedProperties = comparedProperties(message);
		if (comparedProperties != null) {
			filters.put("propertyName1", comparedProperties.get(0));
			filters.put("propertyName2", comparedProperties.get(1));
		}
		var propertyReference = propertyReference(message, normalized);
		if (propertyReference != null) {
			filters.put("keyword", propertyReference);
			if (propertyReference.equalsIgnoreCase(filters.get("location"))) {
				filters.remove("location");
			}
		}
		if (propertyReference == null && comparedProperties == null) {
			var namedProperty = namedProperty(message);
			if (namedProperty != null) {
				filters.put("propertyName", namedProperty);
			}
		}
		addRoomNumber(filters, message);
		addRoomType(filters, normalized);
		addGender(filters, normalized);
		addAvailableBeds(filters, normalized, message);
		addAmenities(filters, message, availableFacilities);

		if (normalized.matches("(?s).*\\b(cheapest|lowest\\s+price|most\\s+affordable)\\b.*")) {
			filters.put("sortBy", perBedPrice ? "price-per-bed-asc" : "price-asc");
		}
		return Map.copyOf(filters);
	}

	public List<String> comparisonProperties(String message) {
		return comparisonReferences(message);
	}

	public boolean isSearchQuestion(String message) {
		var normalized = message.toLowerCase(Locale.ROOT);
		var hasPropertyTopic = normalized.matches(
				"(?s).*(boarding|accommodation|property|properties|room|rooms|bed|beds|housing).*");
		var hasSearchIntent = normalized.matches(
				"(?s).*(find|search|show|list|recommend|compare|looking\\s+for|available|photos|facilities).*");
		return hasPropertyTopic && hasSearchIntent || isPropertyComparisonQuestion(message);
	}

	public boolean isPropertyComparisonQuestion(String message) {
		return comparisonReferences(message) != null || isComparisonFollowUp(message);
	}

	public boolean isComparisonFollowUp(String message) {
		var normalized = message.toLowerCase(Locale.ROOT);
		var refersToPriorProperties = normalized.matches(
				"(?s).*\\b(?:these|those)\\s+two(?:\\s+properties|\\s+boarding\\s+houses)?\\b.*")
				|| normalized.matches("(?s).*\\b(?:both\\s+of\\s+them|compare\\s+them)\\b.*");
		var comparisonIntent = normalized.matches(
				"(?s).*\\b(?:compare|comparison|differences?|better)\\b.*");
		return refersToPriorProperties && comparisonIntent;
	}

	public String perBedBudgetFollowUp(String message, String previousAssistantMessage) {
		var matcher = BARE_BUDGET.matcher(message);
		if (matcher.matches() && PER_BED_UNIT.matcher(message).find()) {
			return matcher.group(1).replace(",", "");
		}
		var updateMatcher = BUDGET_UPDATE.matcher(message);
		var hasBudgetUpdate = updateMatcher.find();
		if (!matcher.matches() && !hasBudgetUpdate) {
			return null;
		}
		var previousAssistantText = previousAssistantMessage == null
				? "" : previousAssistantMessage.toLowerCase(Locale.ROOT);
		var requestedBudget = previousAssistantText.contains("maximum price per bed")
				|| previousAssistantText.contains("max price per bed")
				|| previousAssistantText.contains("maximum budget per bed")
				|| previousAssistantText.contains("maximum amount") && previousAssistantText.contains("per bed")
				|| previousAssistantText.contains("max amount") && previousAssistantText.contains("per bed");
		var discussedPerBedBudget = previousAssistantText.contains("per bed")
				&& (previousAssistantText.contains("budget")
						|| previousAssistantText.contains("willing to pay"));
		if (hasBudgetUpdate && (requestedBudget || discussedPerBedBudget
				|| PER_BED_UNIT.matcher(message).find())) {
			return updateMatcher.group(1).replace(",", "");
		}
		return matcher.matches() && (requestedBudget || discussedPerBedBudget)
				? matcher.group(1).replace(",", "") : null;
	}

	public boolean isCheaperSearchFollowUp(String message) {
		return message.toLowerCase(Locale.ROOT).matches(
				"(?s).*\\b(cheaper|less\\s+expensive|lower\\s+priced|lowest\\s+price)\\b.*");
	}

	public boolean usesCurrentUniversity(Map<String, String> filters) {
		var university = filters.get("university");
		return university != null && university.matches("(?i)my\\s+(?:university|university\\s+campus|campus|uni)");
	}

	public Map<String, String> resolveCurrentUniversity(
			Map<String, String> filters,
			String universityName) {
		if (!usesCurrentUniversity(filters) || universityName == null || universityName.isBlank()) {
			return filters;
		}
		var resolved = new LinkedHashMap<>(filters);
		resolved.put("university", universityName.trim());
		return Map.copyOf(resolved);
	}

	public boolean asksForBookingStatus(String message) {
		return message.toLowerCase(Locale.ROOT).matches(
				"(?s).*(my\\s+(booking|bookings|reservation|reservations|payment|payments)"
						+ "|(booking|reservation|payment)\\s+(status|history|update)|check\\s+my\\s+(booking|payment)).*");
	}

	private static void addPriceFilter(
			Map<String, String> filters,
			Pattern pattern,
			String name,
			String message) {
		var matcher = pattern.matcher(message);
		if (matcher.find()) {
			filters.put(name, matcher.group(1).replace(",", ""));
		}
	}

	private static void addMatch(Map<String, String> filters, Pattern pattern, String name, String message) {
		var matcher = pattern.matcher(message);
		if (matcher.find()) filters.put(name, matcher.group(1));
	}

	private static void addLocation(Map<String, String> filters, String message) {
		var matcher = LOCATION.matcher(message);
		if (!matcher.find()) return;

		var place = matcher.group(1).split(
				"(?i)\\b(?:under|below|less than|up to|maximum|max|budget|with|and|for|"
						+ "single|double|triple|quadruple|room|bed|beds|boarding|accommodation|"
						+ "property|properties|show|find|available|within)\\b",
				2)[0].replaceAll("[\\s,.'-]+$", "").trim();
		if (place.isBlank() || place.length() > 80
				|| place.matches("(?i)^(?:room|bed)\\s*(?:number\\s*)?#?\\s*\\d.*")) return;
		var normalizedPlace = place.toLowerCase(Locale.ROOT);
		var isUniversity = normalizedPlace.contains("university")
				|| normalizedPlace.matches("my\\s+(?:campus|uni)");
		filters.put(isUniversity ? "university" : "location", place);
	}

	private static void addRoomNumber(Map<String, String> filters, String message) {
		var matcher = ROOM_NUMBER.matcher(message);
		if (matcher.find()) filters.put("roomNumber", matcher.group(1));
	}

	private static String propertyReference(String message, String normalized) {
		if (!normalized.matches("(?s).*\\b(room|rooms|bed|beds|photo|photos|picture|pictures)\\b.*")) {
			return null;
		}
		var matcher = PROPERTY_REFERENCE.matcher(message);
		while (matcher.find()) {
			var reference = matcher.group(1).split(
					"(?i)\\b(?:under|below|less than|up to|with|and|for|room|rooms|bed|beds|"
							+ "photos?|pictures?|available|show|find|compare)\\b",
					2)[0].replaceAll("[\\s,.'-]+$", "").trim();
			if (!reference.isBlank() && reference.length() <= 80
					&& !reference.matches("(?i)^(?:room|bed)\\s*\\d.*")) {
				return reference;
			}
		}
		return null;
	}

	private static String namedProperty(String message) {
		var matcher = NAMED_PROPERTY.matcher(message);
		while (matcher.find()) {
			var name = matcher.group(1).replaceAll("[\\s,.'’\\-]+$", "").trim();
			var normalizedName = name.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "");
			if (!name.isBlank() && name.length() <= 80
					&& !GENERIC_PROPERTY_PREFIXES.contains(normalizedName)) {
				return name;
			}
		}
		return null;
	}

	private static List<String> comparedProperties(String message) {
		var references = comparisonReferences(message);
		return references == null ? null : references.stream()
				.map(AiSearchFilterParser::normalizeComparedPropertyName)
				.toList();
	}

	private static List<String> comparisonReferences(String message) {
		var matcher = PROPERTY_COMPARISON.matcher(message);
		if (!matcher.matches()) {
			return null;
		}
		var first = cleanComparisonReference(matcher.group(1));
		var second = cleanComparisonReference(matcher.group(2));
		return first.isBlank() || second.isBlank() ? null : List.of(first, second);
	}

	private static String cleanComparisonReference(String phrase) {
		return phrase.trim()
				.replaceFirst("(?i)^the\\s+", "")
				.replaceAll("^[\\s,.'’\\-]+|[\\s,.'’\\-]+$", "")
				.trim();
	}

	private static String normalizeComparedPropertyName(String phrase) {
		var name = phrase.trim().replaceFirst("(?i)^the\\s+", "");
		var suffix = PROPERTY_TYPE_SUFFIX.matcher(name);
		if (suffix.find()) {
			name = name.substring(0, suffix.start());
		}
		name = name.replaceAll("^[\\s,.'’\\-]+|[\\s,.'’\\-]+$", "").trim();
		return name.replaceFirst("(?i)['’]s$", "").trim();
	}

	private static void addRoomType(Map<String, String> filters, String normalized) {
		if (normalized.matches("(?s).*\\b(single|single\\s+room)\\b.*")) {
			filters.put("roomType", "SINGLE");
		} else if (normalized.matches("(?s).*\\b(double|2[\\s-]*bed|two[\\s-]*bed)\\b.*")) {
			filters.put("roomType", "DOUBLE");
		} else if (normalized.matches("(?s).*\\b(triple|3[\\s-]*bed|three[\\s-]*bed)\\b.*")) {
			filters.put("roomType", "TRIPLE");
		} else if (normalized.matches("(?s).*\\b(4[\\s-]*bed|four[\\s-]*bed|quadruple)\\b.*")) {
			filters.put("roomType", "QUADRUPLE");
		}
	}

	private static void addGender(Map<String, String> filters, String normalized) {
		if (normalized.matches("(?s).*\\b(mixed|any)\\s+gender\\b.*")) {
			filters.put("gender", "mixed");
		} else if (normalized.matches("(?s).*\\b(girls?|female|women|ladies)\\b.*")) {
			filters.put("gender", "female");
		} else if (normalized.matches("(?s).*\\b(boys?|male|men)\\b.*")) {
			filters.put("gender", "male");
		}
	}

	private static void addAvailableBeds(Map<String, String> filters, String normalized, String message) {
		if (!normalized.matches("(?s).*\\bavailable\\b.*\\b(?:beds?|rooms?)\\b.*")) return;
		var matcher = AVAILABLE_BED_COUNT.matcher(message);
		filters.put("minAvailableBeds", matcher.find() ? matcher.group(1) : "1");
	}

	private static void addAmenities(
			Map<String, String> filters,
			String message,
			List<String> availableFacilities) {
		var normalizedMessage = compact(message);
		var matchingFacilities = new ArrayList<String>();
		for (var facility : availableFacilities) {
			if (normalizedMessage.contains(compact(facility))) {
				matchingFacilities.add(facility);
			}
		}
		if (!matchingFacilities.isEmpty()) {
			filters.put("amenities", String.join(",", matchingFacilities));
		}
	}

	private static String compact(String value) {
		return value.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "");
	}
}
