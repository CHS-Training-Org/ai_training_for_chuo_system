package com.example.bookflow.presentation;

import com.example.bookflow.application.ReservationReportCriteria;
import com.example.bookflow.application.ReservationReportService;
import com.example.bookflow.domain.ReservationStatus;
import com.example.bookflow.domain.User;
import com.example.bookflow.infrastructure.security.CurrentUser;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

/**
 * 帳票出力コントローラ（api-spec.md §帳票出力 準拠）。
 *
 * <ul>
 *   <li>{@code GET /api/reports/reservations/csv} — 予約一覧の CSV 出力（ADMIN のみ）
 * </ul>
 *
 * <p>認可は {@code @PreAuthorize("hasRole('ADMIN')")}。パラメータの検証はレスポンスを返し始める前に行い、 書き出しは {@link
 * StreamingResponseBody}（別スレッド）で行う。
 */
@RestController
@RequestMapping("/api/reports")
public class ReportController {

  private static final MediaType TEXT_CSV_UTF8 = MediaType.parseMediaType("text/csv;charset=UTF-8");

  private final ReservationReportService reservationReportService;

  public ReportController(ReservationReportService reservationReportService) {
    this.reservationReportService = reservationReportService;
  }

  /**
   * 予約一覧を CSV で返す。
   *
   * @param from 出力対象期間の開始日（{@code yyyy-MM-dd}、含む。省略可）
   * @param to 出力対象期間の終了日（{@code yyyy-MM-dd}、その日の終わりまで含む。省略可）
   * @param status ステータス（複数可。省略時は DRAFT を除く）
   * @param currentUser ログインユーザー（監査ログ用）
   * @return CSV 本文（ストリーミング）
   */
  @GetMapping("/reservations/csv")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<StreamingResponseBody> reservationsCsv(
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
      @RequestParam(required = false) List<ReservationStatus> status,
      @CurrentUser User currentUser) {
    // 検証（400）は、レスポンスを返し始める前にここで確定する。
    ReservationReportCriteria criteria = ReservationReportCriteria.of(from, to, status);

    String filename =
        "reservations_" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + ".csv";
    StreamingResponseBody body =
        out -> reservationReportService.writeCsv(criteria, out, currentUser.getId());

    return ResponseEntity.ok()
        .contentType(TEXT_CSV_UTF8)
        .header(
            HttpHeaders.CONTENT_DISPOSITION,
            ContentDisposition.attachment().filename(filename).build().toString())
        .header(HttpHeaders.CACHE_CONTROL, "no-store")
        .body(body);
  }
}
