package com.example.bookflow.application;

import com.example.bookflow.application.exception.ValidationException;
import com.example.bookflow.domain.ReservationStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * 予約 CSV 出力の絞り込み条件（検証済み）。
 *
 * <p>期間は予約の開始日時に対する半開区間 {@code [fromAt, toBefore)}。省略時は番兵値を使い、 常に具体的な値を JPQL に渡す（{@code :param IS
 * NULL OR ...} は PostgreSQL で型が決まらないことがあるため）。
 *
 * @param fromAt 含む。省略時は {@link #LOWER_BOUND}
 * @param toBefore 含まない。省略時は {@link #UPPER_BOUND}
 * @param statuses 空でない。省略時は {@code DRAFT} 以外
 */
public record ReservationReportCriteria(
    LocalDateTime fromAt, LocalDateTime toBefore, Set<ReservationStatus> statuses) {

  /** {@code from} 省略時の番兵値。 */
  public static final LocalDateTime LOWER_BOUND = LocalDateTime.of(1970, 1, 1, 0, 0);

  /** {@code to} 省略時の番兵値。 */
  public static final LocalDateTime UPPER_BOUND = LocalDateTime.of(9999, 1, 1, 0, 0);

  /**
   * クエリパラメータから条件を作る。
   *
   * @param from 期間の開始日（含む）。{@code null} 可
   * @param to 期間の終了日（その日の終わりまで含む）。{@code null} 可
   * @param statuses ステータス。{@code null} または空なら {@code DRAFT} 以外
   * @return 検証済みの条件
   * @throws ValidationException {@code from} が {@code to} より後のとき
   */
  public static ReservationReportCriteria of(
      LocalDate from, LocalDate to, Collection<ReservationStatus> statuses) {
    if (from != null && to != null && from.isAfter(to)) {
      throw new ValidationException("from は to 以前の日付を指定してください");
    }
    LocalDateTime fromAt = from == null ? LOWER_BOUND : from.atStartOfDay();
    LocalDateTime toBefore = to == null ? UPPER_BOUND : to.plusDays(1).atStartOfDay();

    Set<ReservationStatus> resolved;
    if (statuses == null || statuses.isEmpty()) {
      resolved = EnumSet.complementOf(EnumSet.of(ReservationStatus.DRAFT));
    } else {
      resolved = EnumSet.copyOf(statuses);
    }
    return new ReservationReportCriteria(fromAt, toBefore, Collections.unmodifiableSet(resolved));
  }
}
