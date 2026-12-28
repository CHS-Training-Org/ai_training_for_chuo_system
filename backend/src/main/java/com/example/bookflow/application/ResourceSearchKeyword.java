package com.example.bookflow.application;

import com.example.bookflow.application.exception.ValidationException;
import java.util.Locale;
import java.util.Optional;

/**
 * リソース一覧の検索キーワード（正規化済み）。
 *
 * <p>前後の空白を除き、長さを検証した値だけを保持する。LIKE のパターンはこの型から作るため、未処理の入力が検索条件に届かない。
 */
public final class ResourceSearchKeyword {

  /** キーワードの最大長（UTF-16 コード単位）。 */
  static final int MAX_LENGTH = 100;

  private final String value;

  private ResourceSearchKeyword(String value) {
    this.value = value;
  }

  /**
   * 入力を正規化する。
   *
   * @param raw リクエストの値（null 可）
   * @return 正規化したキーワード。null と空白だけの入力は空
   * @throws ValidationException NUL 文字を含む場合と、前後の空白を除いて 100 文字を超える場合
   */
  public static Optional<ResourceSearchKeyword> of(String raw) {
    if (raw == null) {
      return Optional.empty();
    }
    // PostgreSQL は文字列の NUL 文字を受け付けないため、検索の前に拒否する
    if (raw.indexOf('\0') >= 0) {
      throw new ValidationException("キーワードに使用できない文字が含まれています。");
    }
    String stripped = raw.strip();
    if (stripped.isEmpty()) {
      return Optional.empty();
    }
    if (stripped.length() > MAX_LENGTH) {
      throw new ValidationException("キーワードは 100 文字以内で入力してください。");
    }
    return Optional.of(new ResourceSearchKeyword(stripped));
  }

  /**
   * LIKE のエスケープ文字 {@code \} を使って、{@code \}・{@code %}・{@code _} をエスケープする。
   *
   * @param text 対象の文字列
   * @return エスケープ後の文字列
   */
  public static String escapeLike(String text) {
    // \ を最初に置換する。後にすると、追加したエスケープの \ を二重にエスケープしてしまう
    return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }

  /** 正規化済みのキーワードを返す。 */
  public String value() {
    return value;
  }

  /** 小文字化した部分一致の LIKE パターンを返す。 */
  public String likePattern() {
    return "%" + escapeLike(value.toLowerCase(Locale.ROOT)) + "%";
  }
}
