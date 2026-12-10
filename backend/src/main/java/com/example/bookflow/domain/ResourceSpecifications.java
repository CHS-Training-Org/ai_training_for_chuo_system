package com.example.bookflow.domain;

import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/**
 * {@link Resource} の一覧検索条件を組み立てる {@link Specification} 群。
 *
 * <p>条件ごとに独立した Specification にし、{@link Specification#and} で合成する。 引数が {@code
 * null}（キーワードは空白のみの場合も含む）の場合は 「条件なし」の Specification を返すので、呼び出し側で分岐する必要がない。
 */
public final class ResourceSpecifications {

  /** LIKE のエスケープ文字。{@code escape} 句にも同じ文字を渡す。 */
  static final char LIKE_ESCAPE = '\\';

  private ResourceSpecifications() {}

  /** 有効（{@code is_active = true}）なリソースのみに絞る。 */
  public static Specification<Resource> activeOnly() {
    return (root, query, cb) -> cb.isTrue(root.get("isActive"));
  }

  /** カテゴリで絞る。{@code category} が {@code null} なら条件なし。 */
  public static Specification<Resource> hasCategory(ResourceCategory category) {
    if (category == null) {
      return Specification.unrestricted();
    }
    return (root, query, cb) -> cb.equal(root.get("category"), category);
  }

  /**
   * 名前または説明への部分一致で絞る（大文字・小文字は区別しない）。
   *
   * <p>前後の空白は除去する。除去後に空なら条件なし。{@code %}・{@code _}・{@code \} はリテラル文字として扱う。 {@code description} が
   * {@code null} のリソースは、{@code name} が一致すれば残る（{@code NULL} との比較は偽になるだけで、OR の相手には影響しない）。
   */
  public static Specification<Resource> matchesKeyword(String keyword) {
    if (keyword == null || keyword.isBlank()) {
      return Specification.unrestricted();
    }
    String pattern = "%" + escapeLike(keyword.strip().toLowerCase(Locale.ROOT)) + "%";
    return (root, query, cb) ->
        cb.or(
            cb.like(cb.lower(root.get("name")), pattern, LIKE_ESCAPE),
            cb.like(cb.lower(root.get("description")), pattern, LIKE_ESCAPE));
  }

  /** LIKE のワイルドカードとエスケープ文字自身をエスケープする（エスケープ文字を最初に処理する）。 */
  static String escapeLike(String value) {
    return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
