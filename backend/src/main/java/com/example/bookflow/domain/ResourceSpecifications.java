package com.example.bookflow.domain;

import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/**
 * {@link Resource} 一覧の絞り込み条件（JPA Specification）。
 *
 * <p>ロール別の有効フラグ、カテゴリ、キーワードを独立した条件として組み立て、 AND で組み合わせる。派生クエリのように条件の組み合わせごとにメソッドを増やさずに済む（ADR-012）。
 *
 * <p>キーワード検索は {@code name} または {@code description} への部分一致で、大文字・小文字を区別しない。 テスト DB の H2 では {@code
 * ILIKE} が使えないため、{@code lower()} による比較で実現する。 {@code %} と {@code _} は LIKE のワイルドカードではなく通常の文字として扱う。
 */
public final class ResourceSpecifications {

  /** LIKE のエスケープ文字。 */
  private static final char ESCAPE_CHAR = '\\';

  private ResourceSpecifications() {}

  /**
   * 一覧取得用の条件をまとめて組み立てる。
   *
   * @param category カテゴリ（null の場合は全カテゴリ）
   * @param keyword キーワード（null・空白のみの場合は条件なし）
   * @param isAdmin ADMIN であれば無効（{@code is_active = false}）のリソースも含める
   * @return AND で結合した条件
   */
  public static Specification<Resource> forList(
      ResourceCategory category, String keyword, boolean isAdmin) {
    Specification<Resource> spec = byCategory(category).and(keywordContains(keyword));
    return isAdmin ? spec : spec.and(active());
  }

  /** 有効（{@code is_active = true}）なリソースのみ。 */
  static Specification<Resource> active() {
    return (root, query, cb) -> cb.isTrue(root.get("isActive"));
  }

  /**
   * カテゴリが一致するリソース。
   *
   * @param category カテゴリ（null の場合は条件なし）
   */
  static Specification<Resource> byCategory(ResourceCategory category) {
    if (category == null) {
      return Specification.unrestricted();
    }
    return (root, query, cb) -> cb.equal(root.get("category"), category);
  }

  /**
   * {@code name} または {@code description} にキーワードを含むリソース（大文字・小文字を区別しない）。
   *
   * <p>{@code description} が null でも、{@code name} が一致すれば対象になる。
   *
   * @param keyword キーワード（null・空白のみの場合は条件なし）
   */
  static Specification<Resource> keywordContains(String keyword) {
    String normalized = normalizeKeyword(keyword);
    if (normalized == null) {
      return Specification.unrestricted();
    }
    String pattern = "%" + escapeLike(normalized.toLowerCase(Locale.ROOT)) + "%";
    return (root, query, cb) ->
        cb.or(
            cb.like(cb.lower(root.<String>get("name")), pattern, ESCAPE_CHAR),
            cb.like(cb.lower(root.<String>get("description")), pattern, ESCAPE_CHAR));
  }

  /**
   * キーワードの前後の空白を除去する。除去後に空なら null を返す。
   *
   * <p>全角空白（U+3000）も除去する。内部の空白は通常の文字として残す。
   *
   * @param keyword 入力されたキーワード
   * @return 正規化後のキーワード。条件なしとして扱う場合は null
   */
  static String normalizeKeyword(String keyword) {
    if (keyword == null) {
      return null;
    }
    String stripped = keyword.strip();
    return stripped.isEmpty() ? null : stripped;
  }

  /**
   * LIKE のワイルドカード（{@code %}・{@code _}）とエスケープ文字（{@code \}）をエスケープする。
   *
   * @param value エスケープ前の文字列
   * @return エスケープ後の文字列
   */
  static String escapeLike(String value) {
    return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
