package com.example.bookflow.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** {@link ResourceSpecifications} のキーワード変換の単体テスト。 */
class ResourceSpecificationsTest {

  @Test
  void toLikePattern_nullOrBlank_returnsNull() {
    assertThat(ResourceSpecifications.toLikePattern(null)).isNull();
    assertThat(ResourceSpecifications.toLikePattern("")).isNull();
    assertThat(ResourceSpecifications.toLikePattern(" \u3000 ")).isNull();
  }

  @Test
  void toLikePattern_surroundingSpacesAndUpperCase_stripsAndLowercases() {
    assertThat(ResourceSpecifications.toLikePattern("\u3000Room A ")).isEqualTo("%room a%");
  }

  @Test
  void toLikePattern_wildcardCharacters_areEscaped() {
    assertThat(ResourceSpecifications.toLikePattern("50%_\\")).isEqualTo("%50\\%\\_\\\\%");
  }
}
