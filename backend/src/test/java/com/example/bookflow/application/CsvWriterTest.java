package com.example.bookflow.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * {@link CsvWriter} 単体テスト（RFC 4180 のエスケープと CSV インジェクション対策）。
 *
 * <p>テスト命名規約（ADR-018）: {@code methodName_condition_expectedBehavior}
 */
class CsvWriterTest {

  @Test
  void escape_plainText_returnsAsIs() {
    assertThat(CsvWriter.escape("会議室A")).isEqualTo("会議室A");
  }

  @Test
  void escape_null_returnsEmpty() {
    assertThat(CsvWriter.escape(null)).isEmpty();
  }

  @Test
  void escape_empty_returnsEmpty() {
    assertThat(CsvWriter.escape("")).isEmpty();
  }

  @Test
  void escape_withComma_wrapsInQuotes() {
    assertThat(CsvWriter.escape("a,b")).isEqualTo("\"a,b\"");
  }

  @Test
  void escape_withDoubleQuote_doublesQuoteAndWraps() {
    assertThat(CsvWriter.escape("say \"hi\"")).isEqualTo("\"say \"\"hi\"\"\"");
  }

  @Test
  void escape_withLineFeed_wrapsInQuotes() {
    assertThat(CsvWriter.escape("1行目\n2行目")).isEqualTo("\"1行目\n2行目\"");
  }

  @Test
  void escape_withCarriageReturn_wrapsInQuotes() {
    assertThat(CsvWriter.escape("1行目\r\n2行目")).isEqualTo("\"1行目\r\n2行目\"");
  }

  @Test
  void escape_startsWithEquals_prefixesApostrophe() {
    assertThat(CsvWriter.escape("=1+1")).isEqualTo("'=1+1");
  }

  @Test
  void escape_startsWithPlus_prefixesApostrophe() {
    assertThat(CsvWriter.escape("+81-90")).isEqualTo("'+81-90");
  }

  @Test
  void escape_startsWithMinus_prefixesApostrophe() {
    assertThat(CsvWriter.escape("-1")).isEqualTo("'-1");
  }

  @Test
  void escape_startsWithAt_prefixesApostrophe() {
    assertThat(CsvWriter.escape("@SUM(A1)")).isEqualTo("'@SUM(A1)");
  }

  @Test
  void escape_startsWithTab_prefixesApostrophe() {
    assertThat(CsvWriter.escape("\tcmd")).isEqualTo("'\tcmd");
  }

  @Test
  void escape_startsWithCarriageReturn_prefixesApostropheAndWraps() {
    assertThat(CsvWriter.escape("\rcmd")).isEqualTo("\"'\rcmd\"");
  }

  @Test
  void escape_formulaWithComma_prefixesApostropheAndWraps() {
    assertThat(CsvWriter.escape("=A1,B1")).isEqualTo("\"'=A1,B1\"");
  }

  @Test
  void escape_dangerousCharInMiddle_isNotPrefixed() {
    assertThat(CsvWriter.escape("a=b")).isEqualTo("a=b");
  }

  @Test
  void write_headerAndRows_joinsWithCommaAndEndsEachLineWithCrlf() {
    String csv = CsvWriter.write(List.of("A", "B"), List.of(List.of("1", "x,y"), List.of("2", "")));

    assertThat(csv).isEqualTo("A,B\r\n1,\"x,y\"\r\n2,\r\n");
  }

  @Test
  void write_noRows_returnsHeaderOnly() {
    String csv = CsvWriter.write(List.of("A", "B"), List.of());

    assertThat(csv).isEqualTo("A,B\r\n");
  }
}
