package com.example.bookflow.domain;

import java.time.LocalDateTime;
import java.util.Collection;
import org.springframework.data.jpa.domain.Specification;

/**
 * {@link Reservation} の検索条件（JPA Specification）。
 *
 * <p>帳票出力で、開始日時の範囲とステータスを任意に組み合わせるために使う。値の null 判定を JPQL に持ち込まないため、条件ごとに Specification
 * を分け、指定された条件だけを AND で結合する。
 */
public final class ReservationSpecifications {

  private ReservationSpecifications() {}

  /**
   * 開始日時が指定日時以降である。
   *
   * @param fromAt 下限（この日時を含む）
   * @return 条件
   */
  public static Specification<Reservation> startAtOnOrAfter(LocalDateTime fromAt) {
    return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("startAt"), fromAt);
  }

  /**
   * 開始日時が指定日時より前である。
   *
   * @param toAt 上限（この日時を含まない）
   * @return 条件
   */
  public static Specification<Reservation> startAtBefore(LocalDateTime toAt) {
    return (root, query, cb) -> cb.lessThan(root.get("startAt"), toAt);
  }

  /**
   * ステータスが指定のいずれかである。
   *
   * @param statuses 空でないステータス群
   * @return 条件
   */
  public static Specification<Reservation> statusIn(Collection<ReservationStatus> statuses) {
    return (root, query, cb) -> root.get("status").in(statuses);
  }

  /**
   * リソースと申請者を同時に取得する（N+1 を避ける）。
   *
   * <p>件数取得のクエリには fetch を付けない。
   *
   * @return 条件
   */
  public static Specification<Reservation> fetchResourceAndRequester() {
    return (root, query, cb) -> {
      if (query != null && !Long.class.equals(query.getResultType())) {
        root.fetch("resource");
        root.fetch("requester");
      }
      return cb.conjunction();
    };
  }
}
