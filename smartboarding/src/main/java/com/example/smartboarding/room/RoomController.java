package com.example.smartboarding.room;

import java.util.List;
import java.time.LocalDate;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.smartboarding.common.ApiResponse;
import com.example.smartboarding.room.dto.RoomCreateRequest;
import com.example.smartboarding.room.dto.RoomResponse;
import com.example.smartboarding.room.dto.RoomImageResponse;
import com.example.smartboarding.room.dto.RoomUpdateRequest;
import com.example.smartboarding.security.UserPrincipal;

import jakarta.validation.Valid;

@RestController
public class RoomController {
	private final RoomService roomService;
	private final RoomImageService roomImageService;

	public RoomController(RoomService roomService, RoomImageService roomImageService) {
		this.roomService = roomService;
		this.roomImageService = roomImageService;
	}

	@PostMapping(path = "/rooms/{roomId}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<ApiResponse<List<RoomImageResponse>>> uploadImages(
			@PathVariable("roomId") String roomId,
			@RequestParam("files") List<MultipartFile> files,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
				"Room photos uploaded", roomImageService.upload(roomId, files, principal)));
	}

	@DeleteMapping("/rooms/{roomId}/images/{imageId}")
	public ResponseEntity<Void> deleteImage(
			@PathVariable("roomId") String roomId,
			@PathVariable("imageId") String imageId,
			@AuthenticationPrincipal UserPrincipal principal) {
		roomImageService.delete(roomId, imageId, principal);
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/properties/{propertyId}/rooms")
	public ResponseEntity<ApiResponse<List<RoomResponse>>> getPropertyRooms(
			@PathVariable("propertyId") String propertyId,
			@RequestParam(name = "moveInDate", required = false) LocalDate moveInDate,
			@RequestParam(name = "stayDurationMonths", required = false) Integer stayDurationMonths,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Rooms retrieved", roomService.getPropertyRooms(
						propertyId, principal, moveInDate, stayDurationMonths)));
	}

	@PostMapping("/properties/{propertyId}/rooms")
	public ResponseEntity<ApiResponse<RoomResponse>> createRoom(
			@PathVariable("propertyId") String propertyId,
			@Valid @RequestBody RoomCreateRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
				"Room created", roomService.createRoom(propertyId, request, principal)));
	}

	@GetMapping("/rooms/{roomId}")
	public ResponseEntity<ApiResponse<RoomResponse>> getRoom(
			@PathVariable("roomId") String roomId,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success("Room retrieved", roomService.getRoom(roomId, principal)));
	}

	@PutMapping("/rooms/{roomId}")
	public ResponseEntity<ApiResponse<RoomResponse>> updateRoom(
			@PathVariable("roomId") String roomId,
			@Valid @RequestBody RoomUpdateRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Room updated", roomService.updateRoom(roomId, request, principal)));
	}

	@DeleteMapping("/rooms/{roomId}")
	public ResponseEntity<Void> deleteRoom(
			@PathVariable("roomId") String roomId,
			@AuthenticationPrincipal UserPrincipal principal) {
		roomService.deleteRoom(roomId, principal);
		return ResponseEntity.noContent().build();
	}

	@PatchMapping("/rooms/{roomId}/activate")
	public ResponseEntity<ApiResponse<RoomResponse>> activateRoom(
			@PathVariable("roomId") String roomId,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Room activated", roomService.activateRoom(roomId, principal)));
	}

	@PatchMapping("/rooms/{roomId}/deactivate")
	public ResponseEntity<ApiResponse<RoomResponse>> deactivateRoom(
			@PathVariable("roomId") String roomId,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Room deactivated", roomService.deactivateRoom(roomId, principal)));
	}
}
