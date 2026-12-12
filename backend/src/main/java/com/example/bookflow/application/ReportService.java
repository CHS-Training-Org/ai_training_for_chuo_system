package com.example.bookflow.application;

import com.example.bookflow.application.exception.ValidationException;
import com.example.bookflow.domain.Reservation;
import com.example.bookflow.domain.ReservationRepository;
import com.example.bookflow.domain.ReservationSpecifications;
import com.example.bookflow.domain.ReservationStatus;
import com.example.bookflow.domain.ReservationStatusLabel;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 帳票出力サービス（UC-09・CSV 帳票出力）。
 *
 * <p>予約を期間（開始日時基準）とステータスで絞り込み、CSV に変換する。認可は Controller の {@code @PreAuthorize("hasRole('ADMIN')")}
 * が担当し、この Service は持たない（帳票出力は全体が ADMIN 専用のため）。
 */
@Service
public class ReportService {

  /** UTF-8 の BOM。Excel で文字化けしないよう、本文の先頭に付ける。 */
  private static final byte[] UTF8_BOM = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};

  private static final List<String> HEADER =
      List.of("予約ID", "リソース名", "申請者名", "開始日時", "終了日時", "目的", "承認状態");

  private static final DateTimeFormatter DATE_TIME =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

  private static final Sort ORDER = Sort.by(Sort.Order.asc("startAt"), Sort.Order.asc("id"));

  private final ReservationRepository reservationRepository;

  public ReportService(ReservationRepository reservationRepository) {
    this.reservationRepository = reservationRepository;
  }

  /**
   * 予約一覧を CSV にする。
   *
   * <p>期間は開始日時が {@code from} の 00:00 以上、{@code to} の翌日 00:00 未満の予約を対象にする。{@code statuses} が null
   * または空なら全ステータスを対象にする。該当が 0 件でもヘッダ行のみの CSV を返す。
   *
   * @param from 開始日の下限（null 可）
   * @param to 開始日の上限（null 可。この日を含む）
   * @param statuses ステータス（null・空は全件）
   * @return CSV ファイル
   * @throws ValidationException {@code from} が {@code to} より後のとき（400）
   */
  @Transactional(readOnly = true)
  public CsvFile exportReservations(
      LocalDate from, LocalDate to, Collection<ReservationStatus> statuses) {
    if (from != null && to != null && from.isAfter(to)) {
      throw new ValidationException("from は to 以前の日付を指定してください。");
    }

    Specification<Reservation> spec = ReservationSpecifications.fetchResourceAndRequester();
    if (from != null) {
      spec = spec.and(ReservationSpecifications.startAtOnOrAfter(from.atStartOfDay()));
    }
    if (to != null) {
      spec = spec.and(ReservationSpecifications.startAtBefore(to.plusDays(1).atStartOfDay()));
    }
    if (statuses != null && !statuses.isEmpty()) {
      spec = spec.and(ReservationSpecifications.statusIn(statuses));
    }

    List<List<String>> rows =
        reservationRepository.findAll(spec, ORDER).stream().map(ReportService::toRow).toList();
    byte[] body = CsvWriter.write(HEADER, rows).getBytes(StandardCharsets.UTF_8);

    byte[] content = new byte[UTF8_BOM.length + body.length];
    System.arraycopy(UTF8_BOM, 0, content, 0, UTF8_BOM.length);
    System.arraycopy(body, 0, content, UTF8_BOM.length, body.length);

    String fileName =
        "reservations_" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + ".csv";
    return new CsvFile(fileName, content);
  }

  private static List<String> toRow(Reservation r) {
    return List.of(
        r.getId().toString(),
        r.getResource().getName(),
        r.getRequester().getName(),
        r.getStartAt().format(DATE_TIME),
        r.getEndAt().format(DATE_TIME),
        r.getPurpose(),
        ReservationStatusLabel.of(r.getStatus()));
  }
}
