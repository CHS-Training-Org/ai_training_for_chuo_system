package com.example.bookflow.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.domain.Specification;

/**
 * {@link ResourceSpecifications} 単体テスト（ADR-018 準拠）。
 *
 * <p>LIKE のエスケープ処理を確認する。DB に対する一致の振る舞い（名称・説明・大文字小文字・記号）は {@code ResourceControllerTest} で確認する。
 *
 * <p>テスト命名規約（ADR-018）: {@code methodName_condition_expectedBehavior}
 */
class ResourceSpecificationsTest {

  @Test
  void escapeLike_plainText_returnsUnchanged() {
    assertThat(ResourceSpecifications.escapeLike("会議室")).isEqualTo("会議室");
  }

  @Test
  void escapeLike_percent_escapesPercent() {
    assertThat(ResourceSpecifications.escapeLike("100%")).isEqualTo("100\\%");
  }

  @Test
  void escapeLike_underscore_escapesUnderscore() {
    assertThat(ResourceSpecifications.escapeLike("a_b")).isEqualTo("a\\_b");
  }

  @Test
  void escapeLike_backslash_escapesBackslashItself() {
    assertThat(ResourceSpecifications.escapeLike("a\\b")).isEqualTo("a\\\\b");
  }

  @Test
  void escapeLike_backslashBeforePercent_escapesBothWithoutDoubleEscaping() {
    // 「\%」は、バックスラッシュと % の 2 文字。エスケープ文字を先に処理するので、二重にならない
    assertThat(ResourceSpecifications.escapeLike("\\%")).isEqualTo("\\\\\\%");
  }

  @Test
  void escapeLike_mixed_escapesEveryWildcard() {
    assertThat(ResourceSpecifications.escapeLike("%_%")).isEqualTo("\\%\\_\\%");
  }

  @Test
  void forList_anyArguments_returnsSpecification() {
    Specification<Resource> member = ResourceSpecifications.forList(null, "会議", false);
    Specification<Resource> adminWithCategory =
        ResourceSpecifications.forList(ResourceCategory.ROOM, "会議", true);

    assertThat(member).isNotNull();
    assertThat(adminWithCategory).isNotNull();
  }
}
