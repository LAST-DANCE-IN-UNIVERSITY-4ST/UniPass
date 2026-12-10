package vn.unipass.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import vn.unipass.domain.journey.JourneyQuerySnapshot;
import vn.unipass.domain.journey.JourneyRecordRow;
import vn.unipass.dto.request.journey.ChooseJourneyRequest;
import vn.unipass.entity.UserAccount;
import vn.unipass.enums.UserType;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.JourneyChoiceRecordRepository;
import vn.unipass.security.AuthenticatedUser;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.SystemLogService;

/**
 * UNI-91 TEST.md U62, T119 (SPECS 1.49 to 1.52, Q51, Q56): a click writes every shown journey with exactly the opened one chosen, under the
 * system account; an unknown journey number, a token of another search or a missing login writes nothing. Plain JUnit with mocks.
 */
class JourneyChoiceServiceImplTest {

    private CurrentUserService currentUser;
    private JourneyResultSigner signer;
    private JourneyChoiceRecordRepository records;
    private SystemLogService systemLog;
    private JourneyChoiceServiceImpl service;

    private static JourneyQuerySnapshot snapshot(String queryId) {
        return new JourneyQuerySnapshot(queryId, OffsetDateTime.of(2026, 12, 4, 8, 0, 0, 0, ZoneOffset.UTC), "BALANCED", false, false,
                List.of("FREE_ELDERLY"), "LOGIT", "v001", "MODEL",
                List.of(new JourneyQuerySnapshot.Shown(1, 1, 20, 5, 3, 0, 7000L, 0.6, "R1"),
                        new JourneyQuerySnapshot.Shown(2, 2, 25, 4, 2, 1, 5000L, 0.3, "R2"),
                        new JourneyQuerySnapshot.Shown(3, 3, 30, 3, 1, 2, 3000L, 0.1, "R3")));
    }

    @BeforeEach
    void setUp() {
        currentUser = mock(CurrentUserService.class);
        signer = mock(JourneyResultSigner.class);
        records = mock(JourneyChoiceRecordRepository.class);
        systemLog = mock(SystemLogService.class);
        when(currentUser.currentUser()).thenReturn(Optional.of(new AuthenticatedUser(UUID.randomUUID(), UserType.PASSENGER)));
        when(signer.verify("token")).thenReturn(snapshot("q-1"));
        service = new JourneyChoiceServiceImpl(currentUser, signer, records, systemLog);
    }

    @Test
    @DisplayName("U62 a click writes all shown journeys, only the opened one is chosen, under the system account")
    @SuppressWarnings("unchecked")
    void clickWritesAllRowsWithOneChoice() {
        service.recordChoice("q-1", new ChooseJourneyRequest("token", 2));

        ArgumentCaptor<List<JourneyRecordRow>> rows = ArgumentCaptor.forClass(List.class);
        verify(records).replaceQuery(eq(JourneyChoiceServiceImpl.REAL_DATASET_ID), eq("q-1"), rows.capture(), eq(UserAccount.SYSTEM_ACCOUNT_ID));
        assertThat(rows.getValue()).hasSize(3);
        assertThat(rows.getValue()).extracting(JourneyRecordRow::chosen).containsExactly(false, true, false);
        assertThat(rows.getValue()).extracting(JourneyRecordRow::fareVnd).containsExactly(7000L, 5000L, 3000L);
        assertThat(rows.getValue()).extracting(JourneyRecordRow::modelVersion).containsOnly("v001");
        verify(systemLog).log(eq("JourneyChoiceService"), eq("recordChoice"), eq("INFO"), anyString());
    }

    @Test
    @DisplayName("U62 a journey number that was not shown is refused and nothing is written")
    void unknownJourneyNumberIsRefused() {
        assertThatThrownBy(() -> service.recordChoice("q-1", new ChooseJourneyRequest("token", 4))).isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode()).isEqualTo(ErrorCode.JOURNEY_RESULT_TOKEN_INVALID);
        verify(records, never()).replaceQuery(anyString(), anyString(), any(), any());
    }

    @Test
    @DisplayName("1.52 a token that belongs to another search is refused")
    void tokenOfAnotherSearchIsRefused() {
        assertThatThrownBy(() -> service.recordChoice("q-2", new ChooseJourneyRequest("token", 1))).isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode()).isEqualTo(ErrorCode.JOURNEY_RESULT_TOKEN_INVALID);
        verify(records, never()).replaceQuery(anyString(), anyString(), any(), any());
    }

    @Test
    @DisplayName("1.49 without a login nothing is read or written")
    void noLoginIsRefused() {
        when(currentUser.currentUser()).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.recordChoice("q-1", new ChooseJourneyRequest("token", 1))).isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode()).isEqualTo(ErrorCode.UNAUTHENTICATED);
        verify(records, never()).replaceQuery(anyString(), anyString(), any(), any());
    }
}
