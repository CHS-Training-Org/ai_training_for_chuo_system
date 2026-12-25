package com.example.bookflow.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/**
 * リソース一覧の検索条件（api-spec.md §リソース一覧 準拠）。
 *
 * <p>指定された条件だけを AND で組み合わせる。
 */
public final class ResourceSpecifications {

  private static final char ESCAPE = '\\';

  private ResourceSpecifications() {}

  /**
   * 一覧の検索条件を組み立てる。
   *
   * @param category カテゴリ（null の場合は全カテゴリ）
   * @param keyword 名称・説明の部分一致キーワード（null または空白のみの場合は絞り込まない）
   * @param activeOnly true の場合は有効なリソースに限る
   * @return 検索条件（条件がなければ全件に一致する）
   */
  public static Specification<Resource> matching(
      ResourceCategory category, String keyword, boolean activeOnly) {
    List<Specification<Resource>> conditions = new ArrayList<>();
    if (activeOnly) {
      conditions.add((root, query, cb) -> cb.isTrue(root.get("isActive")));
    }
    if (category != null) {
      conditions.add((root, query, cb) -> cb.equal(root.get("category"), category));
    }
    if (keyword != null && !keyword.isBlank()) {
      conditions.add(containsKeyword(keyword));
    }
    return Specification.allOf(conditions);
  }

  private static Specification<Resource> containsKeyword(String keyword) {
    String pattern = toLikePattern(keyword);
    return (root, query, cb) ->
        cb.or(
            cb.like(cb.lower(root.get("name")), pattern, ESCAPE),
            cb.like(cb.lower(root.get("description")), pattern, ESCAPE));
  }

  /** 前後の空白（全角を含む）を除き、LIKE の特殊文字をエスケープして部分一致パターンにする。 */
  static String toLikePattern(String keyword) {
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
