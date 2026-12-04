package com.example.bookflow.domain;

import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/**
 * リソース一覧の検索条件（{@link Specification}）を組み立てるファクトリ。
 *
 * <p>カテゴリ・有効フラグ・キーワードを任意に組み合わせ、すべて AND 条件で結ぶ。 {@code GET /api/resources} の通常ページネーションと、空き確認（{@code
 * from}/{@code to}）の全候補取得の両方で同じ条件を使う。
 */
public final class ResourceSpecifications {

  /** LIKE のエスケープ文字。 */
  private static final char ESCAPE = '\\';

  private ResourceSpecifications() {}

  /**
   * 一覧の検索条件を組み立てる。
   *
   * @param category カテゴリ（null の場合は絞り込まない）
   * @param activeOnly true のとき {@code is_active = true} のリソースのみ（ADMIN 以外）
   * @param keyword キーワード（null・空文字・空白のみの場合は絞り込まない）
   * @return AND 条件で結んだ検索条件
   */
  public static Specification<Resource> search(
      ResourceCategory category, boolean activeOnly, String keyword) {
    String normalized = normalize(keyword);
    return (root, query, cb) -> {
      List<Predicate> predicates = new ArrayList<>();
      if (category != null) {
        predicates.add(cb.equal(root.get("category"), category));
      }
      if (activeOnly) {
        predicates.add(cb.isTrue(root.get("isActive")));
      }
      if (normalized != null) {
        String pattern = "%" + escapeLike(normalized) + "%";
        Expression<String> name = cb.lower(root.<String>get("name"));
        Expression<String> description = cb.lower(root.<String>get("description"));
        predicates.add(
            cb.or(cb.like(name, pattern, ESCAPE), cb.like(description, pattern, ESCAPE)));
      }
      return cb.and(predicates.toArray(new Predicate[0]));
    };
  }

  /** 前後の空白を取り除いて小文字にする。空になる場合は null（条件なし）を返す。 */
  private static String normalize(String keyword) {
    if (keyword == null) {
      return null;
    }
    String trimmed = keyword.strip();
    return trimmed.isEmpty() ? null : trimmed.toLowerCase(Locale.ROOT);
  }

  /** LIKE のワイルドカード（{@code %} {@code _}）とエスケープ文字自体を通常の文字として扱うためにエスケープする。 */
  private static String escapeLike(String value) {
    return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
