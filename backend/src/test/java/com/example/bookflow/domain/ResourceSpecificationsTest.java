package com.example.bookflow.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** {@link ResourceSpecifications} の LIKE パターン組み立ての単体テスト。 */
class ResourceSpecificationsTest {

  @Test
  void toLikePattern_surroundingSpaces_stripsHalfAndFullWidthSpaces() {
    assertThat(ResourceSpecifications.toLikePattern(" \u3000会議 大型\u3000 ")).isEqualTo("%会議 大型%");
  }

  @Test
  void toLikePattern_upperCase_convertsToLowerCase() {
    assertThat(ResourceSpecifications.toLikePattern("Room-A")).isEqualTo("%room-a%");
  }

  @Test
  void toLikePattern_likeSpecialCharacters_escapesThem() {
    assertThat(ResourceSpecifications.toLikePattern("50%_\\")).isEqualTo("%50\\%\\_\\\\%");
  }
}
