package vn.unipass.service;

import org.springframework.web.multipart.MultipartFile;
import vn.unipass.dto.response.identity.CccdOcrResponse;

/** Reads CCCD front+back images via FPT.AI Vision and returns structured fields. */
public interface CccdOcrService {

    CccdOcrResponse extract(MultipartFile photoFront, MultipartFile photoBack);
}
