package vn.unipass.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import vn.unipass.config.JourneyProperties;
import vn.unipass.repository.JourneyChoiceRecordRepository;
import vn.unipass.service.SystemLogService;

/** UNI-91 TEST.md U61 (SPECS 1.58, Q60, Q61): the cut-off is the retention in calendar months before now, on the real dataset only. Plain JUnit. */
class JourneyRecordRetentionJobTest {

    private static final OffsetDateTime NOW = OffsetDateTime.of(2026, 12, 4, 3, 15, 0, 0, ZoneOffset.UTC);

    private JourneyChoiceRecordRepository records;
    private SystemLogService systemLog;
    private JourneyRecordRetentionJob job;

    @BeforeEach
    void setUp() {
        JourneyProperties properties = mock(JourneyProperties.class);
        when(properties.realRetentionMonths()).thenReturn(12);
        records = mock(JourneyChoiceRecordRepository.class);
        systemLog = mock(SystemLogService.class);
        job = new JourneyRecordRetentionJob(properties, records, systemLog, Clock.fixed(Instant.from(NOW), ZoneOffset.UTC));
    }

    @Test
    @DisplayName("U61 12 months and one day old is before the cut-off, 11 months old is not")
    void cutoffIsTwelveCalendarMonthsBack() {
        when(records.deleteSearchedBefore(eq(JourneyChoiceServiceImpl.REAL_DATASET_ID), org.mockito.ArgumentMatchers.any())).thenReturn(3);

        assertThat(job.deleteExpired()).isEqualTo(3);

        ArgumentCaptor<OffsetDateTime> cutoff = ArgumentCaptor.forClass(OffsetDateTime.class);
        verify(records).deleteSearchedBefore(eq("real"), cutoff.capture());
        assertThat(cutoff.getValue()).isEqualTo(NOW.minusMonths(12));
        assertThat(NOW.minusMonths(12).minusDays(1)).isBefore(cutoff.getValue());
        assertThat(NOW.minusMonths(11)).isAfter(cutoff.getValue());
        verify(systemLog).log(eq("JourneyRecordRetentionJob"), eq("deleteExpired"), eq("INFO"), anyString());
    }

    @Test
    @DisplayName("1.58 nothing deleted writes no log line")
    void nothingDeletedIsNotLogged() {
        when(records.deleteSearchedBefore(anyString(), org.mockito.ArgumentMatchers.any())).thenReturn(0);
        assertThat(job.deleteExpired()).isZero();
        verify(systemLog, never()).log(anyString(), anyString(), anyString(), anyString());
    }
}
