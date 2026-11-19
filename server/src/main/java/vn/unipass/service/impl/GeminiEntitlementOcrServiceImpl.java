package vn.unipass.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.config.GeminiOcrProperties;
import vn.unipass.dto.response.entitlement.EntitlementOcrResponse;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.EntitlementOcrService;
import vn.unipass.util.PassengerPhotoFormats;
import vn.unipass.service.SystemLogService;

/**
 * Gemini OCR for entitlement proof documents (student card, poor-household cert, …).
 * Source: docs/database/03 §4.6; LOCAL-ENT-01.
 */
@Slf4j
@Service
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class GeminiEntitlementOcrServiceImpl implements EntitlementOcrService {

    private static final long MAX_BYTES = 5L * 1024 * 1024;
    static final Map<String, String> DOCUMENT_TYPES = Map.of(
            "PRIORITY_STUDENT", "STUDENT_CARD",
            "FREE_POOR", "POOR_HOUSEHOLD_CERT",
            "FREE_DISABLED", "DISABILITY_CERT",
            "FREE_MERIT", "MERIT_CERT",
            "PRIORITY_IZ_WORKER", "WORKER_CONFIRM");

    private static final String DOCUMENT_MATCH_RULE = """
            Also set documentMatch to true ONLY if every provided image clearly shows the expected document type above.
            Set documentMatch to false for CCCD, selfie, unrelated papers, blank, or unreadable images.
            Always include documentMatch (boolean) and rejectionReason (null when documentMatch is true).
            """;

    private static final Map<String, String> PROMPTS = Map.of(
            "PRIORITY_STUDENT",
            """
                    You are reading a Vietnamese university/college student card (thẻ sinh viên).
                    Extract visible fields and return ONLY one JSON object (no markdown) with keys:
                    documentMatch, rejectionReason, fullName, dateOfBirth, studentId, schoolName, facultyOrMajor, courseOrExpiry.
                    Use null for missing fields. Keep Vietnamese diacritics.
                    dateOfBirth must be yyyy-MM-dd when readable (convert from dd/MM/yyyy if printed that way).
                    """
                    + DOCUMENT_MATCH_RULE,
            "FREE_POOR",
            """
                    You are reading a Vietnamese poor-household certificate (Giấy chứng nhận hộ nghèo / sổ hộ nghèo).
                    Extract visible fields and return ONLY one JSON object (no markdown) with keys:
                    documentMatch, rejectionReason, fullName, householdAddress, certificateNumber, issuingAuthority, effectiveYear.
                    fullName is chủ hộ or the named household member. issuingAuthority is UBND cấp xã/phường.
                    Use null for missing fields. Keep Vietnamese diacritics.
                    """
                    + DOCUMENT_MATCH_RULE,
            "FREE_DISABLED",
            """
                    You are reading a Vietnamese disability confirmation certificate (giấy xác nhận mức độ khuyết tật).
                    Return ONLY one JSON object with keys:
                    documentMatch, rejectionReason, fullName, disabilityLevel, certificateNumber, issuingAuthority.
                    Use null for missing fields. Keep Vietnamese diacritics.
                    """
                    + DOCUMENT_MATCH_RULE,
            "FREE_MERIT",
            """
                    You are reading a Vietnamese meritorious-person certificate (giấy chứng nhận người có công).
                    Return ONLY one JSON object with keys:
                    documentMatch, rejectionReason, fullName, meritCategory, certificateNumber, issuingAuthority.
                    Use null for missing fields. Keep Vietnamese diacritics.
                    """
                    + DOCUMENT_MATCH_RULE,
            "PRIORITY_IZ_WORKER",
            """
                    You are reading a Vietnamese industrial-zone worker confirmation letter.
                    Return ONLY one JSON object with keys:
                    documentMatch, rejectionReason, fullName, companyOrZoneName, employeeCode, confirmationValidTo.
                    Use null for missing fields. Keep Vietnamese diacritics.
                    """
                    + DOCUMENT_MATCH_RULE);

    GeminiOcrProperties geminiOcrProperties;
    RestTemplate geminiOcrRestTemplate;
    ObjectMapper objectMapper;
    SystemLogService systemLogService;

    public GeminiEntitlementOcrServiceImpl(
            GeminiOcrProperties geminiOcrProperties,
            @Qualifier("geminiOcrRestTemplate") RestTemplate geminiOcrRestTemplate,
            ObjectMapper objectMapper,
            SystemLogService systemLogService) {
        this.geminiOcrProperties = geminiOcrProperties;
        this.geminiOcrRestTemplate = geminiOcrRestTemplate;
        this.objectMapper = objectMapper;
        this.systemLogService = systemLogService;
    }

    @Override
    public EntitlementOcrResponse extract(String entitlementCode, MultipartFile primary, MultipartFile secondary) {
        requireConfigured();
        String code = entitlementCode == null ? "" : entitlementCode.strip();
        String documentType = DOCUMENT_TYPES.get(code);
        String prompt = PROMPTS.get(code);
        if (documentType == null || prompt == null) {
            throw new AppException(ErrorCode.ENTITLEMENT_TYPE_NOT_APPLYABLE);
        }
        validatePhoto(primary);
        if (secondary != null && !secondary.isEmpty()) {
            validatePhoto(secondary);
        }

        try {
            ObjectNode body = buildRequest(prompt, primary, secondary);
            String responseBody = callWithRetries(body.toString());
            JsonNode root = objectMapper.readTree(responseBody == null ? "{}" : responseBody);
            JsonNode fields = parseJsonObject(extractModelText(root));
            assertDocumentMatches(fields);
            EntitlementOcrResponse.EntitlementOcrResponseBuilder b = EntitlementOcrResponse.builder()
                    .entitlementCode(code)
                    .documentType(documentType)
                    .fullName(text(fields, "fullName"))
                    .dateOfBirth(normalizeDate(text(fields, "dateOfBirth")));
            switch (code) {
                case "PRIORITY_STUDENT" -> b.issuerReference(text(fields, "studentId"))
                        .issuerName(text(fields, "schoolName"))
                        .facultyOrMajor(text(fields, "facultyOrMajor"))
                        .courseOrExpiry(text(fields, "courseOrExpiry"));
                case "FREE_POOR" -> b.householdAddress(text(fields, "householdAddress"))
                        .certificateNumber(text(fields, "certificateNumber"))
                        .issuingAuthority(text(fields, "issuingAuthority"))
                        .effectiveYear(text(fields, "effectiveYear"))
                        .issuerName(text(fields, "issuingAuthority"))
                        .issuerReference(text(fields, "certificateNumber"));
                case "FREE_DISABLED" -> b.disabilityLevel(text(fields, "disabilityLevel"))
                        .certificateNumber(text(fields, "certificateNumber"))
                        .issuingAuthority(text(fields, "issuingAuthority"))
                        .issuerName(text(fields, "issuingAuthority"))
                        .issuerReference(text(fields, "certificateNumber"));
                case "FREE_MERIT" -> b.meritCategory(text(fields, "meritCategory"))
                        .certificateNumber(text(fields, "certificateNumber"))
                        .issuingAuthority(text(fields, "issuingAuthority"))
                        .issuerName(text(fields, "issuingAuthority"))
                        .issuerReference(text(fields, "certificateNumber"));
                case "PRIORITY_IZ_WORKER" -> b.companyOrZoneName(text(fields, "companyOrZoneName"))
                        .employeeCode(text(fields, "employeeCode"))
                        .confirmationValidTo(text(fields, "confirmationValidTo"))
                        .issuerName(text(fields, "companyOrZoneName"))
                        .issuerReference(firstNonBlank(text(fields, "employeeCode"), text(fields, "confirmationValidTo")));
                default -> {
                }
            }
            EntitlementOcrResponse result = b.build();
            systemLogService.log("EntitlementOcrService", "extract", "INFO", "code=" + code);
            return result;
        } catch (AppException ex) {
            throw ex;
        } catch (java.io.IOException ex) {
            log.warn("[EntitlementOcrService.extract] parse failed: {}", ex.getMessage());
            throw new AppException(ErrorCode.IDENTITY_OCR_FAILED);
        }
    }

    private String callWithRetries(String jsonBody) {
        List<String> models = modelCandidates();
        int maxRetries = Math.max(1, geminiOcrProperties.maxRetries());
        HttpStatusCodeException lastHttp = null;
        RestClientException lastRest = null;
        for (String model : models) {
            String url = "https://generativelanguage.googleapis.com/v1beta/models/"
                    + model
                    + ":generateContent?key="
                    + geminiOcrProperties.apiKey().strip();
            for (int attempt = 1; attempt <= maxRetries; attempt++) {
                try {
                    HttpHeaders headers = new HttpHeaders();
                    headers.setContentType(MediaType.APPLICATION_JSON);
                    ResponseEntity<String> response =
                            geminiOcrRestTemplate.postForEntity(url, new HttpEntity<>(jsonBody, headers), String.class);
                    return response.getBody();
                } catch (HttpStatusCodeException ex) {
                    lastHttp = ex;
                    if (!isTransient(ex.getStatusCode()) || attempt == maxRetries) {
                        break;
                    }
                    sleepQuietly(400L * attempt);
                } catch (RestClientException ex) {
                    lastRest = ex;
                    if (attempt == maxRetries) {
                        break;
                    }
                    sleepQuietly(500L * attempt);
                }
            }
        }
        systemLogService.log("EntitlementOcrService", "extract", "WARN",
                lastHttp != null
                        ? "Gemini OCR HTTP " + lastHttp.getStatusCode()
                        : "Gemini OCR unreachable: " + (lastRest == null ? "?" : lastRest.getMessage()));
        if (lastHttp != null && isTransient(lastHttp.getStatusCode())) {
            throw new AppException(ErrorCode.IDENTITY_OCR_UNAVAILABLE);
        }
        if (lastHttp != null) {
            throw new AppException(ErrorCode.IDENTITY_OCR_FAILED);
        }
        throw new AppException(ErrorCode.IDENTITY_OCR_UNAVAILABLE);
    }

    private ObjectNode buildRequest(String prompt, MultipartFile primary, MultipartFile secondary)
            throws java.io.IOException {
        ObjectNode root = objectMapper.createObjectNode();
        ArrayNode contents = root.putArray("contents");
        ObjectNode content = contents.addObject();
        ArrayNode parts = content.putArray("parts");
        parts.addObject().put("text", prompt);
        addImagePart(parts, primary);
        if (secondary != null && !secondary.isEmpty()) {
            addImagePart(parts, secondary);
        }
        ObjectNode generationConfig = root.putObject("generationConfig");
        generationConfig.put("temperature", 0.1);
        generationConfig.put("responseMimeType", "application/json");
        return root;
    }

    private void addImagePart(ArrayNode parts, MultipartFile file) throws java.io.IOException {
        ObjectNode part = parts.addObject();
        ObjectNode inline = part.putObject("inline_data");
        inline.put("mime_type", normalizeMime(file.getContentType()));
        inline.put("data", Base64.getEncoder().encodeToString(file.getBytes()));
    }

    private List<String> modelCandidates() {
        LinkedHashSet<String> models = new LinkedHashSet<>();
        if (geminiOcrProperties.model() != null && !geminiOcrProperties.model().isBlank()) {
            models.add(geminiOcrProperties.model().strip());
        }
        String fallbacks = geminiOcrProperties.fallbackModels();
        if (fallbacks != null && !fallbacks.isBlank()) {
            for (String part : fallbacks.split(",")) {
                if (part != null && !part.isBlank()) {
                    models.add(part.strip());
                }
            }
        }
        if (models.isEmpty()) {
            models.add("gemini-2.0-flash");
        }
        return new ArrayList<>(models);
    }

    private String extractModelText(JsonNode root) {
        JsonNode parts = root.path("candidates").path(0).path("content").path("parts");
        if (!parts.isArray() || parts.isEmpty()) {
            throw new AppException(ErrorCode.IDENTITY_OCR_FAILED);
        }
        StringBuilder sb = new StringBuilder();
        for (JsonNode part : parts) {
            String t = part.path("text").asText(null);
            if (t != null) {
                sb.append(t);
            }
        }
        String text = sb.toString().strip();
        if (text.isEmpty()) {
            throw new AppException(ErrorCode.IDENTITY_OCR_FAILED);
        }
        return text;
    }

    private JsonNode parseJsonObject(String raw) throws java.io.IOException {
        String cleaned = raw.strip();
        if (cleaned.startsWith("```")) {
            int firstNl = cleaned.indexOf('\n');
            int lastFence = cleaned.lastIndexOf("```");
            if (firstNl > 0 && lastFence > firstNl) {
                cleaned = cleaned.substring(firstNl + 1, lastFence).strip();
            }
        }
        JsonNode node = objectMapper.readTree(cleaned);
        if (!node.isObject()) {
            throw new AppException(ErrorCode.IDENTITY_OCR_FAILED);
        }
        return node;
    }

    private void requireConfigured() {
        String key = geminiOcrProperties.apiKey();
        if (key == null || key.isBlank()) {
            throw new AppException(ErrorCode.IDENTITY_OCR_NOT_CONFIGURED);
        }
    }

    private void validatePhoto(MultipartFile photo) {
        if (photo == null || photo.isEmpty()) {
            throw new AppException(ErrorCode.EVIDENCE_FILE_EMPTY);
        }
        if (photo.getSize() > MAX_BYTES) {
            throw new AppException(ErrorCode.ENTITLEMENT_EVIDENCE_IMAGE_ONLY);
        }
        if (!PassengerPhotoFormats.isAllowedMime(PassengerPhotoFormats.normalizeMime(photo.getContentType()))) {
            throw new AppException(ErrorCode.ENTITLEMENT_EVIDENCE_IMAGE_ONLY);
        }
        PassengerPhotoFormats.validateContentType(
                PassengerPhotoFormats.normalizeMime(photo.getContentType()), photo.getOriginalFilename());
    }

    private static boolean isTransient(HttpStatusCode status) {
        int code = status.value();
        return code == 429 || code == 503 || code == 500;
    }

    private static void sleepQuietly(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

    private static String normalizeMime(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return "image/jpeg";
        }
        String mime = contentType.toLowerCase(Locale.ROOT).strip();
        return "image/jpg".equals(mime) ? "image/jpeg" : mime;
    }

    /** Rejects OCR when Gemini says the upload is not the expected entitlement proof. */
    static void assertDocumentMatches(JsonNode fields) {
        JsonNode match = fields.path("documentMatch");
        boolean ok = match.isBoolean()
                ? match.asBoolean()
                : "true".equalsIgnoreCase(match.asText(""));
        if (!ok) {
            throw new AppException(ErrorCode.ENTITLEMENT_OCR_WRONG_DOCUMENT);
        }
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (value.isMissingNode() || value.isNull()) {
            return null;
        }
        String s = value.asText(null);
        if (s == null || s.isBlank() || "null".equalsIgnoreCase(s) || "N/A".equalsIgnoreCase(s)) {
            return null;
        }
        return s.strip();
    }

    /** Prefer yyyy-MM-dd for HTML date inputs; convert common VN dd/MM/yyyy prints. */
    private static String normalizeDate(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String s = raw.strip();
        if (s.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return s;
        }
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(\\d{1,2})[/.-](\\d{1,2})[/.-](\\d{4})$")
                .matcher(s);
        if (m.matches()) {
            String day = m.group(1).length() == 1 ? "0" + m.group(1) : m.group(1);
            String month = m.group(2).length() == 1 ? "0" + m.group(2) : m.group(2);
            return m.group(3) + "-" + month + "-" + day;
        }
        return s;
    }

    private static String firstNonBlank(String a, String b) {
        if (a != null && !a.isBlank()) {
            return a;
        }
        return b;
    }
}
