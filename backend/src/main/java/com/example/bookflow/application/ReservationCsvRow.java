package com.example.bookflow.application;

import com.example.bookflow.domain.Reservation;
import com.example.bookflow.domain.ReservationStatus;
import java.time.LocalDateTime;

/**
 * 予約 CSV の 1 行ぶんの値（{@code api-spec.md §帳票出力} の 7 列）。
 *
 * <p>{@link Reservation} の LAZY 関連（リソース・申請者）に触れる値をトランザクション内で取り出し、 トランザクションの外（書き出し）へ持ち出すための DTO。
 *
 * @param id 予約 ID（UUID の文字列表記）
 * @param resourceName リソース名
 * @param requesterName 申請者名
 * @param startAt 利用開始日時
 * @param endAt 利用終了日時
 * @param purpose 利用目的
 * @param status 承認状態
 */
public record ReservationCsvRow(
    String id,
    String resourceName,
    String requesterName,
    LocalDateTime startAt,
    LocalDateTime endAt,
    String purpose,
    ReservationStatus status) {

  /**
   * 予約エンティティから行を作る。
   *
   * <p>{@code resource} と {@code requester} は LAZY のため、トランザクション内で呼び出すこと。
   *
   * @param r 予約エンティティ
   * @return CSV 1 行ぶんの値
   */
  public static ReservationCsvRow from(Reservation r) {
    return new ReservationCsvRow(
        r.getId().toString(),
        r.getResource().getName(),
        r.getRequester().getName(),
        r.getStartAt(),
        r.getEndAt(),
        r.getPurpose(),
        r.getStatus());
  }
}
