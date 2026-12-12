package com.example.bookflow.domain;

import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/**
 * {@link Resource} の一覧検索条件を組み立てる {@link Specification} のファクトリ。
 *
 * <p>{@link ResourceRepository#findAll(Specification)} / {@link
 * ResourceRepository#findAll(Specification, org.springframework.data.domain.Pageable)} に渡す。 各条件は
 * {@link Specification#and(Specification)} で AND 合成して使う。
 */
public final class ResourceSpecifications {

  /** LIKE のエスケープ文字。 */
  private static final char ESCAPE = '\\';

  private ResourceSpecifications() {}

  /**
   * 有効なリソース（{@code is_active = true}）のみに絞る。
   *
   * @return 条件
   */
  public static Specification<Resource> isActive() {
    return (root, query, cb) -> cb.isTrue(root.get("isActive"));
  }

  /**
   * 指定カテゴリのリソースに絞る。
   *
   * @param category カテゴリ（必須）
   * @return 条件
   */
  public static Specification<Resource> categoryEquals(ResourceCategory category) {
    return (root, query, cb) -> cb.equal(root.get("category"), category);
  }

  /**
   * 名称または説明にキーワードを含むリソースに絞る（大文字・小文字を区別しない部分一致）。
   *
   * <p>キーワード中の {@code %} {@code _} {@code \} はワイルドカードではなく通常の文字として扱う。 説明が NULL
   * のリソースは、名称が一致した場合だけ対象になる。
   *
   * @param keyword キーワード（呼び出し側で trim 済み・空でないこと）
   * @return 条件
   */
  public static Specification<Resource> keywordContains(String keyword) {
    String pattern = "%" + escapeLike(keyword.toLowerCase(Locale.ROOT)) + "%";
    return (root, query, cb) ->
        cb.or(
            cb.like(cb.lower(root.get("name")), pattern, ESCAPE),
            cb.like(cb.lower(root.get("description")), pattern, ESCAPE));
  }

  /** LIKE の特殊文字（エスケープ文字自身・{@code %}・{@code _}）をエスケープする。 */
  private static String escapeLike(String value) {
    return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
