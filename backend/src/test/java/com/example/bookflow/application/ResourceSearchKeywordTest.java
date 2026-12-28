package com.example.bookflow.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.bookflow.application.exception.ValidationException;
import org.junit.jupiter.api.Test;

/** {@link ResourceSearchKeyword} の具体例テスト。 */
class ResourceSearchKeywordTest {

  @Test
  void of_nullOrBlank_returnsEmpty() {
    assertThat(ResourceSearchKeyword.of(null)).isEmpty();
    assertThat(ResourceSearchKeyword.of("")).isEmpty();
    assertThat(ResourceSearchKeyword.of(" \u3000\t")).isEmpty();
  }

  @Test
  void of_surroundingSpaces_areStripped() {
    assertThat(ResourceSearchKeyword.of("\u3000 会議 室 "))
        .map(ResourceSearchKeyword::value)
        .contains("会議 室");
  }

  @Test
  void of_101CharactersAfterStrip_throws() {
    assertThat(ResourceSearchKeyword.of(" " + "a".repeat(100) + " ")).isPresent();
    assertThatThrownBy(() -> ResourceSearchKeyword.of("a".repeat(101)))
        .isInstanceOf(ValidationException.class)
        .hasMessage("キーワードは 100 文字以内で入力してください。");
  }

  @Test
  void of_containsNulCharacter_throws() {
    assertThatThrownBy(() -> ResourceSearchKeyword.of("a\0b"))
        .isInstanceOf(ValidationException.class)
        .hasMessage("キーワードに使用できない文字が含まれています。");
  }

  @Test
  void likePattern_lowercasesAndEscapes() {
    assertThat(ResourceSearchKeyword.of("100%_A\\B").orElseThrow().likePattern())
        .isEqualTo("%100\\%\\_a\\\\b%");
  }
}
