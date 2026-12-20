package com.example.bookflow.domain;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/**
 * {@link Resource} の検索条件を組み立てる {@link Specification} のファクトリ。
 *
 * <p>{@code GET /api/resources} のキーワード検索（api-spec.md §リソース 準拠）で使う。 すべての条件は AND で結合する。
 *
 * <ul>
 *   <li>{@code category}：指定時のみ完全一致で絞り込む
 *   <li>{@code activeOnly}：{@code true} のとき {@code is_active = true} のリソースに限る（ADMIN 以外）
 *   <li>{@code keyword}：{@code name} または {@code description} への部分一致。英字の大文字小文字は区別しない
 * </ul>
 *
 * <p>キーワードの前後の空白の除去は呼び出し側（Service）の責務である。 ここでは {@code null} と空白のみの値を「条件なし」として扱うが、
 * 前後の空白は検索文字列の一部としてそのまま使う。 ひらがな・カタカナ、全角・半角は同一視しない。
 */
public final class ResourceSpecifications {

  /** LIKE のエスケープ文字。 */
  private static final char ESCAPE = '\\';

  private ResourceSpecifications() {}

  /**
   * リソース検索の条件を返す。
   *
   * @param category カテゴリ（null の場合は絞り込まない）
   * @param keyword キーワード（null または空白のみの場合は絞り込まない）
   * @param activeOnly true の場合は有効（{@code is_active = true}）なリソースのみ
   * @return 各条件を AND で結合した {@link Specification}
   */
  public static Specification<Resource> search(
      ResourceCategory category, String keyword, boolean activeOnly) {
    return (root, query, cb) -> {
      List<Predicate> predicates = new ArrayList<>();
      if (category != null) {
        predicates.add(cb.equal(root.get("category"), category));
      }
      if (activeOnly) {
        predicates.add(cb.isTrue(root.get("isActive")));
      }
      if (keyword != null && !keyword.isBlank()) {
        String pattern = "%" + escapeLike(keyword.toLowerCase(Locale.ROOT)) + "%";
        predicates.add(
            cb.or(
                cb.like(cb.lower(root.get("name")), pattern, ESCAPE),
                cb.like(cb.lower(root.get("description")), pattern, ESCAPE)));
      }
      return cb.and(predicates.toArray(new Predicate[0]));
    };
  }

  /**
   * LIKE のワイルドカード（{@code %} {@code _}）とエスケープ文字自体を、通常の文字として扱うようにエスケープする。
   *
   * <p>エスケープ文字を先に置換しないと、後から付けたエスケープ文字が二重に処理される。
   */
  private static String escapeLike(String value) {
    return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
