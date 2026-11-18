package vn.unipass.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/** One published timetable notice. Source: docs/database/02-organization-network.md §7, 2026-11-11. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblTimetableNotice")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TimetableNotice extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "TimetableNoticeId", nullable = false, updatable = false)
    Integer timetableNoticeId;

    @Column(name = "NoticeCode", nullable = false, length = 40)
    String noticeCode;

    @Column(name = "NoticeNumber", nullable = false, length = 40)
    String noticeNumber;

    @Column(name = "OperatorName", nullable = false, length = 120)
    String operatorName;

    @Column(name = "Title", nullable = false, length = 300)
    String title;

    @Column(name = "SourceUrl", nullable = false, length = 500)
    String sourceUrl;

    @Column(name = "PublishedOn", nullable = false)
    LocalDate publishedOn;

    @Column(name = "EffectiveFrom", nullable = false)
    LocalDate effectiveFrom;
}
