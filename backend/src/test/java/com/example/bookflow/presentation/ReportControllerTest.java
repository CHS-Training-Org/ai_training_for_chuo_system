package com.example.bookflow.presentation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.bookflow.support.BaseControllerTest;
import com.example.bookflow.support.WithMockAdmin;
import com.example.bookflow.support.WithMockApprover;
import com.example.bookflow.support.WithMockMember;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MvcResult;

/**
 * {@link ReportController} 結合テスト（api-spec.md §帳票出力 準拠）。
 *
 * <p>ADMIN のみが {@code GET /api/reports/reservations/csv} にアクセスでき、期間・ステータスで絞り込んだ予約が UTF-8（BOM 付き）の
 * CSV で返ることを H2 で確認する。他のテストが残したデータに影響されないよう、件数ではなく、このテストが投入した予約の目的の文字列で存在を判定する。
 *
 * <p>テスト命名規約（ADR-018）: {@code methodName_condition_expectedBehavior}
 */
class ReportControllerTest extends BaseControllerTest {

  private static final String URL = "/api/reports/reservations/csv";

  // ---- テスト用固定 ID（72xxxxxx プレフィックスで他テストと分離）----
  private static final UUID DEPT_ID = UUID.fromString("72000000-0000-0000-0000-000000000001");
  private static final UUID ADMIN_ID = UUID.fromString("72000000-0000-0000-0000-000000000002");
  private static final UUID MEMBER_ID = UUID.fromString("72000000-0000-0000-0000-000000000003");
  private static final UUID APPROVER_ID = UUID.fromString("72000000-0000-0000-0000-000000000004");
  private static final UUID RESOURCE_ID = UUID.fromString("72000000-0000-0000-0000-000000000010");

  private static final UUID R_PENDING = UUID.fromString("72000000-0000-0000-0000-000000000021");
  private static final UUID R_APPROVED = UUID.fromString("72000000-0000-0000-0000-000000000022");
  private static final UUID R_REJECTED = UUID.fromString("72000000-0000-0000-0000-000000000023");
  private static final UUID R_CANCELLED = UUID.fromString("72000000-0000-0000-0000-000000000024");

