package com.example.bookflow.domain;

import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/**
 * {@link Resource} の検索条件を組み立てる {@link Specification} のファクトリ。
 *
 * <p>キーワード検索は、リソース名（{@code name}）または説明（{@code description}）への部分一致である。 検索語は {@code LIKE}
 * のワイルドカード（{@code %} {@code _}）とエスケープ文字（{@code \}）をリテラルとして扱うためにエスケープし、 列と検索語の両方を DB の {@code LOWER}
 * で小文字化して比較する（大文字・小文字を区別しない）。
 *
 * <p>{@code description} が NULL のリソースは、{@code LIKE} の結果が不明になるが、 {@code name} が一致すれば OR 全体は真になる。
 * {@code name} は NOT NULL である。
 */
public final class ResourceSpecifications {

  /** {@code LIKE} のエスケープ文字。 */
  private static final char ESCAPE_CHAR = '\\';

  private ResourceSpecifications() {}

  /**
   * カテゴリ・可視範囲・キーワードを AND で組み合わせた検索条件を返す。
   *
   * @param category カテゴリ（null の場合はカテゴリで絞り込まない）
   * @param keyword 正規化済みの検索語（null 不可。前後の空白の除去は呼び出し側の責務）
   * @param activeOnly true の場合は {@code is_active = true} のリソースに限る（非 ADMIN 用）
   * @return 検索条件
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
      Expression<String> pattern = cb.lower(cb.literal(toContainsPattern(keyword)));
      predicates.add(
          cb.or(
              cb.like(cb.lower(root.<String>get("name")), pattern, ESCAPE_CHAR),
              cb.like(cb.lower(root.<String>get("description")), pattern, ESCAPE_CHAR)));
      return cb.and(predicates.toArray(Predicate[]::new));
    };
  }

  /**
   * 検索語を、リテラルとして部分一致させる {@code LIKE} パターンに変換する。
   *
   * <p>エスケープ文字自身を最初に処理する。後から処理すると、{@code %} や {@code _} の前に付けたエスケープ文字が二重になる。
   */
  private static String toContainsPattern(String keyword) {
    String escaped =
        keyword
            .replace(String.valueOf(ESCAPE_CHAR), "" + ESCAPE_CHAR + ESCAPE_CHAR)
            .replace("%", ESCAPE_CHAR + "%")
            .replace("_", ESCAPE_CHAR + "_");
    return "%" + escaped + "%";
  }
}
