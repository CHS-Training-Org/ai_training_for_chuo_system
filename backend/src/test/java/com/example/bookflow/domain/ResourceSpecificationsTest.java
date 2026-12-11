package com.example.bookflow.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * {@link ResourceSpecifications} の単体テスト。
 *
 * <p>キーワードの正規化とエスケープを検証する。実データへの絞り込み結果は {@code ResourceControllerTest}（H2）で検証する。
 *
 * <p>テスト命名規約（ADR-018）: {@code methodName_condition_expectedBehavior}
 */
class ResourceSpecificationsTest {

  @Nested
  class NormalizeKeyword {

    @Test
    void normalizeKeyword_null_returnsNull() {
      assertThat(ResourceSpecifications.normalizeKeyword(null)).isNull();
    }

    @Test
    void normalizeKeyword_emptyString_returnsNull() {
      assertThat(ResourceSpecifications.normalizeKeyword("")).isNull();
    }

    @Test
    void normalizeKeyword_onlyHalfWidthSpaces_returnsNull() {
      assertThat(ResourceSpecifications.normalizeKeyword("   ")).isNull();
    }

    @Test
    void normalizeKeyword_onlyFullWidthSpace_returnsNull() {
      assertThat(ResourceSpecifications.normalizeKeyword("　　")).isNull();
    }

    @Test
    void normalizeKeyword_surroundingSpaces_returnsStripped() {
      assertThat(ResourceSpecifications.normalizeKeyword("  会議室  ")).isEqualTo("会議室");
    }

    @Test
    void normalizeKeyword_surroundingFullWidthSpaces_returnsStripped() {
      assertThat(ResourceSpecifications.normalizeKeyword("　会議室　")).isEqualTo("会議室");
    }

    @Test
    void normalizeKeyword_innerSpace_keepsInnerSpace() {
      assertThat(ResourceSpecifications.normalizeKeyword(" 会議室 3F ")).isEqualTo("会議室 3F");
    }
  }

  @Nested
  class EscapeLike {

    @Test
    void escapeLike_plainText_returnsUnchanged() {
      assertThat(ResourceSpecifications.escapeLike("会議室 abc")).isEqualTo("会議室 abc");
    }

    @Test
    void escapeLike_percent_isEscaped() {
      assertThat(ResourceSpecifications.escapeLike("100%")).isEqualTo("100\\%");
    }

    @Test
    void escapeLike_underscore_isEscaped() {
      assertThat(ResourceSpecifications.escapeLike("a_b")).isEqualTo("a\\_b");
    }

    @Test
    void escapeLike_backslash_isEscaped() {
      assertThat(ResourceSpecifications.escapeLike("a\\b")).isEqualTo("a\\\\b");
    }

    @Test
    void escapeLike_backslashBeforePercent_escapesBothWithoutDoubleProcessing() {
      // 入力「\%」は、バックスラッシュと % の 2 文字を、それぞれ通常の文字として扱う
      assertThat(ResourceSpecifications.escapeLike("\\%")).isEqualTo("\\\\\\%");
    }
  }
}
