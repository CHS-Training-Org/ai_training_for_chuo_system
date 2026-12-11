package com.example.bookflow.support;

import java.util.ArrayList;
import java.util.List;

/**
 * RFC 4180 の CSV を読み戻すテスト専用パーサ（BOM は呼び出し側で取り除く）。
 *
 * <p>プロパティテストの round-trip（出力 → 読み戻し）の検証に使う。行区切りは {@code \r\n} または {@code \n}。
 * 最後の行の後ろの改行は、空の行として数えない。
 */
public final class RfcCsvParser {

  private RfcCsvParser() {}

  /**
   * CSV を行と列に分解する。
   *
   * @param csv CSV 文字列
   * @return 行のリスト（各行はセルのリスト）
   */
  public static List<List<String>> parse(String csv) {
    List<List<String>> rows = new ArrayList<>();
    List<String> row = new ArrayList<>();
    StringBuilder field = new StringBuilder();
    boolean inQuotes = false;
    boolean fieldStarted = false;

    for (int i = 0; i < csv.length(); i++) {
      char c = csv.charAt(i);
      if (inQuotes) {
        if (c == '"') {
          if (i + 1 < csv.length() && csv.charAt(i + 1) == '"') {
            field.append('"');
            i++;
          } else {
            inQuotes = false;
          }
        } else {
          field.append(c);
        }
        continue;
      }
      switch (c) {
        case '"' -> {
          inQuotes = true;
          fieldStarted = true;
        }
        case ',' -> {
          row.add(field.toString());
          field.setLength(0);
          fieldStarted = true;
        }
        case '\r', '\n' -> {
          if (c == '\r' && i + 1 < csv.length() && csv.charAt(i + 1) == '\n') {
            i++;
          }
          row.add(field.toString());
          rows.add(row);
          row = new ArrayList<>();
          field.setLength(0);
          fieldStarted = false;
        }
        default -> {
          field.append(c);
          fieldStarted = true;
        }
      }
    }
    if (fieldStarted || !row.isEmpty()) {
      row.add(field.toString());
      rows.add(row);
    }
    return rows;
  }
}
