package com.example.bookflow.domain;

import jakarta.persistence.criteria.Predicate;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/**
 * {@link Resource} の検索条件（JPA Specification）。
 *
 * <p>キーワード検索の経路で、カテゴリ・有効フラグ・キーワードを AND で組み合わせるために使う。
 */
public final class ResourceSpecifications {

  /** LIKE のエスケープ文字。 */
  private static final char ESCAPE = '\\';

  private ResourceSpecifications() {}

  /**
   * LIKE の特殊文字（{@code %} {@code _} とエスケープ文字自身）をリテラルとして扱うためにエスケープする。
   *
   * @param value 検索語
   * @return エスケープ済みの検索語
   */
  public static String escapeLike(String value) {
    return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }

  /**
   * 名称または説明に、キーワードを部分一致（大文字・小文字を区別しない）で含む。
   *
   * <p>説明が null のリソースは、説明では一致しない。
   *
   * @param keyword trim 済みで空でない検索語
   * @return 条件
   */
  public static Specification<Resource> keywordContains(String keyword) {
    String pattern = "%" + escapeLike(keyword.toLowerCase(Locale.ROOT)) + "%";
    return (root, query, cb) -> {
      Predicate byName = cb.like(cb.lower(root.get("name")), pattern, ESCAPE);
      Predicate byDescription = cb.like(cb.lower(root.get("description")), pattern, ESCAPE);
      return cb.or(byName, byDescription);
    };
  }

  /**
   * カテゴリが一致する。
   *
   * @param category カテゴリ
   * @return 条件
   */
  public static Specification<Resource> categoryEquals(ResourceCategory category) {
    return (root, query, cb) -> cb.equal(root.get("category"), category);
  }

  /**
   * 有効なリソースのみ。
   *
   * @return 条件
   */
  public static Specification<Resource> activeOnly() {
    return (root, query, cb) -> cb.isTrue(root.get("isActive"));
  }
}
