package com.example.bookflow.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.bookflow.domain.ReservationStatus;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

/**
 * {@link ReservationCsvFormatter} の例示ベースのテスト（TR-01）。
 *
 * <p>テスト命名規約（ADR-018）: {@code methodName_condition_expectedBehavior}
 */
class ReservationCsvFormatterTest {

  private static ReservationCsvRow row(String resource, String requester, String purpose) {
    return new ReservationCsvRow(
        "550e8400-e29b-41d4-a716-446655440030",
        resource,
        requester,
        LocalDateTime.of(2026, 12, 2, 10, 0, 59),
        LocalDateTime.of(2026, 12, 2, 12, 30),
        purpose,
        ReservationStatus.APPROVED);
  }

  @Test
  void header_always_returnsJapaneseHeaderWithCrLf() {
    assertThat(ReservationCsvFormatter.header()).isEqualTo("予約ID,リソース名,申請者名,開始日時,終了日時,目的,承認状態\r\n");
  }

  @Test
  void row_plainValues_formatsSevenColumnsWithCrLf() {
    String line = ReservationCsvFormatter.row(row("第1会議室", "山田 太郎", "週次ミーティング"));

    assertThat(line)
        .isEqualTo(
            "550e8400-e29b-41d4-a716-446655440030,第1会議室,山田 太郎,2026-12-02 10:00,2026-12-02 12:30,"
                + "週次ミーティング,承認済み\r\n");
  }

  @Test
  void row_valueWithCommaQuoteAndNewline_isQuotedAndEscaped() {
    String line = ReservationCsvFormatter.row(row("A,B", "山田\"太郎\"", "1行目\n2行目"));

    assertThat(line)
        .contains(",\"A,B\",")
        .contains(",\"山田\"\"太郎\"\"\",")
        .contains(",\"1行目\n2行目\",");
  }

  @Test
  void escape_valueWithoutSpecialChars_isNotQuoted() {
    assertThat(ReservationCsvFormatter.escape("abc あ")).isEqualTo("abc あ");
  }

  @Test
  void escape_valueWithCarriageReturn_isQuoted() {
    assertThat(ReservationCsvFormatter.escape("a\rb")).isEqualTo("\"a\rb\"");
  }

  @Test
  void escape_null_returnsEmpty() {
    assertThat(ReservationCsvFormatter.escape(null)).isEmpty();
  }

  @Test
  void sanitize_valueStartingWithFormulaChar_prependsApostrophe() {
    assertThat(ReservationCsvFormatter.sanitize("=SUM(A1)")).isEqualTo("'=SUM(A1)");
    assertThat(ReservationCsvFormatter.sanitize("+1")).isEqualTo("'+1");
    assertThat(ReservationCsvFormatter.sanitize("-1")).isEqualTo("'-1");
    assertThat(ReservationCsvFormatter.sanitize("@cmd")).isEqualTo("'@cmd");
  }

  @Test
  void sanitize_valueAlreadyStartingWithApostrophe_isUnchanged() {
    assertThat(ReservationCsvFormatter.sanitize("'=1")).isEqualTo("'=1");
  }

  @Test
  void sanitize_formulaCharInTheMiddle_isUnchanged() {
    assertThat(ReservationCsvFormatter.sanitize("a=b")).isEqualTo("a=b");
  }

  @Test
  void sanitize_nullOrEmpty_returnsEmpty() {
    assertThat(ReservationCsvFormatter.sanitize(null)).isEmpty();
    assertThat(ReservationCsvFormatter.sanitize("")).isEmpty();
  }

  @Test
  void row_formulaValueWithComma_isSanitizedBeforeQuoting() {
    String line = ReservationCsvFormatter.row(row("第1会議室", "山田", "=HYPERLINK(\"x\",\"y\")"));

    assertThat(line).contains(",\"'=HYPERLINK(\"\"x\"\",\"\"y\"\")\",");
  }

  @Test
  void row_nullValues_areEmptyCells() {
    ReservationCsvRow r =
        new ReservationCsvRow("id", null, null, null, null, null, ReservationStatus.PENDING);

    assertThat(ReservationCsvFormatter.row(r)).isEqualTo("id,,,,,,承認待ち\r\n");
  }

  @Test
  void statusLabel_allStatuses_matchFrontendLabels() {
    assertThat(ReservationCsvFormatter.statusLabel(ReservationStatus.DRAFT)).isEqualTo("ドラフト");
    assertThat(ReservationCsvFormatter.statusLabel(ReservationStatus.PENDING)).isEqualTo("承認待ち");
    assertThat(ReservationCsvFormatter.statusLabel(ReservationStatus.APPROVED)).isEqualTo("承認済み");
    assertThat(ReservationCsvFormatter.statusLabel(ReservationStatus.REJECTED)).isEqualTo("却下");
    assertThat(ReservationCsvFormatter.statusLabel(ReservationStatus.CANCELLED))
        .isEqualTo("キャンセル済み");
  }
}
