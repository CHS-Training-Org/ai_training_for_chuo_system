package com.example.bookflow.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.example.bookflow.application.exception.ValidationException;
import com.example.bookflow.domain.Reservation;
import com.example.bookflow.domain.ReservationRepository;
import com.example.bookflow.domain.ReservationStatus;
import com.example.bookflow.domain.Resource;
import com.example.bookflow.domain.ResourceCategory;
import com.example.bookflow.domain.ResourceRepository;
import com.example.bookflow.presentation.dto.ResourceUsageResponse;
import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@link StatisticsService} 単体テスト（ADR-018 準拠・Mockito）。
 *
 * <p>期間内への切り詰め、件数と合計、0 件・無効なリソースの扱い、並び順、期間の検証を確かめる。 期間と重なる予約の絞り込み（JPQL）は {@code
 * ReservationRepositoryStatisticsTest} で H2 に対して確かめる。
 *
 * <p>集計期間はユーザーストーリー US-03 の前提（2026-12-01T00:00〜2027-01-01T00:00）に合わせる。
 */
@ExtendWith(MockitoExtension.class)
class StatisticsServiceTest {

  private static final LocalDateTime FROM = LocalDateTime.of(2026, 12, 1, 0, 0);
  private static final LocalDateTime TO = LocalDateTime.of(2027, 1, 1, 0, 0);

  @Mock private ResourceRepository resourceRepository;
  @Mock private ReservationRepository reservationRepository;

  @InjectMocks private StatisticsService statisticsService;

  // ---------------------------------------------------------------------------
  // テストヘルパー
  // ---------------------------------------------------------------------------

