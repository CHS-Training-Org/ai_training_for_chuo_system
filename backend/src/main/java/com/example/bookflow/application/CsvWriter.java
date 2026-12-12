package com.example.bookflow.application;

import java.util.List;

/**
 * CSV 文字列を組み立てるユーティリティ（RFC 4180）。
 *
 * <p>業務の知識を持たず、エスケープと CSV インジェクション対策だけを担う。区切りはカンマ、改行は CRLF（最終行の後ろにも付ける）。
 */
public final class CsvWriter {

  private static final String CRLF = "\r\n";

  /** 数式として解釈されうる先頭文字（Excel 等で式として実行されるのを防ぐ）。 */
  private static final String FORMULA_PREFIXES = "=+-@\t\r";

  private CsvWriter() {}

  /**
   * ヘッダ行とデータ行から CSV 文字列を組み立てる。
   *
   * @param header ヘッダ行
   * @param rows データ行（0 件でもよい）
   * @return CSV 文字列（各行の末尾は CRLF）
   */
  public static String write(List<String> header, List<List<String>> rows) {
    StringBuilder sb = new StringBuilder();
    appendRow(sb, header);
    for (List<String> row : rows) {
      appendRow(sb, row);
    }
    return sb.toString();
  }

  /**
   * 1 つの値を CSV のセルとして安全な文字列にする。
   *
   * <ol>
   *   <li>null は空文字にする
   *   <li>{@code = + - @ TAB CR} のいずれかで始まる値は、先頭に {@code '} を付ける（CSV インジェクション対策）
   *   <li>カンマ・ダブルクォート・改行を含む値は、全体をダブルクォートで囲み、内部のダブルクォートを 2 つ重ねる
   * </ol>
   *
   * @param value 値（null 可）
   * @return エスケープ済みの値
   */
  public static String escape(String value) {
    if (value == null || value.isEmpty()) {
      return "";
    }
    String safe = FORMULA_PREFIXES.indexOf(value.charAt(0)) >= 0 ? "'" + value : value;
    boolean needsQuote =
        safe.indexOf(',') >= 0
            || safe.indexOf('"') >= 0
            || safe.indexOf('\n') >= 0
            || safe.indexOf('\r') >= 0;
    return needsQuote ? "\"" + safe.replace("\"", "\"\"") + "\"" : safe;
  }

  private static void appendRow(StringBuilder sb, List<String> cells) {
    for (int i = 0; i < cells.size(); i++) {
      if (i > 0) {
        sb.append(',');
      }
      sb.append(escape(cells.get(i)));
    }
    sb.append(CRLF);
  }
}
