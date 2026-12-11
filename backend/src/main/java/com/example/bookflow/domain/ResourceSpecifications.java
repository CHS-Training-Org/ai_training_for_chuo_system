package com.example.bookflow.domain;

import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/**
 * {@link Resource} の検索条件（{@link Specification}）。
 *
 * <p>キーワード検索（{@code GET /api/resources?keyword=}）で、カテゴリ・有効フラグの条件と AND で組み合わせるために使う。
 */
public final class ResourceSpecifications {

  /** LIKE のエスケープ文字。 */
  private static final char ESCAPE = '\\';

  private ResourceSpecifications() {}

  /**
   * 名称または説明に keyword を含む（大文字・小文字を区別しない部分一致）。
   *
   * <p>keyword 内の {@code %} {@code _} {@code \} はワイルドカードではなく文字として扱う。 description が null
   * の行は名称のみで判定される。
   *
   * @param keyword 検索語（null・空は不可。呼び出し側で除去済みであること）
   */
  public static Specification<Resource> keywordContains(String keyword) {
    String pattern = "%" + escapeLike(keyword.toLowerCase(Locale.ROOT)) + "%";
    return (root, query, cb) ->
        cb.or(
            cb.like(cb.lower(root.get("name")), pattern, ESCAPE),
            cb.like(cb.lower(root.get("description")), pattern, ESCAPE));
  }

  /** 有効リソース（{@code is_active = true}）のみ。 */
  public static Specification<Resource> isActive() {
    return (root, query, cb) -> cb.isTrue(root.get("isActive"));
  }

  /** 指定カテゴリのみ。 */
  public static Specification<Resource> hasCategory(ResourceCategory category) {
    return (root, query, cb) -> cb.equal(root.get("category"), category);
  }

  private static String escapeLike(String value) {
    return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
