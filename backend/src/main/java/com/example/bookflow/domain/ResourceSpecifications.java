package com.example.bookflow.domain;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/** リソース一覧の検索条件（api-spec.md §リソース一覧 準拠）。 */
public final class ResourceSpecifications {

  private static final char ESCAPE = '\\';

  private ResourceSpecifications() {}

  /**
   * 指定された条件をすべて AND で組み合わせる。指定のない条件は加えない。
   *
   * @param category カテゴリ（null の場合は全カテゴリ）
   * @param keyword 名称・説明文への部分一致キーワード（null・空白のみの場合は条件なし）
   * @param includeInactive {@code true} なら無効なリソースも含める
   * @return 検索条件
   */
  public static Specification<Resource> matching(
      ResourceCategory category, String keyword, boolean includeInactive) {
    return (root, query, cb) -> {
      List<Predicate> predicates = new ArrayList<>();
      if (!includeInactive) {
        predicates.add(cb.isTrue(root.get("isActive")));
      }
      if (category != null) {
        predicates.add(cb.equal(root.get("category"), category));
      }
      String pattern = toLikePattern(keyword);
      if (pattern != null) {
        predicates.add(
            cb.or(
                cb.like(cb.lower(root.get("name")), pattern, ESCAPE),
                cb.like(cb.lower(root.get("description")), pattern, ESCAPE)));
      }
      return cb.and(predicates.toArray(Predicate[]::new));
    };
  }

  /**
   * キーワードを小文字の LIKE パターンに変換する。{@code %} {@code _} {@code \} は通常の文字として扱う。
   *
   * @param keyword 入力されたキーワード
   * @return LIKE パターン。条件が不要な場合は null
   */
  static String toLikePattern(String keyword) {
    if (keyword == null || keyword.isBlank()) {
      return null;
    }
    String escaped =
        keyword
            .strip()
            .toLowerCase(Locale.ROOT)
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_");
    return "%" + escaped + "%";
  }
}