  private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 1, 1, 9, 0);

  @Autowired private JdbcTemplate jdbcTemplate;

  @BeforeEach
  void insertSeedData() {
    jdbcTemplate.update("INSERT INTO departments (id, name) VALUES (?, ?)", DEPT_ID, "帳票テスト部");
    insertUser(ADMIN_ID, "test-admin-sub", "帳票管理者", "admin72@example.com", "ADMIN");
    insertUser(MEMBER_ID, "test-member-sub", "帳票申請者", "member72@example.com", "MEMBER");
    insertUser(APPROVER_ID, "test-approver-sub", "帳票承認者", "approver72@example.com", "APPROVER");
    jdbcTemplate.update(
        "INSERT INTO resources (id, name, category, requires_approval, is_active, created_at)"
            + " VALUES (?, ?, ?, ?, ?, ?)",
        RESOURCE_ID,
        "帳票会議室",
        "ROOM",
        true,
        true,
        CREATED_AT);
    insertReservation(
        R_PENDING, LocalDateTime.of(2026, 12, 10, 9, 0), "CSV-PENDING 一般会議", "PENDING");
    insertReservation(
        R_APPROVED, LocalDateTime.of(2026, 12, 15, 10, 0), "CSV-APPROVED カンマ,を含む", "APPROVED");
    insertReservation(
        R_REJECTED, LocalDateTime.of(2026, 12, 15, 18, 0), "=SUM(1,1) CSV-REJECTED", "REJECTED");
    insertReservation(
        R_CANCELLED, LocalDateTime.of(2026, 12, 20, 23, 30), "CSV-CANCELLED 年末", "CANCELLED");
  }

  @AfterEach
  void deleteSeedData() {
    jdbcTemplate.update(
        "DELETE FROM reservations WHERE id IN (?, ?, ?, ?)",
        R_PENDING,
        R_APPROVED,
        R_REJECTED,
        R_CANCELLED);
    jdbcTemplate.update("DELETE FROM resources WHERE id = ?", RESOURCE_ID);
    jdbcTemplate.update(
        "DELETE FROM users WHERE id IN (?, ?, ?)", ADMIN_ID, MEMBER_ID, APPROVER_ID);
    jdbcTemplate.update("DELETE FROM departments WHERE id = ?", DEPT_ID);
  }

  private void insertUser(UUID id, String sub, String name, String email, String role) {
    jdbcTemplate.update(
        "INSERT INTO users (id, cognito_sub, name, email, department_id, role, created_at)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?)",
        id,
        sub,
        name,
        email,
        DEPT_ID,
        role,
        CREATED_AT);
  }

  private void insertReservation(UUID id, LocalDateTime start, String purpose, String status) {
    jdbcTemplate.update(
        "INSERT INTO reservations"
            + " (id, resource_id, requester_id, start_at, end_at, purpose, status, created_at, updated_at)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
        id,
        RESOURCE_ID,
        MEMBER_ID,
        start,
        start.plusHours(1),
        purpose,
        status,
        CREATED_AT,
        CREATED_AT);
  }

  /** レスポンス本文を BOM を除いて UTF-8 文字列として返す。 */
  private static String bodyOf(MvcResult result) throws Exception {
    byte[] bytes = result.getResponse().getContentAsByteArray();
    assertThat(bytes).startsWith((byte) 0xEF, (byte) 0xBB, (byte) 0xBF);
    return new String(bytes, 3, bytes.length - 3, StandardCharsets.UTF_8);
  }

  // ---------------------------------------------------------------------------
  // 正常系（ADMIN）
  // ---------------------------------------------------------------------------

  @Test
  @WithMockAdmin
  void reservationsCsv_withAdmin_returnsCsvAttachmentWithBomAndJapaneseHeader() throws Exception {
    MvcResult result =
        mockMvc
            .perform(get(URL))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Type", containsString("text/csv")))
            .andExpect(header().string("Content-Type", containsString("UTF-8")))
            .andExpect(
                header()
                    .string(
                        "Content-Disposition",
                        matchesPattern("attachment; filename=\"reservations_\\d{8}\\.csv\"")))
            .andReturn();

    String body = bodyOf(result);
    assertThat(body).startsWith("予約ID,リソース名,申請者名,開始日時,終了日時,目的,承認状態\r\n");
    assertThat(body).contains(R_PENDING + ",帳票会議室,帳票申請者,2026-12-10 09:00,2026-12-10 10:00,");
    assertThat(body).contains("CSV-PENDING 一般会議,承認待ち\r\n");
  }

  @Test
  @WithMockAdmin
  void reservationsCsv_withAdmin_escapesCommaAndFormulaInPurpose() throws Exception {
    String body = bodyOf(mockMvc.perform(get(URL)).andExpect(status().isOk()).andReturn());

    assertThat(body).contains(",\"CSV-APPROVED カンマ,を含む\",承認済み\r\n");
    assertThat(body).contains(",\"'=SUM(1,1) CSV-REJECTED\",却下\r\n");
  }

  @Test
  @WithMockAdmin
  void reservationsCsv_withAdmin_sortsByStartAtAscending() throws Exception {
    String body = bodyOf(mockMvc.perform(get(URL)).andExpect(status().isOk()).andReturn());

    int pending = body.indexOf("CSV-PENDING");
    int approved = body.indexOf("CSV-APPROVED");
    int rejected = body.indexOf("CSV-REJECTED");
    int cancelled = body.indexOf("CSV-CANCELLED");
    assertThat(pending).isGreaterThanOrEqualTo(0).isLessThan(approved);
    assertThat(approved).isLessThan(rejected);
    assertThat(rejected).isLessThan(cancelled);
  }

  // ---------------------------------------------------------------------------
  // 絞り込み
  // ---------------------------------------------------------------------------

  @Test
  @WithMockAdmin
  void reservationsCsv_withSingleStatus_returnsOnlyThatStatus() throws Exception {
    String body =
        bodyOf(
            mockMvc
                .perform(get(URL).param("status", "APPROVED"))
                .andExpect(status().isOk())
                .andReturn());

    assertThat(body).contains("CSV-APPROVED");
    assertThat(body).doesNotContain("CSV-PENDING", "CSV-REJECTED", "CSV-CANCELLED");
  }

  @Test
  @WithMockAdmin
  void reservationsCsv_withMultipleStatuses_returnsAnyOfThem() throws Exception {
    String body =
        bodyOf(
            mockMvc
                .perform(get(URL).param("status", "PENDING").param("status", "CANCELLED"))
                .andExpect(status().isOk())
                .andReturn());

    assertThat(body).contains("CSV-PENDING", "CSV-CANCELLED");
    assertThat(body).doesNotContain("CSV-APPROVED", "CSV-REJECTED");
  }

  @Test
  @WithMockAdmin
  void reservationsCsv_withFromAndTo_includesBothBoundaryDaysAndExcludesOutside() throws Exception {
    // 12/15 10:00 と 12/15 18:00（to の日の夕方）を含み、12/10 と 12/20 は含まない
    String body =
        bodyOf(
            mockMvc
                .perform(get(URL).param("from", "2026-12-15").param("to", "2026-12-15"))
                .andExpect(status().isOk())
                .andReturn());

    assertThat(body).contains("CSV-APPROVED", "CSV-REJECTED");
    assertThat(body).doesNotContain("CSV-PENDING", "CSV-CANCELLED");
  }

  @Test
  @WithMockAdmin
  void reservationsCsv_withOnlyFrom_excludesEarlierReservations() throws Exception {
    String body =
        bodyOf(
            mockMvc
                .perform(get(URL).param("from", "2026-12-16"))
                .andExpect(status().isOk())
                .andReturn());

    assertThat(body).contains("CSV-CANCELLED");
    assertThat(body).doesNotContain("CSV-PENDING", "CSV-APPROVED", "CSV-REJECTED");
  }

  @Test
  @WithMockAdmin
  void reservationsCsv_withOnlyTo_excludesLaterReservations() throws Exception {
    String body =
        bodyOf(
            mockMvc
                .perform(get(URL).param("to", "2026-12-10"))
                .andExpect(status().isOk())
                .andReturn());

    assertThat(body).contains("CSV-PENDING");
    assertThat(body).doesNotContain("CSV-APPROVED", "CSV-REJECTED", "CSV-CANCELLED");
  }

  @Test
  @WithMockAdmin
  void reservationsCsv_withPeriodAndStatus_appliesBoth() throws Exception {
    String body =
        bodyOf(
            mockMvc
                .perform(
                    get(URL)
                        .param("from", "2026-12-15")
                        .param("to", "2026-12-31")
                        .param("status", "REJECTED"))
                .andExpect(status().isOk())
                .andReturn());

    assertThat(body).contains("CSV-REJECTED");
    assertThat(body).doesNotContain("CSV-PENDING", "CSV-APPROVED", "CSV-CANCELLED");
  }

  @Test
  @WithMockAdmin
  void reservationsCsv_withNoMatch_returnsHeaderOnlyWith200() throws Exception {
    String body =
        bodyOf(
            mockMvc
                .perform(get(URL).param("from", "2099-01-01").param("to", "2099-12-31"))
                .andExpect(status().isOk())
                .andReturn());

    assertThat(body).isEqualTo("予約ID,リソース名,申請者名,開始日時,終了日時,目的,承認状態\r\n");
  }

  // ---------------------------------------------------------------------------
  // 入力エラー（400）
  // ---------------------------------------------------------------------------

  @Test
  @WithMockAdmin
  void reservationsCsv_withFromAfterTo_returns400ValidationError() throws Exception {
    mockMvc
        .perform(get(URL).param("from", "2026-12-31").param("to", "2026-12-01"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  @WithMockAdmin
  void reservationsCsv_withMalformedDate_returns400ValidationError() throws Exception {
    mockMvc
        .perform(get(URL).param("from", "2026/12/01"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  @WithMockAdmin
  void reservationsCsv_withUnknownStatus_returns400ValidationError() throws Exception {
    mockMvc
        .perform(get(URL).param("status", "UNKNOWN"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  // ---------------------------------------------------------------------------
  // 認可（RPT-04）
  // ---------------------------------------------------------------------------

  @Test
  @WithMockMember
  void reservationsCsv_withMember_returns403Forbidden() throws Exception {
    mockMvc
        .perform(get(URL))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  @Test
  @WithMockApprover
  void reservationsCsv_withApprover_returns403Forbidden() throws Exception {
    mockMvc
        .perform(get(URL))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  @Test
  void reservationsCsv_withoutAuth_returns401Unauthorized() throws Exception {
    mockMvc
        .perform(get(URL))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }
}
