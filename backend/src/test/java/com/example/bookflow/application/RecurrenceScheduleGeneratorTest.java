package com.example.bookflow.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import com.example.bookflow.application.RecurrenceScheduleGenerator.ReservationPeriod;
import com.example.bookflow.application.exception.BusinessException;
import com.example.bookflow.domain.RecurrenceType;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * {@link RecurrenceScheduleGenerator} 単体テスト（ADR-018 準拠）。
 *
 * <p>日付の生成だけを検証する純粋な単体テスト（モックなし・DB なし）。テスト命名規約: {@code methodName_condition_expectedBehavior}
 */
class RecurrenceScheduleGeneratorTest {

  // 2025-06-02 は月曜日
  private static final LocalDateTime START = LocalDateTime.of(2025, 6, 2, 10, 0);
  private static final LocalDateTime END = LocalDateTime.of(2025, 6, 2, 12, 0);

  private static List<ReservationPeriod> generate(
      RecurrenceType type, LocalDateTime start, LocalDateTime end, LocalDate until) {
    return RecurrenceScheduleGenerator.generate(type, start, end, until);
  }

  @Nested
  class Weekly {

    @Test
    void generate_weeklyUntilEndDate_includesTheEndDateItself() {
      // 6/2（月）から 6/23（月）まで → 6/2、6/9、6/16、6/23 の 4 件（終了日の当日を含む）
      List<ReservationPeriod> periods =
          generate(RecurrenceType.WEEKLY, START, END, LocalDate.of(2025, 6, 23));

      assertThat(periods)
          .extracting(ReservationPeriod::startAt)
          .containsExactly(
              LocalDateTime.of(2025, 6, 2, 10, 0),
              LocalDateTime.of(2025, 6, 9, 10, 0),
              LocalDateTime.of(2025, 6, 16, 10, 0),
              LocalDateTime.of(2025, 6, 23, 10, 0));
    }

    @Test
    void generate_weeklyEndDateOneDayBeforeNextWeek_excludesTheNextOccurrence() {
      // 終了日が 6/22（日）→ 6/23 は含まれず、3 件
      List<ReservationPeriod> periods =
          generate(RecurrenceType.WEEKLY, START, END, LocalDate.of(2025, 6, 22));

      assertThat(periods).hasSize(3);
    }

    @Test
    void generate_weekly_keepsTheSameDayOfWeekAndTimeOfDay() {
      List<ReservationPeriod> periods =
          generate(RecurrenceType.WEEKLY, START, END, LocalDate.of(2025, 8, 31));

      assertThat(periods)
          .allSatisfy(
              p -> {
                assertThat(p.startAt().getDayOfWeek()).isEqualTo(DayOfWeek.MONDAY);
                assertThat(p.startAt().toLocalTime()).isEqualTo(START.toLocalTime());
                assertThat(p.endAt().toLocalTime()).isEqualTo(END.toLocalTime());
              });
    }

    @Test
    void generate_weekly_returnsPeriodsInAscendingOrderWithoutOverlap() {
      List<ReservationPeriod> periods =
          generate(RecurrenceType.WEEKLY, START, END, LocalDate.of(2025, 8, 31));

      for (int i = 1; i < periods.size(); i++) {
        assertThat(periods.get(i).startAt()).isAfter(periods.get(i - 1).endAt());
      }
    }

    @Test
    void generate_weeklyWithPeriodCrossingMidnight_keepsTheDuration() {
      // 22:00 から翌日 02:00（4 時間）。2 件目以降も同じ所要時間
      LocalDateTime start = LocalDateTime.of(2025, 6, 2, 22, 0);
      LocalDateTime end = LocalDateTime.of(2025, 6, 3, 2, 0);

      List<ReservationPeriod> periods =
          generate(RecurrenceType.WEEKLY, start, end, LocalDate.of(2025, 6, 16));

      assertThat(periods).hasSize(3);
      assertThat(periods)
          .allSatisfy(
              p ->
                  assertThat(Duration.between(p.startAt(), p.endAt()))
                      .isEqualTo(Duration.ofHours(4)));
      assertThat(periods.get(1).endAt()).isEqualTo(LocalDateTime.of(2025, 6, 10, 2, 0));
    }
  }

  @Nested
  class Monthly {

    @Test
    void generate_monthlyUntilEndDate_createsOneReservationPerMonthOnTheSameDay() {
      List<ReservationPeriod> periods =
          generate(RecurrenceType.MONTHLY, START, END, LocalDate.of(2025, 9, 2));

      assertThat(periods)
          .extracting(p -> p.startAt().toLocalDate())
          .containsExactly(
              LocalDate.of(2025, 6, 2),
              LocalDate.of(2025, 7, 2),
              LocalDate.of(2025, 8, 2),
              LocalDate.of(2025, 9, 2));
    }

    @Test
    void generate_monthlyFromJan31_clampsToTheLastDayAndReturnsToThe31stWhenItExists() {
      // 毎回、最初の開始日（31 日）を基準にする: 1/31、2/28、3/31、4/30
      LocalDateTime start = LocalDateTime.of(2025, 1, 31, 10, 0);
      LocalDateTime end = LocalDateTime.of(2025, 1, 31, 12, 0);

      List<ReservationPeriod> periods =
          generate(RecurrenceType.MONTHLY, start, end, LocalDate.of(2025, 4, 30));

      assertThat(periods)
          .extracting(p -> p.startAt().toLocalDate())
          .containsExactly(
              LocalDate.of(2025, 1, 31),
              LocalDate.of(2025, 2, 28),
              LocalDate.of(2025, 3, 31),
              LocalDate.of(2025, 4, 30));
    }

