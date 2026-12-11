package com.example.bookflow.presentation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.bookflow.support.BaseControllerTest;
import com.example.bookflow.support.RfcCsvParser;
import com.example.bookflow.support.WithMockAdmin;
import com.example.bookflow.support.WithMockApprover;
import com.example.bookflow.support.WithMockMember;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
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
 * <p>{@code StreamingResponseBody} は非同期で完了するため、{@code asyncStarted} の確認後に {@code asyncDispatch}
 * で本文を取り出す。この流れは、ASYNC ディスパッチでも Spring Security の認可が通ることの確認も兼ねる （設計リスク。functional-design §7）。
 */
class ReportControllerTest extends BaseControllerTest {

  private static final String URL = "/api/reports/reservations/csv";

  private static final UUID DEPT_ID = UUID.fromString("73000000-0000-0000-0000-000000000001");
  private static final UUID ADMIN_AUTH_ID = UUID.fromString("73000000-0000-0000-0000-000000000002");
  private static final UUID MEMBER_AUTH_ID =
      UUID.fromString("73000000-0000-0000-0000-000000000003");
  private static final UUID APPROVER_AUTH_ID =
      UUID.fromString("73000000-0000-0000-0000-000000000004");
  private static final UUID RESOURCE_ID = UUID.fromString("73000000-0000-0000-0000-000000000005");
  private static final UUID RES_APPROVED = UUID.fromString("73000000-0000-0000-0001-000000000001");
  private static final UUID RES_PENDING = UUID.fromString("73000000-0000-0000-0001-000000000002");
  private static final LocalDateTime CREATED = LocalDateTime.of(2030, 1, 1, 9, 0);

  @Autowired private JdbcTemplate jdbc;

  @BeforeEach
  void seed() {
    jdbc.update("INSERT INTO departments (id, name) VALUES (?, ?)", DEPT_ID, "帳票API部");
    insertUser(ADMIN_AUTH_ID, "test-admin-sub", "テスト管理者", "report-admin73@example.com", "ADMIN");
    insertUser(MEMBER_AUTH_ID, "test-member-sub", "テスト会員", "report-member73@example.com", "MEMBER");
    insertUser(
        APPROVER_AUTH_ID,
        "test-approver-sub",
        "テスト承認者",
        "report-approver73@example.com",
        "APPROVER");
    jdbc.update(
        "INSERT INTO resources (id, name, category, requires_approval, is_active, created_at)"
            + " VALUES (?, ?, ?, ?, ?, ?)",
        RESOURCE_ID,
        "帳票API会議室",
        "ROOM",
        false,
        true,
        Timestamp.valueOf(CREATED));
    insertReservation(RES_APPROVED, LocalDateTime.of(2032, 3, 10, 10, 0), "APPROVED", "確定予約");
    insertReservation(RES_PENDING, LocalDateTime.of(2032, 3, 11, 10, 0), "PENDING", "承認待ち予約");
  }

  @AfterEach
  void cleanUp() {
    jdbc.update("DELETE FROM reservations WHERE resource_id = ?", RESOURCE_ID);
    jdbc.update("DELETE FROM resources WHERE id = ?", RESOURCE_ID);
    jdbc.update(
        "DELETE FROM users WHERE id IN (?, ?, ?)", ADMIN_AUTH_ID, MEMBER_AUTH_ID, APPROVER_AUTH_ID);
    jdbc.update("DELETE FROM departments WHERE id = ?", DEPT_ID);
  }

  private void insertUser(UUID id, String sub, String name, String email, String role) {
    jdbc.update(
        "INSERT INTO users (id, cognito_sub, name, email, department_id, role, created_at)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?)",
        id,
        sub,
        name,
        email,
        DEPT_ID,
        role,
        Timestamp.valueOf(CREATED));
  }

  private void insertReservation(UUID id, LocalDateTime startAt, String status, String purpose) {
    jdbc.update(
        "INSERT INTO reservations"
            + " (id, resource_id, requester_id, start_at, end_at, purpose, status, created_at, updated_at)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
        id,
        RESOURCE_ID,
        MEMBER_AUTH_ID,
        Timestamp.valueOf(startAt),
        Timestamp.valueOf(startAt.plusHours(1)),
        purpose,
        status,
        Timestamp.valueOf(CREATED),
        Timestamp.valueOf(CREATED));
  }

