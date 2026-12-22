package com.example.bookflow.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

/**
 * {@link Reservation} の繰り返しの設定（{@link Reservation#withRecurrence}）の単体テスト（ADR-018 準拠）。
 *
 * <p>Entity 単体の規則だけを検証する（モックなし・DB なし）。テスト命名規約: {@code methodName_condition_expectedBehavior}
 */
class ReservationTest {

  private static final LocalDate UNTIL = LocalDate.of(2025, 8, 25);

  /** 繰り返しの設定を付ける前の、新規作成直後の予約。 */
  private static Reservation newReservation() {
    return Reservation.create(
        null,
        null,
        LocalDateTime.of(2025, 8, 4, 10, 0),
        LocalDateTime.of(2025, 8, 4, 12, 0),
        "定例会議",
        5,
        ReservationStatus.APPROVED);
  }

  @Test
  void create_withoutRecurrence_hasTypeNoneAndNoEndDate() {
    Reservation reservation = newReservation();

    assertThat(reservation.getRecurrenceType()).isEqualTo(RecurrenceType.NONE);
    assertThat(reservation.getRecurrenceUntil()).isNull();
  }

  @Test
  void withRecurrence_weekly_keepsTypeAndEndDate() {
    Reservation reservation = newReservation().withRecurrence(RecurrenceType.WEEKLY, UNTIL);

    assertThat(reservation.getRecurrenceType()).isEqualTo(RecurrenceType.WEEKLY);
    assertThat(reservation.getRecurrenceUntil()).isEqualTo(UNTIL);
  }

  @Test
  void withRecurrence_monthly_keepsTypeAndEndDate() {
    Reservation reservation = newReservation().withRecurrence(RecurrenceType.MONTHLY, UNTIL);

    assertThat(reservation.getRecurrenceType()).isEqualTo(RecurrenceType.MONTHLY);
    assertThat(reservation.getRecurrenceUntil()).isEqualTo(UNTIL);
  }

  @Test
  void withRecurrence_typeNone_clearsTheEndDate() {
    // 繰り返さない予約は、終了日を持たない（終了日が渡されても、保存しない）
    Reservation reservation = newReservation().withRecurrence(RecurrenceType.NONE, UNTIL);

    assertThat(reservation.getRecurrenceType()).isEqualTo(RecurrenceType.NONE);
    assertThat(reservation.getRecurrenceUntil()).isNull();
  }

  @Test
  void withRecurrence_typeNull_isTreatedAsNoneAndClearsTheEndDate() {
    Reservation reservation = newReservation().withRecurrence(null, UNTIL);

    assertThat(reservation.getRecurrenceType()).isEqualTo(RecurrenceType.NONE);
    assertThat(reservation.getRecurrenceUntil()).isNull();
  }

  @Test
  void withRecurrence_returnsTheSameInstanceForChaining() {
    Reservation reservation = newReservation();

    assertThat(reservation.withRecurrence(RecurrenceType.WEEKLY, UNTIL)).isSameAs(reservation);
  }

  @Test
  void withRecurrence_doesNotChangeTheOtherFields() {
    Reservation reservation = newReservation();
    LocalDateTime startAt = reservation.getStartAt();
    LocalDateTime endAt = reservation.getEndAt();
    var id = reservation.getId();

    reservation.withRecurrence(RecurrenceType.WEEKLY, UNTIL);

    assertThat(reservation.getId()).isEqualTo(id);
    assertThat(reservation.getStartAt()).isEqualTo(startAt);
    assertThat(reservation.getEndAt()).isEqualTo(endAt);
    assertThat(reservation.getPurpose()).isEqualTo("定例会議");
    assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.APPROVED);
  }
}
