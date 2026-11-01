package vn.unipass.dto.response.clearing;

import org.springframework.core.io.Resource;

public record DownloadedEvidence(
        Resource resource,
        String fileName,
        String contentType,
        long sizeBytes) {}