  /** ストリーミングの完了を待って、レスポンスのバイト列を返す。 */
  private MvcResult performCsv(String... queryPairs) throws Exception {
    var req = get(URL);
    for (int i = 0; i < queryPairs.length; i += 2) {
      req = req.param(queryPairs[i], queryPairs[i + 1]);
    }
    MvcResult started = mockMvc.perform(req).andExpect(request().asyncStarted()).andReturn();
    return mockMvc.perform(asyncDispatch(started)).andExpect(status().isOk()).andReturn();
  }

  private static List<List<String>> parse(MvcResult result) throws Exception {
    String text = new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
    assertThat(text).startsWith("﻿");
    return RfcCsvParser.parse(text.substring(1));
  }

  @Test
  @WithMockAdmin
  void reservationsCsv_admin_returnsCsvWithHeadersAndRows() throws Exception {
    MvcResult result = performCsv("from", "2032-03-01", "to", "2032-03-31");

    var response = result.getResponse();
    assertThat(response.getContentType()).startsWith("text/csv");
    assertThat(response.getHeader("Content-Disposition"))
        .startsWith("attachment; filename=\"reservations_")
        .endsWith(".csv\"");
    assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
    List<List<String>> rows = parse(result);
    assertThat(rows).hasSize(3);
    assertThat(rows.get(0).get(0)).isEqualTo("予約ID");
    assertThat(rows.get(1))
        .containsExactly(
            RES_APPROVED.toString(),
            "帳票API会議室",
            "テスト会員",
            "2032-03-10 10:00",
            "2032-03-10 11:00",
            "確定予約",
            "承認済み");
    assertThat(rows.get(2).get(6)).isEqualTo("承認待ち");
  }

  @Test
  @WithMockAdmin
  void reservationsCsv_statusFilter_returnsOnlyMatching() throws Exception {
    MvcResult result = performCsv("from", "2032-03-01", "to", "2032-03-31", "status", "PENDING");

    List<List<String>> rows = parse(result);
    assertThat(rows).hasSize(2);
    assertThat(rows.get(1).get(0)).isEqualTo(RES_PENDING.toString());
  }

  @Test
  @WithMockAdmin
  void reservationsCsv_multipleStatuses_areAccepted() throws Exception {
    MvcResult result =
        performCsv(
            "from", "2032-03-01", "to", "2032-03-31", "status", "PENDING", "status", "APPROVED");

    assertThat(parse(result)).hasSize(3);
  }

  @Test
  @WithMockAdmin
  void reservationsCsv_noMatches_returnsHeaderOnly() throws Exception {
    MvcResult result = performCsv("from", "2040-01-01", "to", "2040-01-31");

    assertThat(parse(result)).hasSize(1);
  }

  @Test
  @WithMockMember
  void reservationsCsv_member_returns403() throws Exception {
    mockMvc
        .perform(get(URL))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  @Test
  @WithMockApprover
  void reservationsCsv_approver_returns403() throws Exception {
    mockMvc
        .perform(get(URL))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  @Test
  void reservationsCsv_unauthenticated_returns401() throws Exception {
    mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
  }

  @Test
  @WithMockAdmin
  void reservationsCsv_fromAfterTo_returns400() throws Exception {
    mockMvc
        .perform(get(URL).param("from", "2032-03-31").param("to", "2032-03-01"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
        .andExpect(jsonPath("$.message").value(containsString("from")));
  }

  @Test
  @WithMockAdmin
  void reservationsCsv_invalidDateFormat_returns400() throws Exception {
    mockMvc
        .perform(get(URL).param("from", "2032-03-01T10:00:00"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  @WithMockAdmin
  void reservationsCsv_invalidStatus_returns400() throws Exception {
    mockMvc
        .perform(get(URL).param("status", "UNKNOWN"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  @WithMockAdmin
  void reservationsCsv_validationError_isReturnedBeforeStreamingStarts() throws Exception {
    mockMvc
        .perform(get(URL).param("from", "2032-03-31").param("to", "2032-03-01"))
        .andExpect(request().asyncNotStarted())
        .andExpect(header().doesNotExist("Content-Disposition"));
  }
}
