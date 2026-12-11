package com.example.bookflow.presentation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * 実際の Tomcat（RANDOM_PORT）と本物のフィルタチェーンを通した、CSV ストリーミングと Spring Security の確認。
 *
 * <p>{@code MockMvc} + {@code @WithMock*} は {@code TestSecurityContextHolder} に認証情報を置くため、 ステートレス
 * JWT 構成で ASYNC ディスパッチの認証情報が失われる問題を再現できない（functional-design §7 の設計リスク）。 このテストは {@link JwtDecoder}
 * だけをスタブし、本物の HTTP で Bearer トークンを送る。
 */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
      "logging.level.org.springframework.security=DEBUG",
      "logging.level.org.springframework.web.servlet.mvc.method.annotation=DEBUG"
    })
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
class ReportStreamingSecurityTest {

  private static final UUID DEPT_ID = UUID.fromString("74000000-0000-0000-0000-000000000001");
  private static final UUID ADMIN_ID = UUID.fromString("74000000-0000-0000-0000-000000000002");
  private static final UUID MEMBER_ID = UUID.fromString("74000000-0000-0000-0000-000000000003");
  private static final UUID RESOURCE_ID = UUID.fromString("74000000-0000-0000-0000-000000000004");
  private static final LocalDateTime CREATED = LocalDateTime.of(2030, 1, 1, 9, 0);

  @LocalServerPort private int port;
  @Autowired private JdbcTemplate jdbc;
  @MockitoBean private JwtDecoder jwtDecoder;

  @BeforeEach
  void seed() {
    jdbc.update("INSERT INTO departments (id, name) VALUES (?, ?)", DEPT_ID, "実HTTP部");
    insertUser(ADMIN_ID, "http-admin-sub", "実HTTP管理者", "http-admin74@example.com", "ADMIN");
    insertUser(MEMBER_ID, "http-member-sub", "実HTTP会員", "http-member74@example.com", "MEMBER");
    jdbc.update(
        "INSERT INTO resources (id, name, category, requires_approval, is_active, created_at)"
            + " VALUES (?, ?, ?, ?, ?, ?)",
        RESOURCE_ID,
        "実HTTP会議室",
        "ROOM",
        false,
        true,
        Timestamp.valueOf(CREATED));
    for (int i = 1; i <= 3; i++) {
      LocalDateTime startAt = LocalDateTime.of(2033, 5, i, 10, 0);
      jdbc.update(
          "INSERT INTO reservations"
              + " (id, resource_id, requester_id, start_at, end_at, purpose, status, created_at, updated_at)"
              + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
          UUID.fromString("74000000-0000-0000-0001-00000000000" + i),
          RESOURCE_ID,
          MEMBER_ID,
          Timestamp.valueOf(startAt),
          Timestamp.valueOf(startAt.plusHours(1)),
          "実HTTP予約" + i,
          "APPROVED",
          Timestamp.valueOf(CREATED),
          Timestamp.valueOf(CREATED));
    }
    Map<String, Jwt> tokens =
        Map.of(
            "admin-token", jwt("admin-token", "http-admin-sub", "ADMIN"),
            "member-token", jwt("member-token", "http-member-sub", "MEMBER"));
    // 一覧にないトークンは null を返し、認証失敗（401）になる。
    when(jwtDecoder.decode(anyString())).thenAnswer(inv -> tokens.get(inv.<String>getArgument(0)));
  }

  @AfterEach
  void cleanUp() {
    jdbc.update("DELETE FROM reservations WHERE resource_id = ?", RESOURCE_ID);
    jdbc.update("DELETE FROM resources WHERE id = ?", RESOURCE_ID);
    jdbc.update("DELETE FROM users WHERE id IN (?, ?)", ADMIN_ID, MEMBER_ID);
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

  private static Jwt jwt(String token, String sub, String role) {
    return Jwt.withTokenValue(token)
        .header("alg", "none")
        .subject(sub)
        .issuedAt(Instant.now())
        .expiresAt(Instant.now().plusSeconds(3600))
        .claim("custom:role", role)
        .build();
  }

  private HttpResponse<byte[]> get(String token, String query) throws Exception {
    HttpRequest req =
        HttpRequest.newBuilder(
                URI.create("http://localhost:" + port + "/api/reports/reservations/csv" + query))
            .header("Authorization", "Bearer " + token)
            .GET()
            .build();
    return HttpClient.newHttpClient().send(req, HttpResponse.BodyHandlers.ofByteArray());
  }

  @Test
  void reservationsCsv_adminOverRealHttp_streamsFullCsvWithoutAccessDenied(CapturedOutput output)
      throws Exception {
    HttpResponse<byte[]> res = get("admin-token", "?from=2033-05-01&to=2033-05-31");

    assertThat(res.statusCode()).isEqualTo(200);
    assertThat(res.headers().firstValue("Content-Type").orElse("")).startsWith("text/csv");
    String body = new String(res.body(), StandardCharsets.UTF_8);
    assertThat(body).startsWith("﻿予約ID,");
    assertThat(body).contains("実HTTP予約1").contains("実HTTP予約2").contains("実HTTP予約3");
    // 書き出し後の ASYNC ディスパッチで認可が拒否されていないこと
    assertThat(output.getAll())
        .doesNotContain("AccessDeniedException")
        .doesNotContain("Access Denied")
        .doesNotContain("Failed to authorize")
        .doesNotContain("Unable to handle the Spring Security Exception");
  }

  @Test
  void reservationsCsv_memberOverRealHttp_returns403AndNoCsv() throws Exception {
    HttpResponse<byte[]> res = get("member-token", "");

    assertThat(res.statusCode()).isEqualTo(403);
    String body = new String(res.body(), StandardCharsets.UTF_8);
    assertThat(body).contains("FORBIDDEN").doesNotContain("予約ID").doesNotContain("実HTTP予約");
  }

  @Test
  void reservationsCsv_invalidTokenOverRealHttp_returns401() throws Exception {
    assertThat(get("unknown-token", "").statusCode()).isEqualTo(401);
  }
}
