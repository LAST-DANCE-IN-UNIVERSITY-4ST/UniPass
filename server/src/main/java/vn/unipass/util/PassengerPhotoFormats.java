package vn.unipass.util;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * Allowed image types for passenger identity and concession proof uploads. Aligns with Cloudinary image upload support
 * (https://cloudinary.com/documentation/image_format_support). Clearing statement evidence keeps its own narrower set in
 * {@link vn.unipass.service.calculator.EvidenceValidator}.
 */
public final class PassengerPhotoFormats {

  private static final byte[] JPEG_MAGIC = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
  private static final byte[] PNG_MAGIC = {(byte) 0x89, 0x50, 0x4E, 0x47};
  private static final byte[] GIF_MAGIC = {0x47, 0x49, 0x46};
  private static final byte[] BMP_MAGIC = {0x42, 0x4D};
  private static final byte[] TIFF_LE_MAGIC = {0x49, 0x49, 0x2A, 0x00};
  private static final byte[] TIFF_BE_MAGIC = {0x4D, 0x4D, 0x00, 0x2A};
  private static final byte[] ICO_MAGIC = {0x00, 0x00, 0x01, 0x00};
  private static final byte[] PSD_MAGIC = {0x38, 0x42, 0x50, 0x53};
  private static final byte[] FLIF_MAGIC = {0x46, 0x4C, 0x49, 0x46};

  /** MIME types browsers and phones may send for identity / concession photos. */
  public static final Set<String> ALLOWED_MIME_TYPES =
          Set.of(
                  "image/jpeg",
                  "image/png",
                  "image/gif",
                  "image/webp",
                  "image/avif",
                  "image/heic",
                  "image/heif",
                  "image/bmp",
                  "image/x-ms-bmp",
                  "image/tiff",
                  "image/x-icon",
                  "image/vnd.microsoft.icon",
                  "image/svg+xml",
                  "image/jp2",
                  "image/jxl",
                  "image/vnd.adobe.photoshop",
                  "image/x-photoshop",
                  "image/flif",
                  "image/x-adobe-dng",
                  "image/dng");

  /** File extension (lowercase, with dot) → allowed Content-Type values for that extension. */
  public static final Map<String, Set<String>> ALLOWED_TYPES_BY_EXTENSION = Map.ofEntries(
          Map.entry(".jpg", Set.of("image/jpeg")),
          Map.entry(".jpeg", Set.of("image/jpeg")),
          Map.entry(".jpe", Set.of("image/jpeg")),
          Map.entry(".png", Set.of("image/png")),
          Map.entry(".gif", Set.of("image/gif")),
          Map.entry(".webp", Set.of("image/webp")),
          Map.entry(".avif", Set.of("image/avif")),
          Map.entry(".heic", Set.of("image/heic")),
          Map.entry(".heif", Set.of("image/heif")),
          Map.entry(".bmp", Set.of("image/bmp", "image/x-ms-bmp")),
          Map.entry(".tif", Set.of("image/tiff")),
          Map.entry(".tiff", Set.of("image/tiff")),
          Map.entry(".ico", Set.of("image/x-icon", "image/vnd.microsoft.icon")),
          Map.entry(".svg", Set.of("image/svg+xml")),
          Map.entry(".jp2", Set.of("image/jp2")),
          Map.entry(".jxl", Set.of("image/jxl")),
          Map.entry(".psd", Set.of("image/vnd.adobe.photoshop", "image/x-photoshop")),
          Map.entry(".flif", Set.of("image/flif")),
          Map.entry(".dng", Set.of("image/x-adobe-dng", "image/dng")));

  /** Extensions stored as Cloudinary {@code image} resources (not {@code raw}). */
  public static final Set<String> CLOUDINARY_IMAGE_EXTENSIONS =
          Set.of(
                  "jpg",
                  "jpeg",
                  "jpe",
                  "png",
                  "gif",
                  "webp",
                  "avif",
                  "heic",
                  "heif",
                  "bmp",
                  "tif",
                  "tiff",
                  "ico",
                  "svg",
                  "jp2",
                  "jxl",
                  "psd",
                  "flif",
                  "dng");

  private static final Map<String, String> MIME_TO_EXTENSION =
          Map.ofEntries(
                  Map.entry("image/jpeg", ".jpg"),
                  Map.entry("image/png", ".png"),
                  Map.entry("image/gif", ".gif"),
                  Map.entry("image/webp", ".webp"),
                  Map.entry("image/avif", ".avif"),
                  Map.entry("image/heic", ".heic"),
                  Map.entry("image/heif", ".heif"),
                  Map.entry("image/bmp", ".bmp"),
                  Map.entry("image/x-ms-bmp", ".bmp"),
                  Map.entry("image/tiff", ".tif"),
                  Map.entry("image/x-icon", ".ico"),
                  Map.entry("image/vnd.microsoft.icon", ".ico"),
                  Map.entry("image/svg+xml", ".svg"),
                  Map.entry("image/jp2", ".jp2"),
                  Map.entry("image/jxl", ".jxl"),
                  Map.entry("image/vnd.adobe.photoshop", ".psd"),
                  Map.entry("image/x-photoshop", ".psd"),
                  Map.entry("image/flif", ".flif"),
                  Map.entry("image/x-adobe-dng", ".dng"),
                  Map.entry("image/dng", ".dng"));

  private PassengerPhotoFormats() {}

  /** Normalizes {@code image/jpg} and trims; returns empty when null/blank. */
  public static String normalizeMime(String contentType) {
    if (contentType == null || contentType.isBlank()) {
      return "";
    }
    String lower = contentType.strip().toLowerCase(Locale.ROOT);
    return "image/jpg".equals(lower) ? "image/jpeg" : lower;
  }

  public static boolean isAllowedMime(String contentType) {
    return ALLOWED_MIME_TYPES.contains(normalizeMime(contentType));
  }

  /**
   * Ensures the filename extension matches the declared MIME type (same rule shape as clearing evidence, wider image set).
   */
  public static void validateContentType(String contentType, String fileName) {
    if (contentType == null || fileName == null || fileName.isBlank()) {
      throw new AppException(ErrorCode.EVIDENCE_FILE_TYPE_UNSUPPORTED);
    }
    String mime = normalizeMime(contentType);
    if (!ALLOWED_MIME_TYPES.contains(mime)) {
      throw new AppException(ErrorCode.EVIDENCE_FILE_TYPE_UNSUPPORTED);
    }
    String lowerName = fileName.toLowerCase(Locale.ROOT);
    int dot = lowerName.lastIndexOf('.');
    Set<String> allowed = dot < 0 ? null : ALLOWED_TYPES_BY_EXTENSION.get(lowerName.substring(dot));
    if (allowed == null || !allowed.contains(mime)) {
      throw new AppException(ErrorCode.EVIDENCE_FILE_TYPE_UNSUPPORTED);
    }
  }

  /** Preferred storage extension for a normalized MIME type. */
  public static String extensionForMime(String normalizedMime) {
    String ext = MIME_TO_EXTENSION.get(normalizedMime);
    if (ext == null) {
      throw new AppException(ErrorCode.INVALID_PHOTO_FORMAT);
    }
    return ext;
  }

  /**
   * Checks the first bytes when a format has a well-known signature; SVG and some newer formats rely on MIME + extension only.
   */
  public static boolean verifyMagicBytes(String normalizedMime, byte[] header) {
    if (header == null || header.length == 0) {
      return false;
    }
    return switch (normalizedMime) {
      case "image/jpeg" -> startsWith(header, JPEG_MAGIC);
      case "image/png" -> startsWith(header, PNG_MAGIC);
      case "image/gif" -> startsWith(header, GIF_MAGIC);
      case "image/webp" -> header.length >= 12 && startsWith(header, "RIFF".getBytes(StandardCharsets.US_ASCII))
              && slice(header, 8, 12).equals("WEBP");
      case "image/bmp", "image/x-ms-bmp" -> startsWith(header, BMP_MAGIC);
      case "image/tiff" -> startsWith(header, TIFF_LE_MAGIC) || startsWith(header, TIFF_BE_MAGIC);
      case "image/x-icon", "image/vnd.microsoft.icon" -> startsWith(header, ICO_MAGIC);
      case "image/vnd.adobe.photoshop", "image/x-photoshop" -> startsWith(header, PSD_MAGIC);
      case "image/flif" -> startsWith(header, FLIF_MAGIC);
      case "image/heic", "image/heif", "image/avif" -> isIsoBmffBrand(header, "heic", "heif", "mif1", "msf1", "avif", "avis");
      case "image/svg+xml" -> looksLikeSvg(header);
      case "image/jp2" -> header.length >= 12 && header[0] == 0x00 && header[4] == 0x6A
              && header[5] == 0x50 && header[6] == 0x20 && header[7] == 0x20;
      case "image/jxl" -> header[0] == 0xFF && header[1] == 0x0A;
      case "image/x-adobe-dng", "image/dng" -> header.length >= 8
              && (startsWith(header, TIFF_LE_MAGIC) || startsWith(header, TIFF_BE_MAGIC));
      default -> true;
    };
  }

  /** Guesses Content-Type from a stored object key extension. */
  public static String contentTypeFromStorageKey(String storageKey) {
    if (storageKey == null || storageKey.isBlank()) {
      return "application/octet-stream";
    }
    String lower = storageKey.toLowerCase(Locale.ROOT);
    int dot = lower.lastIndexOf('.');
    if (dot < 0) {
      return "application/octet-stream";
    }
    String ext = lower.substring(dot);
    Set<String> mimes = ALLOWED_TYPES_BY_EXTENSION.get(ext);
    if (mimes == null || mimes.isEmpty()) {
      return "application/octet-stream";
    }
    return mimes.iterator().next();
  }

  private static boolean startsWith(byte[] data, byte[] prefix) {
    if (data.length < prefix.length) {
      return false;
    }
    for (int i = 0; i < prefix.length; i++) {
      if (data[i] != prefix[i]) {
        return false;
      }
    }
    return true;
  }

  private static String slice(byte[] data, int from, int to) {
    int len = Math.min(to, data.length) - from;
    if (len <= 0) {
      return "";
    }
    return new String(data, from, len, StandardCharsets.US_ASCII);
  }

  private static boolean isIsoBmffBrand(byte[] header, String... brands) {
    if (header.length < 12) {
      return false;
    }
    if (!"ftyp".equals(slice(header, 4, 8))) {
      return false;
    }
    String major = slice(header, 8, 12);
    for (String brand : brands) {
      if (major.equals(brand)) {
        return true;
      }
    }
    return false;
  }

  private static boolean looksLikeSvg(byte[] header) {
    String start = new String(Arrays.copyOf(header, Math.min(header.length, 256)), StandardCharsets.UTF_8).stripLeading();
    return start.startsWith("<svg") || start.startsWith("<?xml") || start.startsWith("<!DOCTYPE svg");
  }
}