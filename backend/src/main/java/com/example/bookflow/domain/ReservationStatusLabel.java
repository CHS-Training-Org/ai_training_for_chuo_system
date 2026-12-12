package com.example.bookflow.domain;

/**
 * 予約ステータスの日本語ラベル。
 *
 * <p>帳票（CSV）の「承認状態」列で使う。画面の表示名（フロントエンドの {@code RESERVATION_STATUS_LABELS}）と同じ表記にそろえる。
 */
public final class ReservationStatusLabel {

  private ReservationStatusLabel() {}

  /**
   * ステータスに対応する日本語ラベルを返す。
   *
   * @param status 予約ステータス
   * @return 日本語ラベル
   */
  public static String of(ReservationStatus status) {
    return switch (status) {
      case DRAFT -> "ドラフト";
      case PENDING -> "承認待ち";
      case APPROVED -> "承認済み";
      case REJECTED -> "却下";
      case CANCELLED -> "キャンセル済み";
    };
  }
}
