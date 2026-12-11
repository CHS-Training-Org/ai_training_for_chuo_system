package com.example.bookflow.domain;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/**
 * リソース一覧のキーワード検索を含む絞り込み条件を組み立てる Specification 群。
 *
 * <p>すべての条件は AND で結合する。{@code null} の条件は適用しない。
 */
public final class ResourceSpecifications {

  private static final char LIKE_ESCAPE = '\\';

  private ResourceSpecifications() {}

  /**
   * カテゴリ・有効フラグ・キーワードで絞り込む Specification を返す。
   *
   * @param category カテゴリ（{@code null} なら絞り込まない）
   * @param activeOnly {@code true} なら {@code is_active = true} のリソースのみ
   * @param keyword リソース名または説明への部分一致キーワード（大文字小文字を区別しない。{@code null} または空なら絞り込まない）
   * @return 絞り込み条件
   */
  public static Specification<Resource> search(
      ResourceCategory category, boolean activeOnly, String keyword) {
    return (root, query, cb) -> {
      List<Predicate> predicates = new ArrayList<>();
      if (category != null) {
        predicates.add(cb.equal(root.get("category"), category));
      }
      if (activeOnly) {
        predicates.add(cb.isTrue(root.get("isActive")));
      }
      String normalized = normalizeKeyword(keyword);
      if (!normalized.isEmpty()) {
        String pattern = "%" + escapeLike(normalized.toLowerCase()) + "%";
        // description は NULL 可。NULL への LIKE は不一致になるため name 一致のみ OR で拾われる
        predicates.add(
            cb.or(
                cb.like(cb.lower(root.get("name")), pattern, LIKE_ESCAPE),
                cb.like(cb.lower(root.get("description")), pattern, LIKE_ESCAPE)));
      }
      return cb.and(predicates.toArray(new Predicate[0]));
    };
  }

  /** キーワードの前後空白を除去する（{@code null} は空文字）。 */
  public static String normalizeKeyword(String keyword) {
    return keyword == null ? "" : keyword.trim();
  }

  /** LIKE のワイルドカード（{@code %} {@code _}）とエスケープ文字自身を文字として扱えるようにする。 */
  static String escapeLike(String value) {
    return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
