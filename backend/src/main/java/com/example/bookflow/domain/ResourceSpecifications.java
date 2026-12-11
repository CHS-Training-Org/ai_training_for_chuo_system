package com.example.bookflow.domain;

import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/**
 * {@link Resource} の一覧検索条件（{@link Specification}）。
 *
 * <p>カテゴリ・有効フラグ・キーワードの 3 条件を AND で組み合わせる。 条件を足すたびに {@link ResourceRepository}
 * の派生クエリが組み合わせ数だけ増えるのを避けるため、 条件ごとに独立した {@link Specification} として持つ。
 */
public final class ResourceSpecifications {

  /** LIKE のエスケープ文字。 */
  private static final char ESCAPE_CHAR = '\\';

  private ResourceSpecifications() {}

  /**
   * 一覧検索の条件をまとめて組み立てる。
   *
   * @param category カテゴリ（null の場合は絞り込まない）
   * @param activeOnly true の場合は {@code is_active = true} のリソースのみ（ADMIN 以外）
   * @param keyword キーワード（null・空・空白のみの場合は絞り込まない）
   * @return AND 条件でまとめた {@link Specification}
   */
  public static Specification<Resource> search(
      ResourceCategory category, boolean activeOnly, String keyword) {
    Specification<Resource> spec = (root, query, cb) -> cb.conjunction();
    if (category != null) {
      spec = spec.and(hasCategory(category));
    }
    if (activeOnly) {
      spec = spec.and(isActive());
    }
    String normalized = normalizeKeyword(keyword);
    if (normalized != null) {
      spec = spec.and(keywordMatches(normalized));
    }
    return spec;
  }

  /** カテゴリが一致する。 */
  static Specification<Resource> hasCategory(ResourceCategory category) {
    return (root, query, cb) -> cb.equal(root.get("category"), category);
  }

  /** 有効（{@code is_active = true}）である。 */
  static Specification<Resource> isActive() {
    return (root, query, cb) -> cb.isTrue(root.get("isActive"));
  }

  /**
   * 名称または説明文にキーワードを含む（大文字・小文字を区別しない部分一致）。
   *
   * <p>{@code %}・{@code _}・{@code \} はリテラルとして扱う。 説明文が null の行は、名称のみで判定される（{@code NULL LIKE ...}
   * は真にならないだけでエラーにならない）。
   *
   * @param normalizedKeyword {@link #normalizeKeyword} 済みの空でないキーワード
   */
  static Specification<Resource> keywordMatches(String normalizedKeyword) {
    String pattern = "%" + escapeLike(normalizedKeyword.toLowerCase(Locale.ROOT)) + "%";
    return (root, query, cb) ->
        cb.or(
            cb.like(cb.lower(root.get("name")), pattern, ESCAPE_CHAR),
            cb.like(cb.lower(root.get("description")), pattern, ESCAPE_CHAR));
  }

  /**
   * キーワードの前後の空白を除去する。全角スペースも空白として除去する。
   *
   * <p>{@link String#strip()} は Unicode の空白（U+3000 を含む）を除去する。{@code trim()} は全角スペースを除去できないため使わない。
   *
   * @param keyword 入力されたキーワード
   * @return 除去後のキーワード。null・空・空白のみの場合は null（未指定扱い）
   */
  public static String normalizeKeyword(String keyword) {
    if (keyword == null) {
      return null;
    }
    String stripped = keyword.strip();
    return stripped.isEmpty() ? null : stripped;
  }

  /** LIKE のワイルドカードとエスケープ文字をエスケープする（エスケープ文字を先に処理する）。 */
  private static String escapeLike(String value) {
    return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
