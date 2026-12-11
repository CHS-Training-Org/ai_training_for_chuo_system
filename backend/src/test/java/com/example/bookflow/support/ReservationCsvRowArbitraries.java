package com.example.bookflow.support;

import com.example.bookflow.application.ReservationCsvRow;
import com.example.bookflow.domain.ReservationStatus;
import java.time.LocalDateTime;
import java.util.UUID;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Combinators;
import net.jqwik.api.Tuple;
import net.jqwik.time.api.DateTimes;

/**
 * CSV 整形のプロパティテスト用の生成器（PBT-07）。
 *
 * <p>目的・リソース名・申請者名は、カンマ・引用符・改行・数式の先頭文字・Unicode・空文字を 意図して高い頻度で含む。
 */
public final class ReservationCsvRowArbitraries {

  private ReservationCsvRowArbitraries() {}

  /** CSV の書式に影響する文字を多く含む文字列。 */
  public static Arbitrary<String> tricky() {
    return Arbitraries.strings()
        .withChars(',', '"', '\r', '\n', ' ', '=', '+', '-', '@', '\'', 'a', 'Z', '0', 'あ', '漢')
        .ofMaxLength(30);
  }

  /** 先頭に数式の文字（{@code = + - @}）を持つ文字列。 */
  public static Arbitrary<String> formulaLeading() {
    return Combinators.combine(Arbitraries.of('=', '+', '-', '@'), tricky())
        .as((head, tail) -> head + tail);
  }

  /** 任意の Unicode を含む文字列（短め）。 */
  public static Arbitrary<String> anyUnicode() {
    return Arbitraries.strings().all().ofMaxLength(20);
  }

  /** サロゲートペアを含む文字列（絵文字・補助漢字）。 */
  public static Arbitrary<String> surrogatePairs() {
    return Arbitraries.of("😀", "𠮷野家", "=😀", "予定🎉,確認");
  }

  /** 1 つのセルの文字列。 */
  public static Arbitrary<String> cellText() {
    return Arbitraries.frequencyOf(
        Tuple.of(4, tricky()),
        Tuple.of(3, formulaLeading()),
        Tuple.of(2, anyUnicode()),
        Tuple.of(1, surrogatePairs()),
        Tuple.of(1, Arbitraries.just("")));
  }

  /** 予約 CSV の 1 行。日時は現実的な範囲に制約する。 */
  public static Arbitrary<ReservationCsvRow> rows() {
    Arbitrary<String> id =
        Combinators.combine(Arbitraries.longs(), Arbitraries.longs())
            .as((hi, lo) -> new UUID(hi, lo).toString());
    Arbitrary<LocalDateTime> dateTime =
        DateTimes.dateTimes()
            .between(LocalDateTime.of(2020, 1, 1, 0, 0), LocalDateTime.of(2035, 12, 31, 23, 59));
    Arbitrary<ReservationStatus> status = Arbitraries.of(ReservationStatus.class);
    return Combinators.combine(id, cellText(), cellText(), dateTime, dateTime, cellText(), status)
        .as(ReservationCsvRow::new);
  }
}