    @Test
    void generate_monthlyFromJan31InLeapYear_usesFeb29() {
      LocalDateTime start = LocalDateTime.of(2024, 1, 31, 10, 0);
      LocalDateTime end = LocalDateTime.of(2024, 1, 31, 12, 0);

      List<ReservationPeriod> periods =
          generate(RecurrenceType.MONTHLY, start, end, LocalDate.of(2024, 3, 31));

      assertThat(periods)
          .extracting(p -> p.startAt().toLocalDate())
          .containsExactly(
              LocalDate.of(2024, 1, 31), LocalDate.of(2024, 2, 29), LocalDate.of(2024, 3, 31));
    }

    @Test
    void generate_monthlyFromThe30th_returnsToThe30thAfterFebruary() {
      // 2/28 に寄せた後も、3 月は最初の開始日（30 日）に戻る（直前の予約を基準にしない）
      LocalDateTime start = LocalDateTime.of(2025, 1, 30, 10, 0);
      LocalDateTime end = LocalDateTime.of(2025, 1, 30, 12, 0);

      List<ReservationPeriod> periods =
          generate(RecurrenceType.MONTHLY, start, end, LocalDate.of(2025, 4, 30));

      assertThat(periods)
          .extracting(p -> p.startAt().toLocalDate())
          .containsExactly(
              LocalDate.of(2025, 1, 30),
              LocalDate.of(2025, 2, 28),
              LocalDate.of(2025, 3, 30),
              LocalDate.of(2025, 4, 30));
    }

    @Test
    void generate_monthly_keepsTheTimeOfDayAndDuration() {
      List<ReservationPeriod> periods =
          generate(RecurrenceType.MONTHLY, START, END, LocalDate.of(2025, 8, 2));

      assertThat(periods)
          .allSatisfy(
              p -> {
                assertThat(p.startAt().toLocalTime()).isEqualTo(START.toLocalTime());
                assertThat(Duration.between(p.startAt(), p.endAt())).isEqualTo(Duration.ofHours(2));
              });
    }
  }

  @Nested
  class EndDateBoundary {

    @Test
    void generate_endDateSameDayAsStart_returnsExactlyOnePeriod() {
      List<ReservationPeriod> periods =
          generate(RecurrenceType.WEEKLY, START, END, LocalDate.of(2025, 6, 2));

      assertThat(periods).containsExactly(new ReservationPeriod(START, END));
    }

    @Test
    void generate_endDateBeforeStartDate_returnsEmptyList() {
      List<ReservationPeriod> periods =
          generate(RecurrenceType.WEEKLY, START, END, LocalDate.of(2025, 6, 1));

      assertThat(periods).isEmpty();
    }

    @Test
    void generate_firstPeriodIsTheRequestedOne() {
      List<ReservationPeriod> periods =
          generate(RecurrenceType.MONTHLY, START, END, LocalDate.of(2025, 12, 2));

      assertThat(periods.get(0)).isEqualTo(new ReservationPeriod(START, END));
    }
  }

  @Nested
  class Limit {

    @Test
    void generate_exactlyTwentyOccurrences_isAllowed() {
      // 6/2 から 19 週後（20 件目）まで
      List<ReservationPeriod> periods =
          generate(RecurrenceType.WEEKLY, START, END, START.plusWeeks(19).toLocalDate());

      assertThat(periods).hasSize(RecurrenceScheduleGenerator.MAX_OCCURRENCES);
    }

    @Test
    void generate_twentyOneOccurrences_throwsValidationErrorWithTheLimitMessage() {
      // 6/2 から 20 週後（21 件目）まで → 上限超過
      LocalDate until = START.plusWeeks(20).toLocalDate();

      assertThatThrownBy(() -> generate(RecurrenceType.WEEKLY, START, END, until))
          .isInstanceOfSatisfying(
              BusinessException.class,
              e -> {
                assertThat(e.getCode()).isEqualTo("VALIDATION_ERROR");
                assertThat(e.getMessage())
                    .isEqualTo(RecurrenceScheduleGenerator.LIMIT_EXCEEDED_MESSAGE);
                assertThat(e.getMessage()).contains("20 件");
              });
    }

    @Test
    void generate_monthlyTwentyOneOccurrences_throwsValidationError() {
      LocalDate until = START.plusMonths(20).toLocalDate();

      assertThatThrownBy(() -> generate(RecurrenceType.MONTHLY, START, END, until))
          .isInstanceOf(BusinessException.class);
    }

    @Test
    void generate_endDateInTheDistantFuture_stopsAtTheLimitInsteadOfGeneratingEverything() {
      // 終了日が遠い未来でも、21 件目に達した時点で打ち切る（全件を生成してから数えない）
      assertTimeoutPreemptively(
          Duration.ofSeconds(2),
          () ->
              assertThatThrownBy(
                      () -> generate(RecurrenceType.WEEKLY, START, END, LocalDate.of(9999, 12, 31)))
                  .isInstanceOf(BusinessException.class));
    }
  }

  @Nested
  class InvalidArguments {

    @Test
    void generate_typeNone_throwsIllegalArgumentException() {
      assertThatThrownBy(() -> generate(RecurrenceType.NONE, START, END, LocalDate.of(2025, 6, 23)))
          .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void generate_typeNull_throwsIllegalArgumentException() {
      assertThatThrownBy(() -> generate(null, START, END, LocalDate.of(2025, 6, 23)))
          .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void generate_returnedListIsImmutable() {
      List<ReservationPeriod> periods =
          generate(RecurrenceType.WEEKLY, START, END, LocalDate.of(2025, 6, 23));

      assertThatThrownBy(() -> periods.add(new ReservationPeriod(START, END)))
          .isInstanceOf(UnsupportedOperationException.class);
    }
  }
}
