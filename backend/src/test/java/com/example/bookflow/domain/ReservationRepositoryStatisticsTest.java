package com.example.bookflow.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * {@link ReservationRepository#findOverlappingByStatusFetch} を実際の DB（H2、test プロファイル）に対して検証する
 * Repository 層のテスト。
 *
 * <p>期間と重なる条件（半開区間）とステータスの絞り込みは JPQL で行うため、Mockito では確かめられない。構成は {@code ResourceSpecificationsTest}
 * と同じ（{@code @SpringBootTest} + test プロファイル、{@link JdbcTemplate} でシード投入）。
 *
 * <p>H2 コンテキストは他のテストと共有されるため、シードは本テスト専用の固定 ID とし、結果は本テストが投入した予約 ID だけに絞って比較する。 集計期間はユーザーストーリー US-03
 * の前提（2026-12-01T00:00〜2027-01-01T00:00）に合わせる。
 */
@SpringBootTest
@ActiveProfiles("test")
class ReservationRepositoryStatisticsTest {

  private static final LocalDateTime FROM = LocalDateTime.of(2026, 12, 1, 0, 0);
  private static final LocalDateTime TO = LocalDateTime.of(2027, 1, 1, 0, 0);

  private static final UUID DEPT_ID = UUID.fromString("30000000-0000-0000-0000-000000000001");
  private static final UUID USER_ID = UUID.fromString("30000000-0000-0000-0000-000000000002");
  private static final UUID RESOURCE_ID = UUID.fromString("30000000-0000-0000-0000-000000000003");

  // 期間と重なる承認済み予約
  private static final UUID INSIDE_ID = UUID.fromString("30000000-0000-0000-0000-000000000101");
  private static final UUID OVER_FROM_ID = UUID.fromString("30000000-0000-0000-0000-000000000102");
  private static final UUID OVER_TO_ID = UUID.fromString("30000000-0000-0000-0000-000000000103");
  private static final UUID OVER_BOTH_ID = UUID.fromString("30000000-0000-0000-0000-000000000104");
  // 隣接するだけの承認済み予約
  private static final UUID ADJ_FROM_ID = UUID.fromString("30000000-0000-0000-0000-000000000201");
  private static final UUID ADJ_TO_ID = UUID.fromString("30000000-0000-0000-0000-000000000202");
  // 期間内だが承認済みでない予約
  private static final UUID PENDING_ID = UUID.fromString("30000000-0000-0000-0000-000000000301");
  private static final UUID REJECTED_ID = UUID.fromString("30000000-0000-0000-0000-000000000302");
  private static final UUID CANCELLED_ID = UUID.fromString("30000000-0000-0000-0000-000000000303");
  private static final UUID DRAFT_ID = UUID.fromString("30000000-0000-0000-0000-000000000304");

  private static final Set<UUID> SEED_RESERVATION_IDS =
      Set.of(
          INSIDE_ID,
          OVER_FROM_ID,
          OVER_TO_ID,
          OVER_BOTH_ID,
          ADJ_FROM_ID,
          ADJ_TO_ID,
          PENDING_ID,
          REJECTED_ID,
          CANCELLED_ID,
          DRAFT_ID);

  @Autowired private ReservationRepository reservationRepository;
  @Autowired private JdbcTemplate jdbcTemplate;

  @BeforeEach
  void insertSeedData() {
    jdbcTemplate.update("INSERT INTO departments (id, name) VALUES (?, ?)", DEPT_ID, "統計テスト部");
    jdbcTemplate.update(
        "INSERT INTO users (id, cognito_sub, name, email, department_id, role, created_at)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?)",
        USER_ID,
        "stats-repo-test-sub",
        "統計テスト利用者",
        "stats-repo-test@example.com",
        DEPT_ID,
        "MEMBER",
        LocalDateTime.of(2025, 4, 1, 9, 0));
    jdbcTemplate.update(
        "INSERT INTO resources (id, name, category, requires_approval, is_active, created_at)"
            + " VALUES (?, ?, ?, ?, ?, ?)",
        RESOURCE_ID,
        "統計テスト会議室",
        "ROOM",
        false,
        true,
        LocalDateTime.of(2025, 4, 1, 9, 0));

    insertReservation(INSIDE_ID, at(2026, 12, 10, 10), at(2026, 12, 10, 12), "APPROVED");
    insertReservation(OVER_FROM_ID, at(2026, 11, 30, 22), at(2026, 12, 1, 2), "APPROVED");
    insertReservation(OVER_TO_ID, at(2026, 12, 31, 23), at(2027, 1, 1, 1), "APPROVED");
    insertReservation(OVER_BOTH_ID, at(2026, 11, 30, 23), at(2027, 1, 1, 1), "APPROVED");
    insertReservation(ADJ_FROM_ID, at(2026, 11, 30, 22), FROM, "APPROVED");
    insertReservation(ADJ_TO_ID, TO, at(2027, 1, 1, 2), "APPROVED");
    insertReservation(PENDING_ID, at(2026, 12, 11, 10), at(2026, 12, 11, 12), "PENDING");
    insertReservation(REJECTED_ID, at(2026, 12, 12, 10), at(2026, 12, 12, 12), "REJECTED");
    insertReservation(CANCELLED_ID, at(2026, 12, 13, 10), at(2026, 12, 13, 12), "CANCELLED");
    insertReservation(DRAFT_ID, at(2026, 12, 14, 10), at(2026, 12, 14, 12), "DRAFT");
  }

  @AfterEach
  void deleteSeedData() {
    jdbcTemplate.update("DELETE FROM reservations WHERE resource_id = ?", RESOURCE_ID);
    jdbcTemplate.update("DELETE FROM resources WHERE id = ?", RESOURCE_ID);
    jdbcTemplate.update("DELETE FROM users WHERE id = ?", USER_ID);
    jdbcTemplate.update("DELETE FROM departments WHERE id = ?", DEPT_ID);
  }

  private static LocalDateTime at(int year, int month, int day, int hour) {
    return LocalDateTime.of(year, month, day, hour, 0);
  }

  private void insertReservation(UUID id, LocalDateTime start, LocalDateTime end, String status) {
    jdbcTemplate.update(
        "INSERT INTO reservations"
            + " (id, resource_id, requester_id, start_at, end_at, purpose, status, created_at,"
            + " updated_at)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
        id,
        RESOURCE_ID,
        USER_ID,
        start,
        end,
        "統計テスト",
        status,
        LocalDateTime.of(2026, 11, 1, 9, 0),
        LocalDateTime.of(2026, 11, 1, 9, 0));
  }

  /** 検索結果のうち、本テストが投入した予約の ID だけを返す。 */
  private Set<UUID> findApprovedOverlapping() {
    return reservationRepository
        .findOverlappingByStatusFetch(ReservationStatus.APPROVED, FROM, TO)
        .stream()
        .map(Reservation::getId)
        .filter(SEED_RESERVATION_IDS::contains)
        .collect(Collectors.toSet());
  }

  @Test
  void findOverlapping_returnsApprovedReservationsOverlappingThePeriod() {
    // 期間内に収まるもの、開始前・終了後・両側にはみ出すものが取れる
    assertThat(findApprovedOverlapping())
        .contains(INSIDE_ID, OVER_FROM_ID, OVER_TO_ID, OVER_BOTH_ID);
  }

  @Test
  void findOverlapping_excludesAdjacentReservations() {
    // end_at == from、start_at == to の予約は重ならない（半開区間）
    assertThat(findApprovedOverlapping()).doesNotContain(ADJ_FROM_ID, ADJ_TO_ID);
  }

  @Test
  void findOverlapping_excludesNonApprovedStatuses() {
    assertThat(findApprovedOverlapping())
        .doesNotContain(PENDING_ID, REJECTED_ID, CANCELLED_ID, DRAFT_ID);
  }

  @Test
  void findOverlapping_returnsExactlyTheOverlappingApprovedSet() {
    assertThat(findApprovedOverlapping())
        .containsExactlyInAnyOrder(INSIDE_ID, OVER_FROM_ID, OVER_TO_ID, OVER_BOTH_ID);
  }

  @Test
  void findOverlapping_fetchesResource() {
    // JOIN FETCH により、トランザクション外でも resource の名前を読める
    assertThat(
            reservationRepository
                .findOverlappingByStatusFetch(ReservationStatus.APPROVED, FROM, TO)
                .stream()
                .filter(r -> r.getId().equals(INSIDE_ID))
                .findFirst()
                .orElseThrow()
                .getResource()
                .getName())
        .isEqualTo("統計テスト会議室");
  }
}
