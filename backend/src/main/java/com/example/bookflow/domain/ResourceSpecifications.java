package com.example.bookflow.domain;

import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/**
 * {@link Resource} の動的検索条件（キーワード検索つき一覧用）。
 *
 * <p>カテゴリ・有効フラグ・キーワードは「指定されたものだけ」AND で組み合わせる。 既存の {@code findBy...} 派生クエリでは条件の組み合わせごとに
 * メソッドが増えるため、キーワードを含む検索だけこの Specification で表現する。
 */
public final class ResourceSpecifications {

  /** LIKE のエスケープ文字。 */
  private static final char ESCAPE = '\\';

  private ResourceSpecifications() {}

  /**
   * 一覧検索の条件を組み立てる。
   *
   * @param category カテゴリ（null なら条件に含めない）
   * @param activeOnly true なら {@code is_active = true} のみ（非 ADMIN 用）
   * @param keyword 検索キーワード（trim 済み・空でないこと）
   * @return 組み立てた条件
   */
  public static Specification<Resource> search(
      ResourceCategory category, boolean activeOnly, String keyword) {
    Specification<Resource> spec = nameOrDescriptionContains(keyword);
    if (category != null) {
      spec = spec.and((root, query, cb) -> cb.equal(root.get("category"), category));
    }
    if (activeOnly) {
      spec = spec.and((root, query, cb) -> cb.isTrue(root.get("isActive")));
    }
    return spec;
  }

  /**
   * {@code name} または {@code description} に部分一致（大文字・小文字を区別しない）。
   *
   * <p>{@code description} が null の行は {@code LIKE} が UNKNOWN になるだけで、 {@code name} 側の一致で判定される（OR
   * のため）。
   */
  private static Specification<Resource> nameOrDescriptionContains(String keyword) {
    String pattern = "%" + escapeLike(keyword.toLowerCase(Locale.ROOT)) + "%";
    return (root, query, cb) ->
        cb.or(
            cb.like(cb.lower(root.get("name")), pattern, ESCAPE),
            cb.like(cb.lower(root.get("description")), pattern, ESCAPE));
  }

  /** LIKE のワイルドカード（{@code %} {@code _}）とエスケープ文字自体を通常文字として扱うためにエスケープする。 */
  static String escapeLike(String value) {
    return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
