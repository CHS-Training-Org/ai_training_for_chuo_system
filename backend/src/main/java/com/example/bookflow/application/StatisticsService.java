package com.example.bookflow.application;

import com.example.bookflow.application.exception.ValidationException;
import com.example.bookflow.domain.Reservation;
import com.example.bookflow.domain.ReservationRepository;
import com.example.bookflow.domain.ReservationStatus;
import com.example.bookflow.domain.Resource;
import com.example.bookflow.domain.ResourceRepository;
import com.example.bookflow.presentation.dto.ResourceUsageResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 利用実績の集計ユースケース Service（requirements.md UC-10、api-spec.md §統計）。
 *
 * <ul>
 *   <li>集計対象は {@code APPROVED} の予約のうち、期間 {@code [from, to)} と重なるもの
 *   <li>件数は重なる予約を 1 件と数え、利用時間は期間内に切り詰めた分数を合計する
 *   <li>無効なリソース・予約 0 件のリソースも含めて全リソースを返す
 *   <li>並び順は合計分数の降順、同じ場合はリソース名の昇順
 * </ul>
 */
@Service
@Transactional(readOnly = true)
public class StatisticsService {

  private static final Comparator<ResourceUsageResponse> USAGE_ORDER =
      Comparator.comparingLong(ResourceUsageResponse::totalMinutes)
          .reversed()
          .thenComparing(ResourceUsageResponse::resourceName);

  private final ResourceRepository resourceRepository;
  private final ReservationRepository reservationRepository;

  public StatisticsService(
      ResourceRepository resourceRepository, ReservationRepository reservationRepository) {
    this.resourceRepository = resourceRepository;
    this.reservationRepository = reservationRepository;
  }

  /**
   * リソース別の利用実績を集計する。
   *
   * @param from 集計期間の開始日時（含む）
   * @param to 集計期間の終了日時（含まない）
   * @return 全リソースの利用実績（合計分数の降順、同じ場合はリソース名の昇順）
   * @throws ValidationException {@code from} が {@code to} 以降の場合
   */
  public List<ResourceUsageResponse> resourceUsage(LocalDateTime from, LocalDateTime to) {
    if (!from.isBefore(to)) {
      throw new ValidationException("from は to より前の日時を指定してください。");
    }

    Map<UUID, List<Reservation>> reservationsByResource =
        reservationRepository
            .findOverlappingByStatusFetch(ReservationStatus.APPROVED, from, to)
            .stream()
            .collect(Collectors.groupingBy(r -> r.getResource().getId()));

    return resourceRepository.findAll().stream()
        .map(
            resource ->
                toUsage(
                    resource,
                    reservationsByResource.getOrDefault(resource.getId(), List.of()),
                    from,
                    to))
        .sorted(USAGE_ORDER)
        .toList();
  }

  private static ResourceUsageResponse toUsage(
      Resource resource, List<Reservation> reservations, LocalDateTime from, LocalDateTime to) {
    long totalMinutes =
        reservations.stream()
            .mapToLong(r -> overlapMinutes(r.getStartAt(), r.getEndAt(), from, to))
            .sum();
    return new ResourceUsageResponse(
        resource.getId(),
        resource.getName(),
        resource.getCategory(),
        resource.isActive(),
        reservations.size(),
        totalMinutes);
  }

  /**
   * 予約 {@code [start, end)} のうち、期間 {@code [from, to)} に入る部分の長さ（分）を返す。
   *
   * <p>重ならない場合は 0 を返す。
   *
   * @param start 予約の開始日時
   * @param end 予約の終了日時
   * @param from 期間の開始日時
   * @param to 期間の終了日時
   * @return 期間内に切り詰めた分数
   */
  static long overlapMinutes(
      LocalDateTime start, LocalDateTime end, LocalDateTime from, LocalDateTime to) {
    LocalDateTime clippedStart = start.isAfter(from) ? start : from;
    LocalDateTime clippedEnd = end.isBefore(to) ? end : to;
    if (!clippedStart.isBefore(clippedEnd)) {
      return 0;
    }
    return Duration.between(clippedStart, clippedEnd).toMinutes();
  }
}
