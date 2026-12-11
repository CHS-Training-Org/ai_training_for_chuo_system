package com.example.bookflow.application;

import com.example.bookflow.domain.ReservationStatus;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 予約 CSV の整形（{@code api-spec.md §帳票出力}・functional-design の business-rules BR-4・BR-5）。
 *
 * <p>HTTP・DB に依存しない純粋な関数群。セルの値は ①CSV インジェクション対策（{@link #sanitize}）→ ②RFC 4180 のエスケープ（{@link
 * #escape}）の順に処理する。BOM の書き出しは呼び出し側（{@link ReservationReportService}）が担当する。
 */
public final class ReservationCsvFormatter {

  /** 行末（RFC 4180）。 */
  static final String LINE_END = "\r\n";

  private static final String HEADER_LINE =
      String.join(",", "予約ID", "リソース名", "申請者名", "開始日時", "終了日時", "目的", "承認状態") + LINE_END;

  private static final DateTimeFormatter DATE_TIME =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

  /** 数式として解釈されうる先頭文字（要件 RPT-06）。 */
  private static final String FORMULA_PREFIXES = "=+-@";

  private ReservationCsvFormatter() {}

  /**
   * ヘッダ行（末尾の改行を含む）を返す。
   *
   * @return ヘッダ行
   */
  public static String header() {
    return HEADER_LINE;
  }

  /**
   * 1 行ぶんの CSV（末尾の改行を含む）を返す。
   *
   * @param row 行の値
   * @return CSV の 1 行
   */
  public static String row(ReservationCsvRow row) {
    return String.join(
            ",",
            cell(row.id()),
            cell(row.resourceName()),
            cell(row.requesterName()),
            cell(formatDateTime(row.startAt())),
            cell(formatDateTime(row.endAt())),
            cell(row.purpose()),
            cell(statusLabel(row.status())))
        + LINE_END;
  }

  /**
   * CSV インジェクション対策。先頭が {@code = + - @} のとき、先頭に {@code '} を付ける。
   *
   * <p>すでに先頭が {@code '} の値や、{@code null}（空文字として扱う）には何もしない。
   *
   * @param value セルの値
   * @return 無害化した値
   */
  public static String sanitize(String value) {
    if (value == null) {
      return "";
    }
    if (!value.isEmpty() && FORMULA_PREFIXES.indexOf(value.charAt(0)) >= 0) {
      return "'" + value;
    }
    return value;
  }

  /**
   * RFC 4180 のエスケープ。{@code , " \r \n} を含む値は {@code "} で囲み、内部の {@code "} は {@code ""} にする。
   *
   * @param value セルの値
   * @return エスケープ済みの値
   */
  public static String escape(String value) {
    if (value == null) {
      return "";
    }
    boolean needsQuote =
        value.indexOf(',') >= 0
            || value.indexOf('"') >= 0
            || value.indexOf('\r') >= 0
            || value.indexOf('\n') >= 0;
    if (!needsQuote) {
      return value;
    }
    return "\"" + value.replace("\"", "\"\"") + "\"";
  }

  /**
   * 承認状態の日本語ラベル（フロントの {@code labels.ts} の {@code RESERVATION_STATUS_LABELS} と同一）。
   *
   * @param status 予約ステータス
   * @return 日本語ラベル
   */
  public static String statusLabel(ReservationStatus status) {
    if (status == null) {
      return "";
    }
    return switch (status) {
      case DRAFT -> "ドラフト";
      case PENDING -> "承認待ち";
      case APPROVED -> "承認済み";
      case REJECTED -> "却下";
      case CANCELLED -> "キャンセル済み";
    };
  }

  private static String cell(String value) {
    return escape(sanitize(value));
  }

  private static String formatDateTime(LocalDateTime dateTime) {
    return dateTime == null ? "" : DATE_TIME.format(dateTime);
  }
}
