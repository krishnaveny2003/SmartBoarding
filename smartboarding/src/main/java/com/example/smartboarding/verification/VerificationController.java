package com.example.smartboarding.verification;

import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.core.io.Resource;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.smartboarding.common.ApiResponse;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.verification.dto.VerificationResponse;
import com.example.smartboarding.verification.dto.VerificationReviewRequest;
import com.example.smartboarding.verification.dto.VerificationSubmissionRequest;
import com.example.smartboarding.verification.dto.VerificationUploadResponse;

import jakarta.validation.Valid;

@Validated
@RestController
@RequestMapping("/verification")
public class VerificationController {
	private final VerificationService verificationService;
	private final VerificationFileService fileService;

	public VerificationController(VerificationService verificationService, VerificationFileService fileService) {
		this.verificationService = verificationService;
		this.fileService = fileService;
	}

	@GetMapping("/queue")
	public ApiResponse<List<VerificationResponse>> queue() {
		return ApiResponse.success("Verification queue retrieved", verificationService.getQueue());
	}

	@GetMapping("/owner/{ownerId}")
	public ApiResponse<VerificationResponse> getOwnerVerification(
			@PathVariable("ownerId") String ownerId,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ApiResponse.success(
				"Owner verification retrieved",
				verificationService.getOwnerVerification(ownerId, principal));
	}

	@PostMapping("/upload")
	public ResponseEntity<ApiResponse<VerificationUploadResponse>> upload(
			@RequestParam(name = "folder") String folder,
			@RequestParam(name = "file") MultipartFile file,
			@AuthenticationPrincipal UserPrincipal principal) {
		var fileId = verificationService.upload(principal.getUser().getId(), folder, file);
		return ResponseEntity.status(HttpStatus.CREATED).body(
				ApiResponse.success("Verification document uploaded", new VerificationUploadResponse(fileId)));
	}

	@PostMapping("/submit")
	public ApiResponse<VerificationResponse> submit(
			@Valid @RequestBody VerificationSubmissionRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ApiResponse.success(
				"Verification request submitted",
				verificationService.submit(request, principal));
	}

	@PostMapping("/{verificationId}/review")
	public ApiResponse<VerificationResponse> review(
			@PathVariable("verificationId") String verificationId,
			@Valid @RequestBody VerificationReviewRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ApiResponse.success(
				"Verification request reviewed",
				verificationService.review(verificationId, request, principal));
	}

	@GetMapping("/files/{fileId}")
	public ResponseEntity<Resource> readFile(
			@PathVariable("fileId") String fileId,
			@AuthenticationPrincipal UserPrincipal principal) {
		var content = fileService.read(fileId, principal);
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(content.contentType()))
				.cacheControl(CacheControl.noStore())
				.header("X-Content-Type-Options", "nosniff")
				.body(content.resource());
	}
}
