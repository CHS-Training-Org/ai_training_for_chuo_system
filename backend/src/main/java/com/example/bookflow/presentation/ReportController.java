package com.example.bookflow.presentation;

import com.example.bookflow.application.CsvFile;
import com.example.bookflow.application.ReportService;
import com.example.bookflow.domain.ReservationStatus;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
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

/**
 * 帳票出力コントローラ（api-spec.md §帳票出力 準拠）。
 *
 * <ul>
 *   <li>{@code GET /api/reports/reservations/csv} — 予約一覧の CSV ダウンロード（ADMIN のみ）
 * </ul>
 *
 * <p>認可：{@code @PreAuthorize("hasRole('ADMIN')")} により ADMIN のみアクセス可。MEMBER / APPROVER は 403
 * Forbidden。
 */
@RestController
@RequestMapping("/api/reports")
public class ReportController {

  private static final MediaType TEXT_CSV_UTF8 =
      new MediaType("text", "csv", StandardCharsets.UTF_8);

  private final ReportService reportService;

  public ReportController(ReportService reportService) {
    this.reportService = reportService;
  }

  /**
   * 予約一覧を CSV ファイルとして返す。
   *
   * <p>{@code from} / {@code to}（{@code yyyy-MM-dd}、開始日時が基準）と {@code status}（複数指定可）はすべて任意。
   *
   * @param from 開始日の下限（任意）
   * @param to 開始日の上限（任意・この日を含む）
   * @param status ステータス（任意・複数指定可）
   * @return {@code text/csv} の添付ファイル
   */
  @GetMapping("/reservations/csv")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<byte[]> reservationsCsv(
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
      @RequestParam(required = false) List<ReservationStatus> status) {
    CsvFile file = reportService.exportReservations(from, to, status);
    return ResponseEntity.ok()
        .contentType(TEXT_CSV_UTF8)
        .header(
            HttpHeaders.CONTENT_DISPOSITION,
            ContentDisposition.attachment().filename(file.fileName()).build().toString())
        .body(file.content());
  }
}
