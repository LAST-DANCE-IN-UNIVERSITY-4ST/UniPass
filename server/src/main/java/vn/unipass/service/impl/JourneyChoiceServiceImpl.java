package vn.unipass.service.impl;

import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.domain.journey.JourneyQuerySnapshot;
import vn.unipass.domain.journey.JourneyRecordRow;
import vn.unipass.dto.request.journey.ChooseJourneyRequest;
import vn.unipass.exception.AppException;
import vn.unipass.entity.UserAccount;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.JourneyChoiceRecordRepository;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.JourneyChoiceService;
import vn.unipass.service.SystemLogService;

/** Saves the journeys a passenger was shown and the one opened. Source: .vibe/UNI-91 SPECS 1.49 to 1.52, 1.57, Q56, Q70. */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class JourneyChoiceServiceImpl implements JourneyChoiceService {

    /** Id of the dataset that collects what passengers open (V52). */
    public static final String REAL_DATASET_ID = "real";

    CurrentUserService currentUserService;
    JourneyResultSigner journeyResultSigner;
    JourneyChoiceRecordRepository journeyChoiceRecordRepository;
    SystemLogService systemLogService;

    // Writes the shown journeys of a signed search with the opened one chosen; the last click replaces the earlier one (SPECS 1.49, 1.51).
    @Override
    @Transactional
    public void recordChoice(String queryId, ChooseJourneyRequest request) {
        log.info("[JourneyChoiceService.recordChoice] query={}, candidateNo={}", queryId, request.candidateNo());
        currentUserService.currentUser().orElseThrow(() -> new AppException(ErrorCode.UNAUTHENTICATED));
        JourneyQuerySnapshot snapshot = journeyResultSigner.verify(request.resultToken());
        if (!snapshot.queryId().equals(queryId)) {
            log.warn("[JourneyChoiceService.recordChoice] the result belongs to another search");
            throw new AppException(ErrorCode.JOURNEY_RESULT_TOKEN_INVALID);
        }
        boolean shown = snapshot.candidates().stream().anyMatch(c -> c.candidateNo() == request.candidateNo());
        if (!shown) {
            log.warn("[JourneyChoiceService.recordChoice] journey {} was not shown", request.candidateNo());
            throw new AppException(ErrorCode.JOURNEY_RESULT_TOKEN_INVALID);
        }
        List<JourneyRecordRow> rows = snapshot.candidates().stream().map(c -> new JourneyRecordRow(snapshot.queryId(),
                snapshot.searchedAt(), snapshot.entitlements(), snapshot.priority(), snapshot.hasPeriodTicket(),
                snapshot.walletLow(), c.candidateNo(), c.displayRank(), c.inVehicleMin(), c.waitMin(), c.walkMin(), c.transfers(),
                c.fareVnd(), c.probability(), snapshot.modelCode(), snapshot.modelVersion(),
                c.candidateNo() == request.candidateNo())).toList();
        // The audit columns name the system account, so no row can be traced to a passenger (SPECS Q51, PLAN 12.1).
        journeyChoiceRecordRepository.replaceQuery(REAL_DATASET_ID, snapshot.queryId(), rows, UserAccount.SYSTEM_ACCOUNT_ID);
        systemLogService.log("JourneyChoiceService", "recordChoice", "INFO",
                "query=" + snapshot.queryId() + ", shown=" + rows.size() + ", chosen=" + request.candidateNo());
        log.info("[JourneyChoiceService.recordChoice] saved {} rows", rows.size());
    }
}
