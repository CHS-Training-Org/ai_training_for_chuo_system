package com.example.bookflow.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.bookflow.application.exception.ValidationException;
import com.example.bookflow.domain.ReservationStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.time.api.constraints.DateRange;
import org.junit.jupiter.api.Test;

/** {@link ReservationReportCriteria} のテスト（期間の半開区間・ステータスの既定。P-06 を含む）。 */
class ReservationReportCriteriaTest {

  @Test
  void of_fromAndTo_buildsHalfOpenRange() {
    ReservationReportCriteria c =
        ReservationReportCriteria.of(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), null);

    assertThat(c.fromAt()).isEqualTo(LocalDateTime.of(2026, 12, 1, 0, 0));
    assertThat(c.toBefore()).isEqualTo(LocalDateTime.of(2027, 1, 1, 0, 0));
  }

  @Test
  void of_fromEqualsTo_isValidAndCoversOneDay() {
    LocalDate d = LocalDate.of(2026, 12, 11);

    ReservationReportCriteria c = ReservationReportCriteria.of(d, d, null);

    assertThat(c.fromAt()).isEqualTo(LocalDateTime.of(2026, 12, 11, 0, 0));
    assertThat(c.toBefore()).isEqualTo(LocalDateTime.of(2026, 12, 12, 0, 0));
  }

  @Test
  void of_fromAfterTo_throwsValidationException() {
    assertThatThrownBy(
            () ->
                ReservationReportCriteria.of(
                    LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 1), null))
        .isInstanceOf(ValidationException.class)
        .hasMessageContaining("from");
  }

  @Test
  void of_noDates_usesSentinelBounds() {
    ReservationReportCriteria c = ReservationReportCriteria.of(null, null, null);

    assertThat(c.fromAt()).isEqualTo(ReservationReportCriteria.LOWER_BOUND);
    assertThat(c.toBefore()).isEqualTo(ReservationReportCriteria.UPPER_BOUND);
  }

  @Test
  void of_statusOmitted_excludesDraft() {
    assertThat(ReservationReportCriteria.of(null, null, null).statuses())
        .containsExactlyInAnyOrder(
            ReservationStatus.PENDING,
            ReservationStatus.APPROVED,
            ReservationStatus.REJECTED,
            ReservationStatus.CANCELLED);
    assertThat(ReservationReportCriteria.of(null, null, List.of()).statuses())
        .doesNotContain(ReservationStatus.DRAFT);
  }

  @Test
  void of_explicitStatuses_keepsOnlyGivenIncludingDraft() {
    ReservationReportCriteria c =
        ReservationReportCriteria.of(
            null,
            null,
            List.of(ReservationStatus.DRAFT, ReservationStatus.APPROVED, ReservationStatus.DRAFT));

    assertThat(c.statuses())
        .containsExactlyInAnyOrder(ReservationStatus.DRAFT, ReservationStatus.APPROVED);
  }

  /** P-06（Invariant）: from <= to なら fromAt < toBefore。from の日は範囲内、to の翌日 0:00 は範囲外。 */
  @Property
  void of_anyValidRange_hasConsistentBounds(
      @ForAll @DateRange(min = "2000-01-01", max = "2100-12-31") LocalDate a,
      @ForAll @DateRange(min = "2000-01-01", max = "2100-12-31") LocalDate b) {
    LocalDate from = a.isAfter(b) ? b : a;
    LocalDate to = a.isAfter(b) ? a : b;

    ReservationReportCriteria c = ReservationReportCriteria.of(from, to, null);

    assertThat(c.fromAt()).isBefore(c.toBefore());
    LocalDateTime firstInstant = from.atStartOfDay();
    LocalDateTime lastInstant = to.atTime(23, 59, 59);
    LocalDateTime nextDayStart = to.plusDays(1).atStartOfDay();
    assertThat(!firstInstant.isBefore(c.fromAt()) && firstInstant.isBefore(c.toBefore())).isTrue();
    assertThat(!lastInstant.isBefore(c.fromAt()) && lastInstant.isBefore(c.toBefore())).isTrue();
    assertThat(nextDayStart.isBefore(c.toBefore())).isFalse();
    assertThat(from.minusDays(1).atTime(23, 59, 59).isBefore(c.fromAt())).isTrue();
  }
}
