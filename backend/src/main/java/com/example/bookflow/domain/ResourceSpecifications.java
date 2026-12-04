package com.example.bookflow.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/**
 * リソース一覧の検索条件（{@link Specification}）を組み立てる。
 *
 * <p>{@code GET /api/resources} の {@code keyword} を指定したときだけ使う。ロール（ADMIN かどうか）・カテゴリ・キーワードの組み合わせごとに
 * {@link ResourceRepository} のメソッドを増やさないための部品である。
 *
 * <p>キーワードは SQL にパラメータとして渡す（文字列連結しない）。{@code %} と {@code _} はワイルドカードではなく文字として照合する。
 */
public final class ResourceSpecifications {

  /** LIKE のエスケープ文字。 */
  private static final char ESCAPE = '\\';

  private ResourceSpecifications() {}

  /**
   * 一覧の検索条件を組み立てる。
   *
   * <p>ADMIN 以外は有効リソース（{@code is_active = true}）だけを対象にする。カテゴリとキーワードは AND で組み合わせる。
   *
   * @param category カテゴリ（null の場合は絞り込まない）
   * @param keyword キーワード（空白除去済みで、空でないこと）
   * @param isAdmin ADMIN ロールであれば inactive を含む
   * @return 検索条件
   */
  public static Specification<Resource> forList(
      ResourceCategory category, String keyword, boolean isAdmin) {
    List<Specification<Resource>> conditions = new ArrayList<>();
    if (!isAdmin) {
      conditions.add(activeOnly());
    }
    if (category != null) {
      conditions.add(categoryIs(category));
    }
    conditions.add(keywordMatches(keyword));
    return Specification.allOf(conditions);
  }

  /** 有効リソース（{@code is_active = true}）のみ。 */
  static Specification<Resource> activeOnly() {
    return (root, query, cb) -> cb.isTrue(root.get("isActive"));
  }

  /** 指定カテゴリのみ。 */
  static Specification<Resource> categoryIs(ResourceCategory category) {
    return (root, query, cb) -> cb.equal(root.get("category"), category);
  }

  /**
   * 名称または説明にキーワードを含む（大文字・小文字を区別しない部分一致）。
   *
   * <p>{@code description} が null のリソースは、{@code name} が一致すれば対象になる。
   */
  static Specification<Resource> keywordMatches(String keyword) {
    String pattern = "%" + escapeLike(keyword.toLowerCase(Locale.ROOT)) + "%";
    return (root, query, cb) ->
        cb.or(
            cb.like(cb.lower(root.<String>get("name")), pattern, ESCAPE),
            cb.like(cb.lower(root.<String>get("description")), pattern, ESCAPE));
  }

  /**
   * LIKE のワイルドカード（{@code %}、{@code _}）とエスケープ文字そのものを、文字として扱うようにエスケープする。
   *
   * @param value エスケープ前の文字列
   * @return エスケープ後の文字列
   */
  static String escapeLike(String value) {
    return value
        .replace(String.valueOf(ESCAPE), ESCAPE + String.valueOf(ESCAPE))
        .replace("%", ESCAPE + "%")
        .replace("_", ESCAPE + "_");
  }
}
