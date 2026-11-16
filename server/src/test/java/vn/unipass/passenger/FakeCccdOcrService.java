package vn.unipass.passenger;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.dto.response.identity.CccdOcrResponse;
import vn.unipass.service.CccdOcrService;

/**
 * Stands in for the Gemini reader in the scenario suites. The number "read" from the card is the digits in the name of the front photo
 * (cccd-012345678901.png), so a test controls what the card says without calling an outside service. The expiry date can be changed
 * for one test; {@link #reset()} puts it back.
 */
public class FakeCccdOcrService implements CccdOcrService {

    public static volatile String expiryDate = "01/01/2040";

    private static final Pattern DIGITS = Pattern.compile("(\\d{9,12})");

    public static void reset() {
        expiryDate = "01/01/2040";
    }

    @Override
    public CccdOcrResponse extract(MultipartFile photoFront, MultipartFile photoBack) {
        Matcher matcher = DIGITS.matcher(photoFront.getOriginalFilename() == null ? "" : photoFront.getOriginalFilename());
        String id = matcher.find() ? matcher.group(1) : "000000000000";
        return CccdOcrResponse.builder().idNumber(id).fullName("Nguyen Van A").dateOfBirth("01/01/1990").sex("Nam")
                .nationality("Việt Nam").placeOfOrigin("Hà Nội").placeOfResidence("Hà Nội").issueDate("01/01/2021").expiryDate(expiryDate)
                .build();
    }
}
