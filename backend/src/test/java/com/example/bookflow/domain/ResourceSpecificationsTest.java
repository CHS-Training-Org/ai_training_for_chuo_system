package com.example.bookflow.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * {@link ResourceSpecifications} 単体テスト。LIKE の特殊文字のエスケープを検証する。
 *
 * <p>テスト命名規約（ADR-018）: {@code methodName_condition_expectedBehavior}
 */
class ResourceSpecificationsTest {

  @Test
  void escapeLike_plainText_returnsUnchanged() {
    assertThat(ResourceSpecifications.escapeLike("会議室A")).isEqualTo("会議室A");
  }

  @Test
  void escapeLike_percentAndUnderscore_areEscaped() {
    assertThat(ResourceSpecifications.escapeLike("100%_x")).isEqualTo("100\\%\\_x");
  }

  @Test
  void escapeLike_backslash_isEscapedFirst() {
    assertThat(ResourceSpecifications.escapeLike("a\\%")).isEqualTo("a\\\\\\%");
  }
}
