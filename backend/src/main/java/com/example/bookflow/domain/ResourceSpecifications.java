package com.example.bookflow.domain;

import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/**
 * リソース一覧の検索条件（JPA {@link Specification}）を、条件ごとの小さなメソッドとして提供する。
 *
 * <p>Specification は「WHERE 句の 1 条件」を部品として表すオブジェクトで、{@code and} で好きなだけ連結できる。 条件が指定されていないときは部品を足さない
 * だけなので、SQL に null を渡さずに済み、条件を増やすときも部品を 1 つ足すだけでよい。 使い方は {@link #search} を参照。
 */
public final class ResourceSpecifications {

  /** LIKE のエスケープ文字。{@code %} {@code _} とこの文字自体を、検索語として文字どおりに扱うために使う。 */
  private static final char ESCAPE_CHAR = '\\';

  private ResourceSpecifications() {}

  /**
   * 一覧画面の条件をまとめて組み立てる。指定のない条件は無視する（すべて AND 条件）。
   *
   * @param category カテゴリ（null なら絞り込まない）
   * @param activeOnly true なら有効なリソースだけに絞る（ADMIN 以外）
   * @param keyword 名称・説明文の検索語（null・空白のみなら絞り込まない。前後の空白は除く）
   * @return 連結済みの検索条件
   */
  public static Specification<Resource> search(
      ResourceCategory category, boolean activeOnly, String keyword) {
    Specification<Resource> spec = Specification.unrestricted();
    if (category != null) {
      spec = spec.and(hasCategory(category));
    }
    if (activeOnly) {
      spec = spec.and(isActive());
    }
    String trimmed = keyword == null ? "" : keyword.strip();
    if (!trimmed.isEmpty()) {
      spec = spec.and(nameOrDescriptionContains(trimmed));
    }
    return spec;
  }

  /** カテゴリが一致する（{@code category = ?}）。 */
  public static Specification<Resource> hasCategory(ResourceCategory category) {
    return (root, query, cb) -> cb.equal(root.get("category"), category);
  }

  /** 有効フラグが true である（{@code is_active = true}）。 */
  public static Specification<Resource> isActive() {
    return (root, query, cb) -> cb.isTrue(root.get("isActive"));
  }

  /**
   * 名称または説明文に検索語を含む（部分一致・大文字小文字を区別しない）。
   *
   * <p>検索語の {@code %} {@code _} は文字どおりに検索する。説明文が null のリソースは、名称が一致したときだけヒットする。
   *
   * @param keyword 検索語（空白除去済み・空でないこと）
   */
  public static Specification<Resource> nameOrDescriptionContains(String keyword) {
    String pattern = "%" + escapeLike(keyword.toLowerCase(Locale.ROOT)) + "%";
    return (root, query, cb) ->
        cb.or(
            cb.like(cb.lower(root.get("name")), pattern, ESCAPE_CHAR),
            cb.like(cb.lower(root.get("description")), pattern, ESCAPE_CHAR));
  }

  /** LIKE の特殊文字（エスケープ文字・{@code %}・{@code _}）の前にエスケープ文字を付ける。 */
  private static String escapeLike(String value) {
    return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
