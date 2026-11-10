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
import vn.unipass.dto.response.identity.CccdOcrResponse;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.CccdOcrService;
import vn.unipass.service.SystemLogService;

/**
 * Reads Vietnamese CCCD front+back via Gemini multimodal generateContent (REST).
 * Source: https://ai.google.dev/gemini-api/docs/image-understanding
 */
@Slf4j
@Service
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class GeminiCccdOcrServiceImpl implements CccdOcrService {

    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final Set<String> IMAGE_TYPES = Set.of("image/jpeg", "image/jpg", "image/png");
    private static final String PROMPT = """
            You are reading a Vietnamese citizen ID card (CCCD / Căn cước công dân).
            Image 1 is the FRONT side. Image 2 is the BACK side.
            Extract all visible fields and return ONLY one JSON object (no markdown) with keys:
            idNumber, fullName, dateOfBirth, sex, nationality, placeOfOrigin, placeOfResidence, issueDate, expiryDate, features.
            Use null for missing fields. Keep Vietnamese diacritics. Dates as printed (often dd/MM/yyyy).
            idNumber is 9 or 12 digits. placeOfOrigin = Quê quán. placeOfResidence = Nơi thường trú.
            features = Đặc điểm nhận dạng from the back. issueDate = Ngày cấp from the back.
            """;

    GeminiOcrProperties geminiOcrProperties;
    RestTemplate geminiOcrRestTemplate;
    ObjectMapper objectMapper;
    SystemLogService systemLogService;

    public GeminiCccdOcrServiceImpl(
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
    public CccdOcrResponse extract(MultipartFile photoFront, MultipartFile photoBack) {
        requireConfigured();
        validatePhoto(photoFront);
        validatePhoto(photoBack);

        try {
            ObjectNode body = buildRequest(photoFront, photoBack);
            String responseBody = callWithRetries(body.toString());
            JsonNode root = objectMapper.readTree(responseBody == null ? "{}" : responseBody);
            String text = extractModelText(root);
            JsonNode fields = parseJsonObject(text);
            CccdOcrResponse result = CccdOcrResponse.builder()
                    .idNumber(text(fields, "idNumber"))
                    .fullName(text(fields, "fullName"))
                    .dateOfBirth(text(fields, "dateOfBirth"))
                    .sex(text(fields, "sex"))
                    .nationality(text(fields, "nationality"))
                    .placeOfOrigin(text(fields, "placeOfOrigin"))
                    .placeOfResidence(text(fields, "placeOfResidence"))
                    .issueDate(text(fields, "issueDate"))
                    .expiryDate(text(fields, "expiryDate"))
                    .features(text(fields, "features"))
                    .documentTypeFront("gemini_front")
                    .documentTypeBack("gemini_back")
                    .build();

            systemLogService.log("CccdOcrService", "extract", "INFO",
                    "gemini ocr ok idLast4="
                            + (result.getIdNumber() != null && result.getIdNumber().length() >= 4
                                    ? result.getIdNumber().substring(result.getIdNumber().length() - 4)
                                    : "?"));
            return result;
        } catch (AppException ex) {
            throw ex;
        } catch (java.io.IOException ex) {
            log.warn("[CccdOcrService.extract] parse failed: {}", ex.getMessage());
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
                    log.info("[CccdOcrService.extract] model={} attempt={} ok", model, attempt);
                    return response.getBody();
                } catch (HttpStatusCodeException ex) {
                    lastHttp = ex;
                    log.warn("[CccdOcrService.extract] model={} attempt={} HTTP {}: {}",
                            model, attempt, ex.getStatusCode(), ex.getResponseBodyAsString());
                    if (!isTransient(ex.getStatusCode()) || attempt == maxRetries) {
                        break;
                    }
                    sleepQuietly(400L * attempt);
                } catch (RestClientException ex) {
                    lastRest = ex;
                    log.warn("[CccdOcrService.extract] model={} attempt={} unreachable: {}",
                            model, attempt, ex.getMessage());
                    if (attempt == maxRetries) {
                        break;
                    }
                    sleepQuietly(500L * attempt);
                }
            }
        }

        systemLogService.log("CccdOcrService", "extract", "WARN",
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
            models.add("gemini-3.5-flash-lite");
        }
        return new ArrayList<>(models);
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

    private ObjectNode buildRequest(MultipartFile front, MultipartFile back) throws java.io.IOException {
        ObjectNode root = objectMapper.createObjectNode();
        ArrayNode contents = root.putArray("contents");
        ObjectNode content = contents.addObject();
        ArrayNode parts = content.putArray("parts");
        parts.addObject().put("text", PROMPT);
        addImagePart(parts, front);
        addImagePart(parts, back);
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

    private static String normalizeMime(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return "image/jpeg";
        }
        String mime = contentType.toLowerCase(Locale.ROOT).strip();
        if ("image/jpg".equals(mime)) {
            return "image/jpeg";
        }
        return mime;
    }

    private String extractModelText(JsonNode root) {
        JsonNode parts = root.path("candidates").path(0).path("content").path("parts");
        if (!parts.isArray() || parts.isEmpty()) {
            log.warn("[CccdOcrService.extract] empty Gemini candidates: {}", root.path("error").toString());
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

    private void validatePhoto(MultipartFile photo) {
        if (photo == null || photo.isEmpty()) {
            throw new AppException(ErrorCode.IDENTITY_PHOTO_INVALID);
        }
        if (photo.getSize() > MAX_BYTES) {
            throw new AppException(ErrorCode.IDENTITY_PHOTO_INVALID);
        }
        String contentType = photo.getContentType() == null ? "" : photo.getContentType().toLowerCase(Locale.ROOT);
        if (!IMAGE_TYPES.contains(contentType)) {
            throw new AppException(ErrorCode.IDENTITY_PHOTO_INVALID);
        }
    }
}
