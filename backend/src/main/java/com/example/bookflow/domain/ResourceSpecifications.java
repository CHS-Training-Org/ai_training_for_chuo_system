package com.example.bookflow.domain;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/** {@link Resource} の検索条件。 */
public final class ResourceSpecifications {

  private static final char LIKE_ESCAPE = '\\';

  private ResourceSpecifications() {}

  /**
   * カテゴリ・有効フラグ・キーワードを AND で結んだ検索条件を返す。
   *
   * @param category カテゴリ（null の場合は全カテゴリ）
   * @param activeOnly true の場合は有効なリソースのみ
   * @param likePattern 小文字化し、{@code \} でエスケープした LIKE パターン。名称または説明と照合する
   * @return 検索条件
   */
  public static Specification<Resource> search(
      ResourceCategory category, boolean activeOnly, String likePattern) {
    return (root, query, builder) -> {
      List<Predicate> predicates = new ArrayList<>();
      if (category != null) {
        predicates.add(builder.equal(root.get("category"), category));
      }
      if (activeOnly) {
        predicates.add(builder.isTrue(root.<Boolean>get("isActive")));
      }
      predicates.add(
          builder.or(
              builder.like(builder.lower(root.<String>get("name")), likePattern, LIKE_ESCAPE),
              builder.like(
                  builder.lower(root.<String>get("description")), likePattern, LIKE_ESCAPE)));
      return builder.and(predicates.toArray(Predicate[]::new));
    };
  }
}
