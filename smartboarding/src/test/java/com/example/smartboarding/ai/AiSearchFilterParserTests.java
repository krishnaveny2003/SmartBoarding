package com.example.smartboarding.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class AiSearchFilterParserTests {
	private final AiSearchFilterParser parser = new AiSearchFilterParser();

	@Test
	void extractsSearchFiltersForRoomsAndAvailableBeds() {
		var filters = parser.parse(
				"Show double rooms near University of Kelaniya under LKR 15,000 per bed "
						+ "with Wi-Fi and at least 2 available beds",
				List.of("Wi-Fi"));

		assertEquals("DOUBLE", filters.get("roomType"));
		assertEquals("15000", filters.get("maxPricePerBed"));
		assertEquals("University of Kelaniya", filters.get("university"));
		assertEquals("2", filters.get("minAvailableBeds"));
		assertEquals("Wi-Fi", filters.get("amenities"));
		assertTrue(parser.isSearchQuestion("Show double rooms near University of Kelaniya"));
	}

	@Test
	void appliesBudgetToRoomPriceWhenSearchingForRooms() {
		var roomSearch = parser.parse("Show available rooms under ₹300/month", List.of());
		var boardingSearch = parser.parse("Find boarding houses under LKR 15,000/month", List.of());

		assertEquals("300", roomSearch.get("maxPricePerBed"));
		assertFalse(roomSearch.containsKey("maxPrice"));
		assertEquals("15000", boardingSearch.get("maxPrice"));
		assertFalse(boardingSearch.containsKey("maxPricePerBed"));
	}

	@Test
	void extractsPerBedPriceRangesAndCurrencyVariants() {
		var range = parser.parse("Find rooms between Rs. 300 and LKR 800 per bed", List.of());
		var availableBeds = parser.parse("Show available beds within LKR 1,000", List.of());
		var lowerBudget = parser.parse("Find boarding rooms below LKR 500", List.of());
		var cheapest = parser.parse("Show the cheapest available boarding rooms", List.of());

		assertEquals("300", range.get("minPricePerBed"));
		assertEquals("800", range.get("maxPricePerBed"));
		assertEquals("1000", availableBeds.get("maxPricePerBed"));
		assertEquals("1", availableBeds.get("minAvailableBeds"));
		assertEquals("500", lowerBudget.get("maxPricePerBed"));
		assertEquals("price-per-bed-asc", cheapest.get("sortBy"));
		assertEquals("1", cheapest.get("minAvailableBeds"));
	}

	@Test
	void interpretsNumericReplyAsPerBedBudgetOnlyAfterAssistantAsked() {
		var budgetQuestion = "Could you tell me the maximum price per bed (in LKR)?";
		var amountQuestion = "Could you let me know the maximum amount you're willing to pay per bed?";

		assertEquals("500", parser.perBedBudgetFollowUp("500", budgetQuestion));
		assertEquals("300", parser.perBedBudgetFollowUp("LKR 300", amountQuestion));
		assertEquals("1500", parser.perBedBudgetFollowUp("LKR 1,500", budgetQuestion));
		assertEquals("500", parser.perBedBudgetFollowUp("LKR 500 per bed", budgetQuestion));
		assertEquals("3000", parser.perBedBudgetFollowUp("LKR 3,000 / bed", null));
		assertEquals("3000", parser.perBedBudgetFollowUp("LKR 3,000/bed", null));
		assertEquals("500", parser.perBedBudgetFollowUp(
				"500", "No rooms available within a LKR 500 per bed budget."));
		assertEquals("500", parser.perBedBudgetFollowUp("Increase it to LKR 500", budgetQuestion));
		assertEquals(null, parser.perBedBudgetFollowUp("500", "Which area do you prefer?"));
		assertEquals(null, parser.perBedBudgetFollowUp("under 500", budgetQuestion));
		assertTrue(parser.isCheaperSearchFollowUp("Show cheaper ones"));
	}

	@Test
	void resolvesMyUniversityUsingTheStudentProfile() {
		var filters = parser.parse("Find student accommodation near my university", List.of());

		assertTrue(parser.usesCurrentUniversity(filters));
		assertEquals("University of Kelaniya",
				parser.resolveCurrentUniversity(filters, " University of Kelaniya ").get("university"));
		assertEquals("University of Kelaniya",
				parser.resolveCurrentUniversity(
						parser.parse("Find accommodation near my campus", List.of()),
						"University of Kelaniya").get("university"));
		assertEquals("my university", parser.resolveCurrentUniversity(filters, null).get("university"));
	}

	@Test
	void usesPropertySearchForRoomQuestionsAndBookingStatusIntent() {
		var filters = parser.parse("What rooms and photos are available in Green Villa?", List.of());

		assertEquals("Green Villa", filters.get("keyword"));
		assertEquals("101", parser.parse("Show photos for room 101", List.of()).get("roomNumber"));
		var roomAvailability = parser.parse("How many beds are available in room 101?", List.of());
		assertFalse(roomAvailability.containsKey("keyword"));
		assertFalse(roomAvailability.containsKey("location"));
		assertTrue(parser.asksForBookingStatus("What is my booking status?"));
	}

	@Test
	void extractsPossessivePropertyNameFromAvailableRoomSearch() {
		var namedProperty = parser.parse("show reehan's boarding available rooms", List.of());
		var genderSearch = parser.parse("show girls' boarding houses", List.of());
		var genericSearch = parser.parse("show boarding houses in Colombo", List.of());
		var comparison = parser.parse("compare Reehan's boarding and Karthi's House", List.of());

		assertEquals("reehan's", namedProperty.get("propertyName"));
		assertFalse(namedProperty.containsKey("keyword"));
		assertEquals("female", genderSearch.get("gender"));
		assertFalse(genderSearch.containsKey("propertyName"));
		assertFalse(genericSearch.containsKey("propertyName"));
		assertEquals("Reehan", comparison.get("propertyName1"));
		assertEquals("Karthi", comparison.get("propertyName2"));
	}

	@Test
	void extractsBothPropertyNamesAcrossComparisonPhrasing() {
		assertEquals(List.of("Reehan's boarding", "Karthi's House"),
				parser.comparisonProperties("Compare Reehan's boarding and Karthi's House"));
		assertEquals(List.of("Karthi's House", "Reehan's boarding"),
				parser.comparisonProperties("Compare Karthi's House with Reehan's boarding"));
		assertEquals(List.of("Reehan's boarding", "Karthi's House"),
				parser.comparisonProperties("Which is better, Reehan's boarding or Karthi's House?"));
		assertEquals(List.of("Reehan's boarding", "Karthi's House"),
				parser.comparisonProperties(
						"Show the differences between Reehan's boarding and Karthi's House"));
		assertTrue(parser.isPropertyComparisonQuestion("Show the differences between these two properties"));
	}
}
