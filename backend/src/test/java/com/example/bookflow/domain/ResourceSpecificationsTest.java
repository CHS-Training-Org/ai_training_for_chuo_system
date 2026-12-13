package com.example.bookflow.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * {@link ResourceSpecifications} 単体テスト（ADR-018 準拠）。
 *
 * <p>述語そのものは DB を通さないと検証できないため ResourceControllerTest（H2）で検証し、ここでは LIKE のエスケープだけを検証する。
 */
class ResourceSpecificationsTest {

  @Test
  void escapeLike_plainText_returnsAsIs() {
    assertThat(ResourceSpecifications.escapeLike("会議室a")).isEqualTo("会議室a");
  }

  @Test
  void escapeLike_percentAndUnderscore_escapesThem() {
    assertThat(ResourceSpecifications.escapeLike("100%_off")).isEqualTo("100\\%\\_off");
  }

  @Test
  void escapeLike_backslash_escapesBackslashFirst() {
    // \ を先にエスケープしないと、% のエスケープで足した \ が二重にエスケープされる
    assertThat(ResourceSpecifications.escapeLike("a\\%")).isEqualTo("a\\\\\\%");
  }
}
