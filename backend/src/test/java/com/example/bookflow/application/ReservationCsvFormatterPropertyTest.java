package com.example.bookflow.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.bookflow.support.ReservationCsvRowArbitraries;
import com.example.bookflow.support.RfcCsvParser;
import java.time.format.DateTimeFormatter;
import java.util.List;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.From;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.jqwik.api.constraints.Size;

/**
 * {@link ReservationCsvFormatter} のプロパティテスト（TR-05。PBT-02・03・07・08）。
 *
 * <p>失敗時は jqwik がシードと縮小後の入力を出力する（縮小は無効にしない。PBT-08）。 性質の ID（P-01〜P-05）は functional-design の
 * business-logic-model.md §8 に対応する。
 */
class ReservationCsvFormatterPropertyTest {

  private static final DateTimeFormatter DATE_TIME =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

  @Provide
  Arbitrary<String> cellText() {
    return ReservationCsvRowArbitraries.cellText();
  }

  /** P-01（Round-trip）: エスケープして読み戻すと、無害化した値に戻る。 */
  @Property
  void escape_thenParse_returnsSanitizedValue(@ForAll("cellText") String x) {
    String sanitized = ReservationCsvFormatter.sanitize(x);

    List<List<String>> parsed =
        RfcCsvParser.parse(ReservationCsvFormatter.escape(sanitized) + "\r\n");

    assertThat(parsed).containsExactly(List.of(sanitized));
  }

  /** P-02（Invariant）: 無害化した値の先頭は数式の文字ではない。数式文字で始まらない値は変わらない。 */
  @Property
  void sanitize_invariants(@ForAll("cellText") String x) {
    String result = ReservationCsvFormatter.sanitize(x);

    boolean startsWithFormula = !x.isEmpty() && "=+-@".indexOf(x.charAt(0)) >= 0;
    if (startsWithFormula) {
      assertThat(result).isEqualTo("'" + x);
    } else {
      assertThat(result).isEqualTo(x);
    }
    assertThat(result.isEmpty() || "=+-@".indexOf(result.charAt(0)) < 0).isTrue();
  }

  /** P-03（Idempotence、助言）: 無害化を 2 回行っても 1 回と同じ。 */
  @Property
  void sanitize_isIdempotent(@ForAll("cellText") String x) {
    String once = ReservationCsvFormatter.sanitize(x);

    assertThat(ReservationCsvFormatter.sanitize(once)).isEqualTo(once);
  }

  /** P-04（Invariant）: 行数は「ヘッダ + 件数」で、どの行も 7 列。 */
  @Property
  void csv_hasHeaderPlusOneRowPerReservationAndSevenColumns(
      @ForAll @Size(max = 20) List<@From("rows") ReservationCsvRow> rows) {
    List<List<String>> parsed = RfcCsvParser.parse(toCsv(rows));

    assertThat(parsed).hasSize(rows.size() + 1);
    assertThat(parsed).allSatisfy(line -> assertThat(line).hasSize(7));
  }

  /** P-05（Round-trip）: 読み戻した各行は、入力の各セルを無害化・整形したものに一致する。 */
  @Property
  void csv_parsedRowsMatchSanitizedInputs(
      @ForAll @Size(max = 20) List<@From("rows") ReservationCsvRow> rows) {
    List<List<String>> parsed = RfcCsvParser.parse(toCsv(rows));

    for (int i = 0; i < rows.size(); i++) {
      ReservationCsvRow r = rows.get(i);
      List<String> expected =
          List.of(
              ReservationCsvFormatter.sanitize(r.id()),
              ReservationCsvFormatter.sanitize(r.resourceName()),
              ReservationCsvFormatter.sanitize(r.requesterName()),
              DATE_TIME.format(r.startAt()),
              DATE_TIME.format(r.endAt()),
              ReservationCsvFormatter.sanitize(r.purpose()),
              ReservationCsvFormatter.statusLabel(r.status()));
      assertThat(parsed.get(i + 1)).isEqualTo(expected);
    }
  }

  @Provide
  Arbitrary<ReservationCsvRow> rows() {
    return ReservationCsvRowArbitraries.rows();
  }

  private static String toCsv(List<ReservationCsvRow> rows) {
    StringBuilder sb = new StringBuilder(ReservationCsvFormatter.header());
    rows.forEach(r -> sb.append(ReservationCsvFormatter.row(r)));
    return sb.toString();
  }
}
