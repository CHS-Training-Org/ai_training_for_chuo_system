package com.example.bookflow.presentation.dto;

import com.example.bookflow.domain.ResourceCategory;
import java.util.UUID;

/**
 * リソース別の利用実績 DTO（api-spec.md §統計 {@code GET /api/statistics/resources} 権威定義）。
 *
 * <p>フロントエンドの {@code ResourceUsageResponseSchema}（{@code src/lib/types/api.ts}）と同一の JSON フィールド名を持つ。
 *
 * @param resourceId リソース ID
 * @param resourceName リソース名
 * @param category カテゴリ
 * @param isActive リソースが有効かどうか
 * @param reservationCount 集計期間と重なる承認済み予約の件数
 * @param totalMinutes 集計期間内に切り詰めた利用時間の合計（分）
 */
public record ResourceUsageResponse(
    UUID resourceId,
    String resourceName,
    ResourceCategory category,
    boolean isActive,
    long reservationCount,
    long totalMinutes) {}
