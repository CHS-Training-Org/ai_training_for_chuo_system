package com.example.bookflow.application;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.example.bookflow.domain.ReservationStatus;
import com.example.bookflow.support.RfcCsvParser;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.logstash.logback.marker.ObjectAppendingMarker;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * {@link ReservationReportService} の結合テスト（H2）。
 *
 * <p>期間の境界・ステータス・並び順・0 件・複数ページ（501 件）・BOM を確認する（TR-03）。 他のテストのデータと混ざらないよう、予約の日付は 2031 年に限定する。
 */
@SpringBootTest
@ActiveProfiles("test")
class ReservationReportServiceTest {

  private static final UUID DEPT_ID = UUID.fromString("72000000-0000-0000-0000-000000000001");
  private static final UUID USER_ID = UUID.fromString("72000000-0000-0000-0000-000000000002");
  private static final UUID RESOURCE_ID = UUID.fromString("72000000-0000-0000-0000-000000000003");
  private static final LocalDateTime CREATED = LocalDateTime.of(2030, 1, 1, 9, 0);

  @Autowired private ReservationReportService service;
  @Autowired private JdbcTemplate jdbc;

  @BeforeEach
  void seed() {
    jdbc.update("INSERT INTO departments (id, name) VALUES (?, ?)", DEPT_ID, "帳票テスト部");
    jdbc.update(
        "INSERT INTO users (id, cognito_sub, name, email, department_id, role, created_at)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?)",
        USER_ID,
        "report-svc-sub",
        "帳票 太郎",
        "report-svc@example.com",
        DEPT_ID,
        "MEMBER",
        CREATED);
    jdbc.update(
        "INSERT INTO resources (id, name, category, requires_approval, is_active, created_at)"
            + " VALUES (?, ?, ?, ?, ?, ?)",
        RESOURCE_ID,
        "帳票会議室",
        "ROOM",
        false,
        true,
        CREATED);
  }

  @AfterEach
  void cleanUp() {
    jdbc.update("DELETE FROM reservations WHERE resource_id = ?", RESOURCE_ID);
    jdbc.update("DELETE FROM resources WHERE id = ?", RESOURCE_ID);
    jdbc.update("DELETE FROM users WHERE id = ?", USER_ID);
    jdbc.update("DELETE FROM departments WHERE id = ?", DEPT_ID);
  }

  private void insertReservation(
      UUID id, LocalDateTime startAt, ReservationStatus status, String purpose) {
    jdbc.update(
        "INSERT INTO reservations"
            + " (id, resource_id, requester_id, start_at, end_at, purpose, status, created_at, updated_at)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
        id,
        RESOURCE_ID,
        USER_ID,
        Timestamp.valueOf(startAt),
        Timestamp.valueOf(startAt.plusHours(1)),
        purpose,
        status.name(),
        Timestamp.valueOf(CREATED),
        Timestamp.valueOf(CREATED));
  }

  private static UUID id(int n) {
    return UUID.fromString(String.format("72000000-0000-0000-0001-%012d", n));
  }

