package com.example.bookflow.presentation;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.bookflow.support.BaseControllerTest;
import com.example.bookflow.support.WithMockAdmin;
import com.example.bookflow.support.WithMockApprover;
import com.example.bookflow.support.WithMockMember;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * {@link StatisticsController} 結合テスト（H2・MockMvc）。
 *
 * <p>{@code GET /api/statistics/resources} について、ADMIN での集計結果、秒を省略した日時の受け付け、 MEMBER / APPROVER の
 * 403、{@code from}・{@code to} の検証による 400、OpenAPI への反映を確かめる。
 *
 * <p>{@code RegisteredUserInterceptor} が JWT の {@code sub} を users テーブルと照合するため、 3 ロールのユーザーを
 * シードする。H2 コンテキストは他のテストと共有されるため、結果は本テストが投入したリソースの ID で絞って確かめる。
 */
class StatisticsControllerTest extends BaseControllerTest {

  private static final String URL = "/api/statistics/resources";
  private static final String FROM = "2026-12-01T00:00:00";
  private static final String TO = "2027-01-01T00:00:00";

  private static final UUID DEPT_ID = UUID.fromString("40000000-0000-0000-0000-000000000001");
  private static final UUID ADMIN_ID = UUID.fromString("40000000-0000-0000-0000-000000000002");
  private static final UUID MEMBER_ID = UUID.fromString("40000000-0000-0000-0000-000000000003");
  private static final UUID APPROVER_ID = UUID.fromString("40000000-0000-0000-0000-000000000004");

  private static final UUID BUSY_ID = UUID.fromString("40000000-0000-0000-0000-000000000011");
  private static final UUID IDLE_ID = UUID.fromString("40000000-0000-0000-0000-000000000012");
  private static final UUID INACTIVE_ID = UUID.fromString("40000000-0000-0000-0000-000000000013");

  @Autowired private JdbcTemplate jdbcTemplate;

  @BeforeEach
  void insertSeedData() {
    jdbcTemplate.update("INSERT INTO departments (id, name) VALUES (?, ?)", DEPT_ID, "統計 API テスト部");
    insertUser(ADMIN_ID, "test-admin-sub", "stats-admin@example.com", "ADMIN");
    insertUser(MEMBER_ID, "test-member-sub", "stats-member@example.com", "MEMBER");
    insertUser(APPROVER_ID, "test-approver-sub", "stats-approver@example.com", "APPROVER");

    insertResource(BUSY_ID, "ZS-統計 稼働会議室", true);
    insertResource(IDLE_ID, "ZS-統計 未使用会議室", true);
    insertResource(INACTIVE_ID, "ZS-統計 旧会議室", false);

    // BUSY：開始前からはみ出す 120 分 + 期間内 120 分 = 2 件・240 分
    insertReservation(
        UUID.fromString("40000000-0000-0000-0000-000000000101"),
        LocalDateTime.of(2026, 11, 30, 22, 0),
        LocalDateTime.of(2026, 12, 1, 2, 0),
        "APPROVED");
    insertReservation(
        UUID.fromString("40000000-0000-0000-0000-000000000102"),
        LocalDateTime.of(2026, 12, 10, 10, 0),
        LocalDateTime.of(2026, 12, 10, 12, 0),
        "APPROVED");
    // BUSY：承認済みでない予約は数えない
    insertReservation(
        UUID.fromString("40000000-0000-0000-0000-000000000103"),
        LocalDateTime.of(2026, 12, 11, 10, 0),
        LocalDateTime.of(2026, 12, 11, 12, 0),
        "PENDING");
  }

  @AfterEach
  void deleteSeedData() {
    jdbcTemplate.update("DELETE FROM reservations WHERE resource_id = ?", BUSY_ID);
    jdbcTemplate.update(
        "DELETE FROM resources WHERE id IN (?, ?, ?)", BUSY_ID, IDLE_ID, INACTIVE_ID);
    jdbcTemplate.update(
        "DELETE FROM users WHERE id IN (?, ?, ?)", ADMIN_ID, MEMBER_ID, APPROVER_ID);
    jdbcTemplate.update("DELETE FROM departments WHERE id = ?", DEPT_ID);
  }

  private void insertUser(UUID id, String sub, String email, String role) {
    jdbcTemplate.update(
        "INSERT INTO users (id, cognito_sub, name, email, department_id, role, created_at)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?)",
        id,
        sub,
        role + " 利用者",
        email,
        DEPT_ID,
        role,
        LocalDateTime.of(2025, 4, 1, 9, 0));
  }

  private void insertResource(UUID id, String name, boolean active) {
    jdbcTemplate.update(
        "INSERT INTO resources (id, name, category, requires_approval, is_active, created_at)"
            + " VALUES (?, ?, ?, ?, ?, ?)",
        id,
        name,
        "ROOM",
        false,
        active,
        LocalDateTime.of(2025, 4, 1, 9, 0));
  }

