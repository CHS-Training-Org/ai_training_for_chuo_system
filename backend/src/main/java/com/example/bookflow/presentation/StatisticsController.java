package com.example.bookflow.presentation;

import com.example.bookflow.application.StatisticsService;
import com.example.bookflow.presentation.dto.ResourceUsageResponse;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 統計コントローラ（api-spec.md §統計 準拠）。
 *
 * <ul>
 *   <li>{@code GET /api/statistics/resources} — リソース別の利用実績（ADMIN のみ）
 * </ul>
 *
 * <p>認可ルール：{@code @PreAuthorize("hasRole('ADMIN')")}。フロントエンドでも {@code AdminLayout} でロール制御を行うが、
 * バックエンドで二重チェックする。
 */
@RestController
@RequestMapping("/api/statistics")
public class StatisticsController {

  private final StatisticsService statisticsService;

  public StatisticsController(StatisticsService statisticsService) {
    this.statisticsService = statisticsService;
  }

  /**
   * リソース別の利用実績を返す（ADMIN のみ）。
   *
   * <p>{@code from}・{@code to} は必須。欠けている場合は Spring が {@code
   * MissingServletRequestParameterException} を投げ、 {@code GlobalExceptionHandler} が {@code 400
   * VALIDATION_ERROR} を返す。{@code from >= to} の検証は Service が行う。
   *
   * @param from 集計期間の開始日時（含む）
   * @param to 集計期間の終了日時（含まない）
   * @return 全リソースの利用実績
   */
  @GetMapping("/resources")
  @PreAuthorize("hasRole('ADMIN')")
  public List<ResourceUsageResponse> resourceUsage(
      @RequestParam LocalDateTime from, @RequestParam LocalDateTime to) {
    return statisticsService.resourceUsage(from, to);
  }
}
