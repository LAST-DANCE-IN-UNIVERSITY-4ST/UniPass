package vn.unipass.service;

import org.springframework.web.multipart.MultipartFile;
import vn.unipass.dto.response.entitlement.EntitlementOcrResponse;

/** Reads entitlement proof images via Gemini multimodal OCR. */
public interface EntitlementOcrService {

    EntitlementOcrResponse extract(String entitlementCode, MultipartFile primary, MultipartFile secondary);
}
