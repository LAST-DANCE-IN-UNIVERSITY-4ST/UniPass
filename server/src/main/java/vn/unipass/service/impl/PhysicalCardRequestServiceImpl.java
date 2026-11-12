package vn.unipass.service.impl;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.dto.request.card.SubmitPhysicalCardRequestRequest;
import vn.unipass.dto.response.card.PhysicalCardRequestResponse;
import vn.unipass.entity.PhysicalCardRequest;
import vn.unipass.entity.UserAccount;
import vn.unipass.enums.PhysicalCardChannel;
import vn.unipass.enums.PhysicalCardRequestStatus;
import vn.unipass.mapper.PhysicalCardRequestMapper;
import vn.unipass.repository.PhysicalCardRequestRepository;
import vn.unipass.security.IdNumberHasher;
import vn.unipass.service.PhotoStorageService;
import vn.unipass.service.PhysicalCardRequestService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.RequestNumbers;

// Writes a physical card request at SUBMITTED; no login (UNI-32 Q4). Source: srs-06 UP-SALE-06, 07; 06-ticket-sales.md §4.6.
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PhysicalCardRequestServiceImpl implements PhysicalCardRequestService {

    PhysicalCardRequestRepository physicalCardRequestRepository;
    PhysicalCardRequestMapper physicalCardRequestMapper;
    PhotoStorageService photoStorageService;
    IdNumberHasher idNumberHasher;
    SystemLogService systemLogService;
    Clock clock;

    @Override
    @Transactional
    public PhysicalCardRequestResponse submit(SubmitPhysicalCardRequestRequest request, MultipartFile photoFront, MultipartFile photoBack,
            MultipartFile portrait) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        log.info("[PhysicalCardRequestService.submit] delivery={}", request.getDeliveryMethod());

        // The three photos go to the store at the same time, not one after the other (UNI-86 Q5).
        List<String> photoKeys = photoStorageService.storeAll(List.of(photoFront, photoBack, portrait));
        String photoFrontKey = photoKeys.get(0);
        String photoBackKey = photoKeys.get(1);
        String portraitKey = photoKeys.get(2);
        String requestNo = RequestNumbers.requestNo(YearMonth.from(now), UUID.randomUUID().toString().substring(0, 8));

        PhysicalCardRequest entity = PhysicalCardRequest.builder()
                .physicalCardRequestId(UUID.randomUUID())
                .requestNo(requestNo)
                .channel(PhysicalCardChannel.WEB)
                .phoneNumber(request.getPhoneNumber())
                .idNumberHash(idNumberHasher.hash(request.getIdNumber()))
                .photoFrontKey(photoFrontKey)
                .photoBackKey(photoBackKey)
                .portraitKey(portraitKey)
                .requestedClass(request.getRequestedClass())
                .deliveryMethod(request.getDeliveryMethod())
                .deliveryAddress(request.getDeliveryAddress())
                .ticketOrderId(request.getTicketOrderId())
                .status(PhysicalCardRequestStatus.SUBMITTED)
                .submittedAt(now)
                .createdBy(UserAccount.SYSTEM_ACCOUNT_ID)
                .updatedBy(UserAccount.SYSTEM_ACCOUNT_ID)
                .build();
        physicalCardRequestRepository.save(entity);

        systemLogService.log("PhysicalCardRequestService", "submit", "INFO", "Physical card request " + requestNo + " submitted");
        log.info("[PhysicalCardRequestService.submit] Submitted {}", requestNo);
        return physicalCardRequestMapper.toResponse(entity);
    }
}