  private void insertReservation(
      UUID id, LocalDateTime start, LocalDateTime end, String reservationStatus) {
    jdbcTemplate.update(
        "INSERT INTO reservations"
            + " (id, resource_id, requester_id, start_at, end_at, purpose, status, created_at,"
            + " updated_at)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
        id,
        BUSY_ID,
        MEMBER_ID,
        start,
        end,
        "統計 API テスト",
        reservationStatus,
        LocalDateTime.of(2026, 11, 1, 9, 0),
        LocalDateTime.of(2026, 11, 1, 9, 0));
  }

  private static String byId(UUID id, String field) {
    return "$[?(@.resourceId == '" + id + "')]." + field;
  }

  // ---------------------------------------------------------------------------
  // 200 OK（ADMIN）
  // ---------------------------------------------------------------------------

  @Test
  @WithMockAdmin
  void resourceUsage_withAdmin_returnsClippedUsagePerResource() throws Exception {
    mockMvc
        .perform(get(URL).param("from", FROM).param("to", TO))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$").isArray())
        .andExpect(jsonPath(byId(BUSY_ID, "resourceName")).value(hasItem("ZS-統計 稼働会議室")))
        .andExpect(jsonPath(byId(BUSY_ID, "category")).value(hasItem("ROOM")))
        .andExpect(jsonPath(byId(BUSY_ID, "isActive")).value(hasItem(true)))
        .andExpect(jsonPath(byId(BUSY_ID, "reservationCount")).value(hasItem(2)))
        .andExpect(jsonPath(byId(BUSY_ID, "totalMinutes")).value(hasItem(240)))
        .andExpect(jsonPath(byId(IDLE_ID, "reservationCount")).value(hasItem(0)))
        .andExpect(jsonPath(byId(IDLE_ID, "totalMinutes")).value(hasItem(0)))
        .andExpect(jsonPath(byId(INACTIVE_ID, "isActive")).value(hasItem(false)))
        .andExpect(jsonPath(byId(INACTIVE_ID, "totalMinutes")).value(hasItem(0)));
  }

  @Test
  @WithMockAdmin
  void resourceUsage_withAdmin_sortsByTotalMinutesDescThenName() throws Exception {
    // 本テストのリソースのうち、稼働のある BUSY が先頭。0 分どうしは名前の昇順（旧 < 未使用）
    mockMvc
        .perform(get(URL).param("from", FROM).param("to", TO))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$[?(@.resourceName =~ /ZS-統計.*/)].resourceName")
                .value(contains("ZS-統計 稼働会議室", "ZS-統計 旧会議室", "ZS-統計 未使用会議室")));
  }

  @Test
  @WithMockAdmin
  void resourceUsage_withAdmin_acceptsDateTimeWithoutSeconds() throws Exception {
    // 画面の datetime-local が送る形（YYYY-MM-DDTHH:mm、秒なし）でも 200 になる
    mockMvc
        .perform(get(URL).param("from", "2026-12-01T00:00").param("to", "2027-01-01T00:00"))
        .andExpect(status().isOk())
        .andExpect(jsonPath(byId(BUSY_ID, "totalMinutes")).value(hasItem(240)));
  }

  // ---------------------------------------------------------------------------
  // 403 Forbidden（ADMIN 以外）
  // ---------------------------------------------------------------------------

  @Test
  @WithMockMember
  void resourceUsage_withMember_returns403Forbidden() throws Exception {
    mockMvc
        .perform(get(URL).param("from", FROM).param("to", TO))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  @Test
  @WithMockApprover
  void resourceUsage_withApprover_returns403Forbidden() throws Exception {
    mockMvc
        .perform(get(URL).param("from", FROM).param("to", TO))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  // ---------------------------------------------------------------------------
  // 400 Bad Request（期間の検証）
  // ---------------------------------------------------------------------------

  @Test
  @WithMockAdmin
  void resourceUsage_withOnlyFrom_returns400() throws Exception {
    mockMvc
        .perform(get(URL).param("from", FROM))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  @WithMockAdmin
  void resourceUsage_withOnlyTo_returns400() throws Exception {
    mockMvc
        .perform(get(URL).param("to", TO))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  @WithMockAdmin
  void resourceUsage_withoutFromAndTo_returns400() throws Exception {
    mockMvc
        .perform(get(URL))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  @WithMockAdmin
  void resourceUsage_withInvalidFrom_returns400() throws Exception {
    // 日時として解釈できない値（型変換の失敗）は 500 ではなく 400 VALIDATION_ERROR
    mockMvc
        .perform(get(URL).param("from", "abc").param("to", TO))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  @WithMockAdmin
  void resourceUsage_withInvalidTo_returns400() throws Exception {
    mockMvc
        .perform(get(URL).param("from", FROM).param("to", "2027-13-45T99:99"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  @WithMockAdmin
  void resourceUsage_fromEqualsTo_returns400() throws Exception {
    mockMvc
        .perform(get(URL).param("from", FROM).param("to", FROM))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  @WithMockAdmin
  void resourceUsage_fromAfterTo_returns400() throws Exception {
    mockMvc
        .perform(get(URL).param("from", TO).param("to", FROM))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  // ---------------------------------------------------------------------------
  // OpenAPI（Springdoc）
  // ---------------------------------------------------------------------------

  @Test
  void openApiDocs_containsStatisticsEndpoint() throws Exception {
    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.paths['/api/statistics/resources'].get").exists());
  }
}
