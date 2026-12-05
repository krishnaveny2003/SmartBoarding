package com.example.smartboarding.verification;

import org.springframework.core.io.Resource;

public record VerificationFileContent(Resource resource, String contentType) {
}
