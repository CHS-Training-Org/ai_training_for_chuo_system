package com.example.bookflow.domain;

import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/**
 * {@link Resource} 一覧の絞り込み条件（{@link Specification}）。
 *
 * <p>有効フラグ・カテゴリ・キーワードの各条件を部品として提供する。組み合わせは {@link Specification#and} で AND 結合する。
 * 引数が「条件なし」を表す値（null・空白のみ）の場合は、{@link Specification#unrestricted()}（絞り込まない条件）を返す。 Spring Data JPA 4
 * では {@code Specification.and(null)} が許されないため、{@code null} は返さない。
 */
public final class ResourceSpecifications {

  private static final char ESCAPE_CHAR = '\\';

  private ResourceSpecifications() {}

  /** 有効リソース（{@code is_active = true}）のみに絞る。 */
  public static Specification<Resource> active() {
    return (root, query, cb) -> cb.isTrue(root.get("isActive"));
  }

  /**
   * カテゴリで絞る。
   *
   * @param category カテゴリ（null の場合は絞らない）
   */
  public static Specification<Resource> hasCategory(ResourceCategory category) {
    if (category == null) {
      return Specification.unrestricted();
    }
    return (root, query, cb) -> cb.equal(root.get("category"), category);
  }

  /**
   * 名称または説明にキーワードを含むリソースに絞る（部分一致・大文字小文字を区別しない）。
   *
   * <p>前後の空白は取り除く。空文字・空白のみは未指定として扱う。{@code %} {@code _} {@code \} はワイルドカードではなく通常の文字として扱う。
   *
   * @param keyword キーワード（null・空白のみの場合は絞らない）
   */
  public static Specification<Resource> keywordContains(String keyword) {
    if (keyword == null || keyword.isBlank()) {
      return Specification.unrestricted();
    }
    String pattern = "%" + escapeLike(keyword.strip().toLowerCase(Locale.ROOT)) + "%";
    return (root, query, cb) ->
        cb.or(
            cb.like(cb.lower(root.get("name")), pattern, ESCAPE_CHAR),
            cb.like(cb.lower(root.get("description")), pattern, ESCAPE_CHAR));
  }

  /** LIKE のメタ文字（{@code \} {@code %} {@code _}）をエスケープする。 */
  private static String escapeLike(String value) {
    return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
