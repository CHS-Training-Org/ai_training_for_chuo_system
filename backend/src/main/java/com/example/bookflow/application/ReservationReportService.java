package com.example.bookflow.application;

import static net.logstash.logback.argument.StructuredArguments.kv;

import com.example.bookflow.domain.Reservation;
import com.example.bookflow.domain.ReservationRepository;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 予約 CSV 帳票の書き出し（{@code api-spec.md §帳票出力}）。
 *
 * <p>{@code StreamingResponseBody} は Controller の戻り後に別スレッドで実行され、{@code open-in-view=false}
 * のためトランザクションがない。 そこで 1 ページ（{@value #PAGE_SIZE} 件）ごとに短い読み取り専用トランザクションを張り、その中で LAZY 関連を {@link
 * ReservationCsvRow} に取り出してから、トランザクションの外で書き出す。メモリは 1 ページぶんで頭打ちになる。
 *
 * <p>ページ間でトランザクションが分かれるため、出力中に予約が増減すると行の重複・欠落が起こりうる（許容事項）。
 */
@Service
public class ReservationReportService {

  private static final Logger LOG = LoggerFactory.getLogger(ReservationReportService.class);

  /** 1 ページの件数。 */
  static final int PAGE_SIZE = 500;

  /** UTF-8 の BOM（Excel での文字化けを防ぐ）。 */
  private static final byte[] BOM = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};

  private final ReservationRepository reservationRepository;
  private final TransactionTemplate readOnlyTransaction;

  public ReservationReportService(
      ReservationRepository reservationRepository, PlatformTransactionManager transactionManager) {
    this.reservationRepository = reservationRepository;
    this.readOnlyTransaction = new TransactionTemplate(transactionManager);
    this.readOnlyTransaction.setReadOnly(true);
  }

  /** 1 ページぶんの行と、次のページがあるか。 */
  private record Chunk(List<ReservationCsvRow> rows, boolean hasNext) {}

  /**
   * 条件に合う予約を CSV として書き出す。
   *
   * <p>BOM → ヘッダ行 → 予約の行（{@value #PAGE_SIZE} 件ごとに flush）の順。{@code out} は閉じない（サーブレットコンテナが管理する）。
   *
   * @param criteria 検証済みの絞り込み条件
   * @param out 書き出し先
   * @param userId 実行ユーザー ID（監査ログ用）
   * @throws IOException 書き出しに失敗したとき（クライアントの切断を含む）
   */
  public void writeCsv(ReservationReportCriteria criteria, OutputStream out, UUID userId)
      throws IOException {
    long start = System.nanoTime();
    long count = 0;
    try {
      out.write(BOM);
      BufferedWriter writer =
          new BufferedWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8));
      writer.write(ReservationCsvFormatter.header());
      writer.flush();

      int page = 0;
      boolean hasNext = true;
      while (hasNext) {
        Chunk chunk = readPage(criteria, page++);
        for (ReservationCsvRow row : chunk.rows()) {
          writer.write(ReservationCsvFormatter.row(row));
        }
        writer.flush();
        count += chunk.rows().size();
        hasNext = chunk.hasNext();
      }
    } catch (IOException e) {
      // クライアントの切断などは通常の事象。サーバーの障害とは区別して DEBUG にとどめる。
      LOG.debug("CSV の書き出し中に I/O エラー（クライアント切断の可能性）: {}", e.toString());
      throw e;
    } catch (RuntimeException e) {
      LOG.error("CSV の書き出し中にエラーが発生した（接続を異常終了させる）", e);
      throw e;
    }
    logCompleted(criteria, userId, count, (System.nanoTime() - start) / 1_000_000);
  }

  private Chunk readPage(ReservationReportCriteria criteria, int page) {
    Chunk chunk =
        readOnlyTransaction.execute(
            tx -> {
              Slice<Reservation> slice =
                  reservationRepository.findForReport(
                      criteria.fromAt(),
                      criteria.toBefore(),
                      criteria.statuses(),
                      PageRequest.of(page, PAGE_SIZE));
              List<ReservationCsvRow> rows =
                  slice.getContent().stream().map(ReservationCsvRow::from).toList();
              return new Chunk(rows, slice.hasNext());
            });
    return Objects.requireNonNull(chunk);
  }

  /** ダウンロードの記録（NFR-S6）。申請者名・リソース名・目的などの中身は記録しない。 */
  private static void logCompleted(
      ReservationReportCriteria criteria, UUID userId, long count, long elapsedMillis) {
    LocalDate from =
        criteria.fromAt().equals(ReservationReportCriteria.LOWER_BOUND)
            ? null
            : criteria.fromAt().toLocalDate();
    LocalDate to =
        criteria.toBefore().equals(ReservationReportCriteria.UPPER_BOUND)
            ? null
            : criteria.toBefore().minusDays(1).toLocalDate();
    LOG.info(
        "予約 CSV を出力した",
        kv("event", "reservation_csv_exported"),
        kv("userId", userId),
        kv("from", from),
        kv("to", to),
        kv("statuses", criteria.statuses()),
        kv("rowCount", count),
        kv("elapsedMillis", elapsedMillis));
  }
}
