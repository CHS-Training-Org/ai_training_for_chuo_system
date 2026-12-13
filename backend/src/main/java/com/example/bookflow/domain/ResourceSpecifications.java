package com.example.bookflow.domain;

import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/**
 * {@link Resource} の検索条件（JPA {@link Specification}）を提供する。
 *
 * <p>条件 1 つ分を述語に変換する部品だけを持つ。どの条件をどう組み合わせるか（AND・ロール判定・keyword の正規化）は {@link
 * com.example.bookflow.application.ResourceService} の責務。
 *
 * <p>キーワードの部分一致は {@code ILIKE} を使わず、両辺を小文字にした {@code LIKE} で行う（PostgreSQL と テスト用の H2 で同じ動作にするため）。
 */
public final class ResourceSpecifications {

  /** LIKE のエスケープ文字。 */
  private static final char ESCAPE_CHAR = '\\';

  private ResourceSpecifications() {}

  /**
   * 有効なリソース（{@code is_active = true}）に限定する。
   *
   * @return Specification
   */
  public static Specification<Resource> isActive() {
    return (root, query, cb) -> cb.isTrue(root.get("isActive"));
  }

  /**
   * カテゴリが一致するリソースに限定する。
   *
   * @param category カテゴリ（null 不可）
   * @return Specification
   */
  public static Specification<Resource> hasCategory(ResourceCategory category) {
    return (root, query, cb) -> cb.equal(root.get("category"), category);
  }

  /**
   * 名称または説明にキーワードを含むリソースに限定する（部分一致・大文字小文字を区別しない）。
   *
   * <p>{@code %} {@code _} {@code \} はエスケープし、文字そのものとして検索する。説明が null のリソースは名称だけで判定される。
   *
   * @param keyword 前後の空白を除いた、空でないキーワード
   * @return Specification
   */
  public static Specification<Resource> keywordContains(String keyword) {
    String pattern = "%" + escapeLike(keyword.toLowerCase(Locale.ROOT)) + "%";
    return (root, query, cb) ->
        cb.or(
            cb.like(cb.lower(root.get("name")), pattern, ESCAPE_CHAR),
            cb.like(cb.lower(root.get("description")), pattern, ESCAPE_CHAR));
  }

  /**
   * LIKE のメタ文字（{@code \} {@code %} {@code _}）をエスケープする。
   *
   * @param value エスケープ前の文字列
   * @return エスケープ後の文字列
   */
  static String escapeLike(String value) {
    return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