  private static Resource makeResource(String name, boolean isActive) {
    try {
      Resource r = new Resource() {};
      setField(r, "id", UUID.randomUUID());
      setField(r, "name", name);
      setField(r, "category", ResourceCategory.ROOM);
      setField(r, "isActive", isActive);
      setField(r, "requiresApproval", false);
      setField(r, "createdAt", LocalDateTime.of(2025, 4, 1, 9, 0));
      return r;
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }

  private static Reservation makeApproved(
      Resource resource, LocalDateTime start, LocalDateTime end) {
    try {
      Reservation rv = new Reservation() {};
      setField(rv, "id", UUID.randomUUID());
      setField(rv, "resource", resource);
      setField(rv, "startAt", start);
      setField(rv, "endAt", end);
      setField(rv, "status", ReservationStatus.APPROVED);
      return rv;
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }

  private static void setField(Object obj, String name, Object value) throws Exception {
    Field field = obj.getClass().getSuperclass().getDeclaredField(name);
    field.setAccessible(true);
    field.set(obj, value);
  }

  private void givenData(List<Resource> resources, List<Reservation> reservations) {
    when(resourceRepository.findAll()).thenReturn(resources);
    when(reservationRepository.findOverlappingByStatusFetch(ReservationStatus.APPROVED, FROM, TO))
        .thenReturn(reservations);
  }

  private static ResourceUsageResponse usageOf(List<ResourceUsageResponse> result, Resource r) {
    return result.stream().filter(u -> u.resourceId().equals(r.getId())).findFirst().orElseThrow();
  }

  // ---------------------------------------------------------------------------
  // overlapMinutes — 期間内への切り詰め
  // ---------------------------------------------------------------------------

  @Nested
  class OverlapMinutes {

    @Test
    void overlapMinutes_insidePeriod_returnsWholeLength() {
      assertThat(
              StatisticsService.overlapMinutes(
                  LocalDateTime.of(2026, 12, 10, 10, 0),
                  LocalDateTime.of(2026, 12, 10, 12, 0),
                  FROM,
                  TO))
          .isEqualTo(120);
    }

    @Test
    void overlapMinutes_startsBeforePeriod_isClippedAtFrom() {
      // US-03 の a：2026-11-30 22:00〜12-01 02:00 → 12-01 00:00〜02:00 の 120 分
      assertThat(
              StatisticsService.overlapMinutes(
                  LocalDateTime.of(2026, 11, 30, 22, 0),
                  LocalDateTime.of(2026, 12, 1, 2, 0),
                  FROM,
                  TO))
          .isEqualTo(120);
    }

    @Test
    void overlapMinutes_endsAfterPeriod_isClippedAtTo() {
      // US-03 の b：2026-12-31 23:00〜2027-01-01 01:00 → 23:00〜24:00 の 60 分
      assertThat(
              StatisticsService.overlapMinutes(
                  LocalDateTime.of(2026, 12, 31, 23, 0),
                  LocalDateTime.of(2027, 1, 1, 1, 0),
                  FROM,
                  TO))
          .isEqualTo(60);
    }

    @Test
    void overlapMinutes_coversWholePeriod_returnsPeriodLength() {
      // US-03 の 2：両側にはみ出す → 期間の長さ 31 日 × 24 時間 × 60 分 = 44,640 分
      assertThat(
              StatisticsService.overlapMinutes(
                  LocalDateTime.of(2026, 11, 30, 23, 0),
                  LocalDateTime.of(2027, 1, 1, 1, 0),
                  FROM,
                  TO))
          .isEqualTo(44_640);
    }

    @Test
    void overlapMinutes_adjacentOrOutside_returnsZero() {
      // 終端が期間の始端に一致（隣接）
      assertThat(
              StatisticsService.overlapMinutes(
                  LocalDateTime.of(2026, 11, 30, 22, 0), FROM, FROM, TO))
          .isZero();
      // 始端が期間の終端に一致（隣接）
      assertThat(StatisticsService.overlapMinutes(TO, LocalDateTime.of(2027, 1, 1, 2, 0), FROM, TO))
          .isZero();
    }
  }

  // ---------------------------------------------------------------------------
  // resourceUsage — 集計
  // ---------------------------------------------------------------------------

  @Nested
  class ResourceUsage {

    @Test
    void resourceUsage_sumsCountAndClippedMinutesPerResource() {
      // US-03 の 1：a 120 分 + b 60 分 + c 120 分 = 3 件・300 分
      Resource a = makeResource("会議室A", true);
      givenData(
          List.of(a),
          List.of(
              makeApproved(
                  a, LocalDateTime.of(2026, 11, 30, 22, 0), LocalDateTime.of(2026, 12, 1, 2, 0)),
              makeApproved(
                  a, LocalDateTime.of(2026, 12, 31, 23, 0), LocalDateTime.of(2027, 1, 1, 1, 0)),
              makeApproved(
                  a,
                  LocalDateTime.of(2026, 12, 10, 10, 0),
                  LocalDateTime.of(2026, 12, 10, 12, 0))));

      List<ResourceUsageResponse> result = statisticsService.resourceUsage(FROM, TO);

      assertThat(result).hasSize(1);
      ResourceUsageResponse usage = result.get(0);
      assertThat(usage.resourceId()).isEqualTo(a.getId());
      assertThat(usage.resourceName()).isEqualTo("会議室A");
      assertThat(usage.category()).isEqualTo(ResourceCategory.ROOM);
      assertThat(usage.reservationCount()).isEqualTo(3);
      assertThat(usage.totalMinutes()).isEqualTo(300);
    }

    @Test
    void resourceUsage_includesResourcesWithoutReservationsAndInactiveResources() {
      // US-03 の 5：予約のないリソースと無効なリソースも 0 件・0 分で含まれる
      Resource used = makeResource("会議室A", true);
      Resource unused = makeResource("会議室B", true);
      Resource inactive = makeResource("旧会議室", false);
      givenData(
          List.of(used, unused, inactive),
          List.of(
              makeApproved(
                  used,
                  LocalDateTime.of(2026, 12, 10, 10, 0),
                  LocalDateTime.of(2026, 12, 10, 11, 0))));

      List<ResourceUsageResponse> result = statisticsService.resourceUsage(FROM, TO);

      assertThat(result).hasSize(3);
      assertThat(usageOf(result, unused).reservationCount()).isZero();
      assertThat(usageOf(result, unused).totalMinutes()).isZero();
      assertThat(usageOf(result, inactive).reservationCount()).isZero();
      assertThat(usageOf(result, inactive).totalMinutes()).isZero();
      assertThat(usageOf(result, inactive).isActive()).isFalse();
      assertThat(usageOf(result, used).isActive()).isTrue();
    }

    @Test
    void resourceUsage_sortsByTotalMinutesDescThenNameAsc() {
      // US-03 の 6：合計時間の降順、同じ場合は名前の昇順
      Resource small = makeResource("A-小", true);
      Resource largeB = makeResource("B-大", true);
      Resource largeA = makeResource("A-大", true);
      Resource none = makeResource("C-なし", true);
      givenData(
          List.of(small, largeB, none, largeA),
          List.of(
              makeApproved(
                  small,
                  LocalDateTime.of(2026, 12, 2, 10, 0),
                  LocalDateTime.of(2026, 12, 2, 11, 0)),
              makeApproved(
                  largeB,
                  LocalDateTime.of(2026, 12, 3, 10, 0),
                  LocalDateTime.of(2026, 12, 3, 13, 0)),
              makeApproved(
                  largeA,
                  LocalDateTime.of(2026, 12, 4, 10, 0),
                  LocalDateTime.of(2026, 12, 4, 13, 0))));

      List<ResourceUsageResponse> result = statisticsService.resourceUsage(FROM, TO);

      assertThat(result)
          .extracting(ResourceUsageResponse::resourceName)
          .containsExactly("A-大", "B-大", "A-小", "C-なし");
    }

    @Test
    void resourceUsage_fromEqualsTo_throwsValidationException() {
      assertThatThrownBy(() -> statisticsService.resourceUsage(FROM, FROM))
          .isInstanceOf(ValidationException.class);
      verifyNoInteractions(resourceRepository, reservationRepository);
    }

    @Test
    void resourceUsage_fromAfterTo_throwsValidationException() {
      assertThatThrownBy(() -> statisticsService.resourceUsage(TO, FROM))
          .isInstanceOf(ValidationException.class);
      verifyNoInteractions(resourceRepository, reservationRepository);
    }
  }
}
