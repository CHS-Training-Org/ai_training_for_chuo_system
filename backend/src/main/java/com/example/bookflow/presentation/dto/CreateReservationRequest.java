package com.example.bookflow.presentation.dto;

import com.example.bookflow.domain.RecurrenceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 予約申請リクエスト DTO（{@code api-spec.md §予約 POST} 準拠）。
 *
 * <p>{@code resourceId} を含む（{@link UpdateReservationRequest} は含まない点に注意）。
 *
 * <p>{@code recurrenceType}・{@code recurrenceUntil} は任意。{@code recurrenceType} が未指定または {@code NONE}
 * のときは従来どおり 1 件の予約を作り、{@code recurrenceUntil} は無視する。{@code WEEKLY} / {@code MONTHLY} のときは、{@code
 * recurrenceUntil} が必須で、複数の予約を一括で作る（検証は {@code ReservationService#createRecurring}）。
 */
public record CreateReservationRequest(
    @NotNull(message = "リソース ID は必須です。") UUID resourceId,
    @NotNull(message = "開始日時は必須です。") LocalDateTime startAt,
    @NotNull(message = "終了日時は必須です。") LocalDateTime endAt,
    @NotBlank(message = "利用目的は必須です。") @Size(max = 255, message = "利用目的は 255 文字以内で入力してください。")
        String purpose,
    @Positive(message = "参加人数は 1 以上で入力してください。") Integer attendeesCount,
    RecurrenceType recurrenceType,
    LocalDate recurrenceUntil) {}