  private byte[] run(ReservationReportCriteria criteria) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    service.writeCsv(criteria, out, USER_ID);
    return out.toByteArray();
  }

  /** BOM を取り除いた CSV 文字列を行列に分解する。先頭行はヘッダ。 */
  private static List<List<String>> parse(byte[] bytes) {
    String text = new String(bytes, StandardCharsets.UTF_8);
    assertThat(text).startsWith("﻿");
    return RfcCsvParser.parse(text.substring(1));
  }

  /** 書き出し中に {@link ReservationReportService} が出した INFO ログの、構造化フィールドを集める。 */
  private record AuditLog(String message, Map<String, String> fields) {}

  private List<AuditLog> runCapturingAudit(ReservationReportCriteria criteria) throws IOException {
    Logger logger = (Logger) LoggerFactory.getLogger(ReservationReportService.class);
    ListAppender<ILoggingEvent> appender = new ListAppender<>();
    appender.start();
    logger.addAppender(appender);
    try {
      run(criteria);
    } finally {
      logger.detachAppender(appender);
    }
    List<AuditLog> logs = new ArrayList<>();
    for (ILoggingEvent event : appender.list) {
      if (event.getLevel() != ch.qos.logback.classic.Level.INFO) {
        continue;
      }
      Map<String, String> fields = new LinkedHashMap<>();
      Object[] args = event.getArgumentArray();
      if (args != null) {
        for (Object arg : args) {
          if (arg instanceof ObjectAppendingMarker marker) {
            // kv(name, value) の文字列表現は "name=value"。値は getFieldValue() が protected のため文字列で見る。
            String text = marker.toString();
            fields.put(marker.getFieldName(), text.substring(text.indexOf('=') + 1));
          }
        }
      }
      logs.add(new AuditLog(event.getFormattedMessage(), fields));
    }
    return logs;
  }

  private static ReservationReportCriteria year2031(List<ReservationStatus> statuses) {
    return ReservationReportCriteria.of(
        LocalDate.of(2031, 1, 1), LocalDate.of(2031, 12, 31), statuses);
  }

  @Test
  void writeCsv_noMatches_returnsBomAndHeaderOnly() throws IOException {
    byte[] bytes = run(year2031(null));

    assertThat(bytes[0]).isEqualTo((byte) 0xEF);
    assertThat(bytes[1]).isEqualTo((byte) 0xBB);
    assertThat(bytes[2]).isEqualTo((byte) 0xBF);
    List<List<String>> rows = parse(bytes);
    assertThat(rows).hasSize(1);
    assertThat(rows.get(0)).containsExactly("予約ID", "リソース名", "申請者名", "開始日時", "終了日時", "目的", "承認状態");
  }

  @Test
  void writeCsv_bomAppearsExactlyOnce() throws IOException {
    insertReservation(id(1), LocalDateTime.of(2031, 3, 1, 10, 0), ReservationStatus.APPROVED, "a");

    String text = new String(run(year2031(null)), StandardCharsets.UTF_8);

    assertThat(text.chars().filter(c -> c == '﻿').count()).isEqualTo(1);
  }

  @Test
  void writeCsv_rangeBoundaries_areHalfOpenAtStartOfDay() throws IOException {
    insertReservation(
        id(1), LocalDateTime.of(2031, 2, 28, 23, 59), ReservationStatus.APPROVED, "前日");
    insertReservation(
        id(2), LocalDateTime.of(2031, 3, 1, 0, 0), ReservationStatus.APPROVED, "from当日0時");
    insertReservation(
        id(3), LocalDateTime.of(2031, 3, 31, 23, 59), ReservationStatus.APPROVED, "to当日末");
    insertReservation(
        id(4), LocalDateTime.of(2031, 4, 1, 0, 0), ReservationStatus.APPROVED, "to翌日0時");

    List<List<String>> rows =
        parse(
            run(
                ReservationReportCriteria.of(
                    LocalDate.of(2031, 3, 1), LocalDate.of(2031, 3, 31), null)));

    assertThat(rows.stream().skip(1).map(r -> r.get(5))).containsExactly("from当日0時", "to当日末");
  }

  @Test
  void writeCsv_statusOmitted_excludesDraft() throws IOException {
    insertReservation(id(1), LocalDateTime.of(2031, 5, 1, 9, 0), ReservationStatus.DRAFT, "draft");
    insertReservation(
        id(2), LocalDateTime.of(2031, 5, 2, 9, 0), ReservationStatus.PENDING, "pending");
    insertReservation(
        id(3), LocalDateTime.of(2031, 5, 3, 9, 0), ReservationStatus.CANCELLED, "cancelled");

    List<List<String>> rows = parse(run(year2031(null)));

    assertThat(rows.stream().skip(1).map(r -> r.get(5))).containsExactly("pending", "cancelled");
  }

  @Test
  void writeCsv_explicitStatuses_filtersAndIncludesDraftWhenGiven() throws IOException {
    insertReservation(id(1), LocalDateTime.of(2031, 5, 1, 9, 0), ReservationStatus.DRAFT, "draft");
    insertReservation(
        id(2), LocalDateTime.of(2031, 5, 2, 9, 0), ReservationStatus.PENDING, "pending");
    insertReservation(
        id(3), LocalDateTime.of(2031, 5, 3, 9, 0), ReservationStatus.APPROVED, "approved");

    List<List<String>> rows =
        parse(run(year2031(List.of(ReservationStatus.DRAFT, ReservationStatus.APPROVED))));

    assertThat(rows.stream().skip(1).map(r -> r.get(5))).containsExactly("draft", "approved");
    assertThat(rows.get(1).get(6)).isEqualTo("ドラフト");
    assertThat(rows.get(2).get(6)).isEqualTo("承認済み");
  }

  @Test
  void writeCsv_sameStartAt_isOrderedById() throws IOException {
    LocalDateTime same = LocalDateTime.of(2031, 6, 1, 9, 0);
    insertReservation(id(3), same, ReservationStatus.APPROVED, "c");
    insertReservation(id(1), same, ReservationStatus.APPROVED, "a");
    insertReservation(id(2), same, ReservationStatus.APPROVED, "b");

    List<List<String>> rows = parse(run(year2031(null)));

    assertThat(rows.stream().skip(1).map(r -> r.get(0)))
        .containsExactly(id(1).toString(), id(2).toString(), id(3).toString());
  }

  @Test
  void writeCsv_rowValues_areFormattedAndSanitized() throws IOException {
    insertReservation(
        id(1), LocalDateTime.of(2031, 7, 1, 10, 5), ReservationStatus.APPROVED, "=SUM(1,2)");

    List<List<String>> rows = parse(run(year2031(null)));

    assertThat(rows.get(1))
        .containsExactly(
            id(1).toString(),
            "帳票会議室",
            "帳票 太郎",
            "2031-07-01 10:05",
            "2031-07-01 11:05",
            "'=SUM(1,2)",
            "承認済み");
  }

  @Test
  void writeCsv_moreThanOnePage_hasNoDuplicatesOrGaps() throws IOException {
    int total = ReservationReportService.PAGE_SIZE + 1;
    List<Object[]> batch = new ArrayList<>();
    LocalDateTime base = LocalDateTime.of(2031, 8, 1, 0, 0);
    for (int i = 1; i <= total; i++) {
      LocalDateTime startAt = base.plusMinutes(i);
      batch.add(
          new Object[] {
            id(i),
            RESOURCE_ID,
            USER_ID,
            Timestamp.valueOf(startAt),
            Timestamp.valueOf(startAt.plusMinutes(30)),
            "bulk" + i,
            "APPROVED",
            Timestamp.valueOf(CREATED),
            Timestamp.valueOf(CREATED)
          });
    }
    jdbc.batchUpdate(
        "INSERT INTO reservations"
            + " (id, resource_id, requester_id, start_at, end_at, purpose, status, created_at, updated_at)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
        batch);

    List<List<String>> rows = parse(run(year2031(null)));

    assertThat(rows).hasSize(total + 1);
    List<String> ids = rows.stream().skip(1).map(r -> r.get(0)).toList();
    assertThat(ids).doesNotHaveDuplicates();
    assertThat(ids)
        .isEqualTo(
            java.util.stream.IntStream.rangeClosed(1, total)
                .mapToObj(i -> id(i).toString())
                .toList());
  }

  @Test
  void writeCsv_recordsAuditLogWithConditionsAndCountButNoPersonalContent() throws IOException {
    insertReservation(
        id(1), LocalDateTime.of(2031, 3, 1, 10, 0), ReservationStatus.APPROVED, "機密の目的");
    insertReservation(
        id(2), LocalDateTime.of(2031, 3, 2, 10, 0), ReservationStatus.PENDING, "別の目的");
    insertReservation(
        id(3), LocalDateTime.of(2031, 3, 3, 10, 0), ReservationStatus.REJECTED, "対象外");

    List<AuditLog> logs =
        runCapturingAudit(
            ReservationReportCriteria.of(
                LocalDate.of(2031, 3, 1),
                LocalDate.of(2031, 3, 2),
                List.of(ReservationStatus.APPROVED, ReservationStatus.PENDING)));

    assertThat(logs).hasSize(1);
    AuditLog log = logs.get(0);
    assertThat(log.fields())
        .containsEntry("event", "reservation_csv_exported")
        .containsEntry("userId", USER_ID.toString())
        .containsEntry("from", "2031-03-01")
        .containsEntry("to", "2031-03-02")
        .containsEntry("statuses", "[PENDING, APPROVED]")
        .containsEntry("rowCount", "2");
    assertThat(Long.parseLong(log.fields().get("elapsedMillis"))).isGreaterThanOrEqualTo(0L);

    // 申請者名・リソース名・目的などの中身は記録しない（NFR-S6）。
    String everything = log.message() + log.fields();
    assertThat(everything)
        .doesNotContain("帳票 太郎", "帳票会議室", "機密の目的", "別の目的", "report-svc@example.com");
  }

  @Test
  void writeCsv_auditLogHasNullPeriodWhenOmitted() throws IOException {
    insertReservation(id(1), LocalDateTime.of(2031, 3, 1, 10, 0), ReservationStatus.APPROVED, "目的");

    List<AuditLog> logs = runCapturingAudit(ReservationReportCriteria.of(null, null, null));

    assertThat(logs).hasSize(1);
    assertThat(logs.get(0).fields())
        .containsEntry("from", "null")
        .containsEntry("to", "null")
        .containsEntry("rowCount", "1");
  }
}
