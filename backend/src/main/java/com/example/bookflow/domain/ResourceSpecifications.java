package com.example.bookflow.domain;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/**
 * リソース一覧の検索条件（{@link Specification}）を組み立てる。
 *
 * <p>有効リソースのみ・カテゴリ・キーワードの 3 条件を AND で合成する。 条件の組み合わせごとに Repository のメソッドを増やさずに済む。
 */
public final class ResourceSpecifications {

  private static final char ESCAPE = '\\';

  private ResourceSpecifications() {}

  /**
   * 一覧の検索条件を返す。
   *
   * @param activeOnly true の場合は {@code is_active = true} のリソースのみ
   * @param category カテゴリ（null の場合は絞り込まない）
   * @param keyword キーワード（null・空白のみの場合は絞り込まない）
   * @return 3 条件を AND で合成した検索条件
   */
  public static Specification<Resource> search(
      boolean activeOnly, ResourceCategory category, String keyword) {
    return (root, query, cb) -> {
      List<Predicate> predicates = new ArrayList<>();
      if (activeOnly) {
        predicates.add(cb.isTrue(root.get("isActive")));
      }
      if (category != null) {
        predicates.add(cb.equal(root.get("category"), category));
      }
      String trimmed = keyword == null ? "" : keyword.trim();
      if (!trimmed.isEmpty()) {
        String pattern = "%" + escapeLike(trimmed.toLowerCase(Locale.ROOT)) + "%";
        predicates.add(
            cb.or(
                cb.like(cb.lower(root.get("name")), pattern, ESCAPE),
                cb.like(cb.lower(root.get("description")), pattern, ESCAPE)));
      }
      return cb.and(predicates.toArray(new Predicate[0]));
    };
  }

  /** LIKE のワイルドカード（{@code %} {@code _}）とエスケープ文字を通常の文字として扱えるようにする。 */
  private static String escapeLike(String value) {
    return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
