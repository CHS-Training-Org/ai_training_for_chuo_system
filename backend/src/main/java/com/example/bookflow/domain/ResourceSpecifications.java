package com.example.bookflow.domain;

import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/**
 * {@link Resource} 一覧の絞り込み条件（Specification）。
 *
 * <p>カテゴリ・有効フラグ・キーワードを個別の条件として提供し、{@link #of} で AND 合成する。 条件の組み合わせごとに Repository
 * のメソッドを増やさないための部品である。
 */
public final class ResourceSpecifications {

  /** LIKE のエスケープ文字。 */
  private static final char ESCAPE = '\\';

  private ResourceSpecifications() {}

  /**
   * 一覧用の条件を AND で合成する。
   *
   * @param category カテゴリ（null の場合は条件なし）
   * @param keyword キーワード（null・空・空白のみの場合は条件なし）
   * @param activeOnly true の場合は {@code is_active = true} のみ（ADMIN 以外）
   * @return 合成した条件
   */
  public static Specification<Resource> of(
      ResourceCategory category, String keyword, boolean activeOnly) {
    Specification<Resource> spec = hasCategory(category).and(matchesKeyword(keyword));
    return activeOnly ? spec.and(isActive()) : spec;
  }

  /** カテゴリが一致する（null の場合は条件なし）。 */
  public static Specification<Resource> hasCategory(ResourceCategory category) {
    return (root, query, cb) -> category == null ? null : cb.equal(root.get("category"), category);
  }

  /** 有効リソースのみ。 */
  public static Specification<Resource> isActive() {
    return (root, query, cb) -> cb.isTrue(root.get("isActive"));
  }

  /**
   * 名称または説明にキーワードを含む（部分一致・大文字小文字を区別しない）。
   *
   * <p>前後の空白は除去し、空文字・空白のみは条件なしとして扱う。 {@code %} {@code _} {@code \} はワイルドカードではなく文字として扱う。
   */
  public static Specification<Resource> matchesKeyword(String keyword) {
    String trimmed = keyword == null ? "" : keyword.trim();
    if (trimmed.isEmpty()) {
      return (root, query, cb) -> null;
    }
    String pattern = "%" + escapeLike(trimmed.toLowerCase(Locale.ROOT)) + "%";
    return (root, query, cb) -> {
      Expression<String> name = cb.lower(root.get("name"));
      Expression<String> description = cb.lower(root.get("description"));
      Predicate byName = cb.like(name, pattern, ESCAPE);
      // description は NULL 可。NULL は LIKE に一致しないため、name 側のみで判定される。
      Predicate byDescription = cb.like(description, pattern, ESCAPE);
      return cb.or(byName, byDescription);
    };
  }

  /** LIKE のメタ文字をエスケープする。 */
  static String escapeLike(String value) {
    return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
