package com.example.bookflow.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** {@link ReservationStatusLabel} 単体テスト。画面の表示名と同じ表記であることを確認する。 */
class ReservationStatusLabelTest {

  @Test
  void of_allStatuses_returnsJapaneseLabels() {
    assertThat(ReservationStatusLabel.of(ReservationStatus.DRAFT)).isEqualTo("ドラフト");
    assertThat(ReservationStatusLabel.of(ReservationStatus.PENDING)).isEqualTo("承認待ち");
    assertThat(ReservationStatusLabel.of(ReservationStatus.APPROVED)).isEqualTo("承認済み");
    assertThat(ReservationStatusLabel.of(ReservationStatus.REJECTED)).isEqualTo("却下");
    assertThat(ReservationStatusLabel.of(ReservationStatus.CANCELLED)).isEqualTo("キャンセル済み");
  }
}
