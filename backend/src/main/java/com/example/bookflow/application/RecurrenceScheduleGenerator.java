package com.example.bookflow.application;

import com.example.bookflow.application.exception.BusinessException;
import com.example.bookflow.application.exception.ErrorCode;
import com.example.bookflow.domain.RecurrenceType;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 繰り返し予約の時間帯を生成する部品。
 *
 * <p>日付の計算だけを行う。状態を持たず、データベースにも他の Service にも依存しないため、単体で検証できる。保存や重複判定は {@link ReservationService}
 * が行う。
 *
 * <ul>
 *   <li>毎週（{@link RecurrenceType#WEEKLY}）：最初の開始日時から 7 日ごと（同じ曜日・同じ時刻）
 *   <li>毎月（{@link RecurrenceType#MONTHLY}）：最初の開始日時から 1 か月ごと（同じ日・同じ時刻）。その月に同じ日がなければ、その月の末日に寄せる。
 *       毎回、最初の開始日時を基準に計算する（1 月 31 日なら、2 月 28 日（うるう年は 29 日）、3 月 31 日、4 月 30 日）
 *   <li>開始日時の日付が、終了日以前のものを、すべて生成する（終了日の当日を含める）
 *   <li>2 件目以降の終了日時は、開始日時に、最初の予約の所要時間を足した時刻
 *   <li>生成する件数は最大 {@value #MAX_OCCURRENCES} 件。超える場合は、{@value #MAX_OCCURRENCES} 件を超えた時点（21
 *       件目に達した時点）で生成を打ち切り、例外を投げる
 * </ul>
 */
public final class RecurrenceScheduleGenerator {

  /** 一括で生成できる予約の最大件数（20 件ちょうどは許す）。 */
  public static final int MAX_OCCURRENCES = 20;

  /** 件数の上限を超えたときの、利用者向けのメッセージ。 */
  static final String LIMIT_EXCEEDED_MESSAGE =
      "一括で登録できるのは "
          + MAX_OCCURRENCES
          + " 件までです。指定された終了日では "
          + MAX_OCCURRENCES
          + " 件を超えるため、登録できません。終了日を見直してください。";

  private RecurrenceScheduleGenerator() {}

  /** 生成した 1 件の予約の時間帯。 */
  public record ReservationPeriod(LocalDateTime startAt, LocalDateTime endAt) {}

  /**
   * 繰り返しの時間帯の一覧を、開始日時の昇順で返す（最初の予約を含む）。
   *
   * @param type 繰り返しの種類（{@code WEEKLY} / {@code MONTHLY}）
   * @param startAt 最初の予約の開始日時
   * @param endAt 最初の予約の終了日時（開始日時より後であること。呼び出し側が検証済みの前提）
   * @param until 繰り返しの終了日（この日を含める）。最初の開始日時の日付より前なら、空のリストを返す
   * @return 時間帯の一覧
   * @throws IllegalArgumentException type が {@code NONE} または null の場合（呼び出し側の誤り）
   * @throws BusinessException 生成する件数が {@value #MAX_OCCURRENCES} 件を超える場合（422 {@code
   *     VALIDATION_ERROR}）
   */
  public static List<ReservationPeriod> generate(
      RecurrenceType type, LocalDateTime startAt, LocalDateTime endAt, LocalDate until) {
    if (type == null || type == RecurrenceType.NONE) {
      throw new IllegalArgumentException("繰り返しの種類は WEEKLY または MONTHLY を指定してください: " + type);
    }
    Duration duration = Duration.between(startAt, endAt);
    List<ReservationPeriod> periods = new ArrayList<>();
    for (int k = 0; ; k++) {
      LocalDateTime start = nthStart(type, startAt, k);
      if (start.toLocalDate().isAfter(until)) {
        break;
      }
      if (periods.size() >= MAX_OCCURRENCES) {
        // 21 件目に達した時点で打ち切る（終了日が遠い未来でも、全件を生成しない）
        throw new BusinessException(ErrorCode.VALIDATION_ERROR, LIMIT_EXCEEDED_MESSAGE);
      }
      periods.add(new ReservationPeriod(start, start.plus(duration)));
    }
    return List.copyOf(periods);
  }

  /** k 番目（0 始まり）の開始日時。毎回、最初の開始日時を基準に計算する。 */
  private static LocalDateTime nthStart(RecurrenceType type, LocalDateTime startAt, int k) {
    return switch (type) {
      case WEEKLY -> startAt.plusWeeks(k);
      case MONTHLY -> startAt.plusMonths(k);
      case NONE -> throw new IllegalStateException("NONE は生成の対象外です。");
    };
  }
}
