package com.example.bookflow.application;

import com.example.bookflow.application.RecurrenceScheduleGenerator.ReservationPeriod;
import com.example.bookflow.application.exception.BusinessException;
import com.example.bookflow.application.exception.ErrorCode;
import com.example.bookflow.application.exception.ReservationConflictException;
import com.example.bookflow.application.exception.ResourceNotFoundException;
import com.example.bookflow.domain.RecurrenceType;
import com.example.bookflow.domain.Reservation;
import com.example.bookflow.domain.ReservationRepository;
import com.example.bookflow.domain.ReservationStatus;
import com.example.bookflow.domain.Resource;
import com.example.bookflow.domain.ResourceRepository;
import com.example.bookflow.domain.Role;
import com.example.bookflow.domain.User;
import com.example.bookflow.presentation.dto.CreateReservationRequest;
import com.example.bookflow.presentation.dto.ReservationResponse;
import com.example.bookflow.presentation.dto.UpdateReservationRequest;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 予約のユースケース Service。
 *
 * <p>BookFlow のドメインの中核。以下の業務ルールを集約する：
 *
 * <ul>
 *   <li>重複予約チェック（{@code PENDING}/{@code APPROVED} との時間帯重複 → 409）
 *   <li>{@code requires_approval} 分岐（false → 即 {@code APPROVED}、true → {@code PENDING}）
 *   <li>所有権チェック（本人または ADMIN のみ操作可 → 403）
 *   <li>ステータスガード（PUT は PENDING のみ・cancel は PENDING/APPROVED のみ → 422）
 * </ul>
 *
 * <p>重複判定ロジックは {@link ResourceService#overlaps} ({@code public static}) を再利用する。
 *
 * <p>【カテゴリ 6 TODO】{@code requires_approval=true} の申請時に {@code approval_steps} を生成する。 承認者割当ルールはカテゴリ
 * 6 の ApprovalStep エンティティ作成と同時に実装する（§承認 参照）。
 */
@Service
@Transactional
public class ReservationService {

  /** 重複チェック対象のステータス（PENDING/APPROVED）。 */
  private static final List<ReservationStatus> OCCUPIED_STATUSES =
      List.of(ReservationStatus.PENDING, ReservationStatus.APPROVED);

  /** キャンセル可能なステータス。 */
  private static final List<ReservationStatus> CANCELLABLE_STATUSES =
      List.of(ReservationStatus.PENDING, ReservationStatus.APPROVED);

  private final ReservationRepository reservationRepository;
  private final ResourceRepository resourceRepository;
  private final ApprovalService approvalService;

  public ReservationService(
      ReservationRepository reservationRepository,
      ResourceRepository resourceRepository,
      ApprovalService approvalService) {
    this.reservationRepository = reservationRepository;
    this.resourceRepository = resourceRepository;
    this.approvalService = approvalService;
  }

  // ---------------------------------------------------------------------------
  // 予約一覧
  // ---------------------------------------------------------------------------

  /**
   * 予約一覧をページネーションで返す。
   *
   * <p>ADMIN は全件、それ以外は本人分のみ。{@code statuses} が空でなければ status フィルタを適用する。
   *
   * @param currentUser ログインユーザー
   * @param statuses ステータスフィルタ（空の場合は全ステータス）
   * @param pageable ページネーション
   * @return 予約ページ
   */
  @Transactional(readOnly = true)
  public Page<ReservationResponse> list(
      User currentUser, Collection<ReservationStatus> statuses, Pageable pageable) {
    boolean isAdmin = currentUser.getRole() == Role.ADMIN;
    boolean hasStatusFilter = statuses != null && !statuses.isEmpty();

    Page<Reservation> page;
    if (isAdmin) {
      page =
          hasStatusFilter
              ? reservationRepository.findByStatusInFetch(statuses, pageable)
              : reservationRepository.findAllFetch(pageable);
    } else {
      page =
          hasStatusFilter
              ? reservationRepository.findByRequesterIdAndStatusInFetch(
                  currentUser.getId(), statuses, pageable)
              : reservationRepository.findByRequesterIdFetch(currentUser.getId(), pageable);
    }
    return page.map(ReservationResponse::from);
  }

  // ---------------------------------------------------------------------------
  // 予約詳細
  // ---------------------------------------------------------------------------

  /**
   * 指定 ID の予約を返す。
   *
   * <p>MEMBER は本人の予約のみアクセス可。他人の予約へのアクセスは 403。
   *
   * @param id 予約 ID
   * @param currentUser ログインユーザー
   * @return {@link ReservationResponse}
   */
  @Transactional(readOnly = true)
  public ReservationResponse get(UUID id, User currentUser) {
    Reservation reservation = findOrThrow(id);
    checkReadAccess(reservation, currentUser);
    return ReservationResponse.from(reservation);
  }

  // ---------------------------------------------------------------------------
  // 予約申請
  // ---------------------------------------------------------------------------

  /**
   * 予約を申請する。
   *
   * <p>業務ロジック：
   *
   * <ol>
   *   <li>リソース存在確認（404）
   *   <li>日時整合性チェック（endAt &gt; startAt）
   *   <li>重複予約チェック（409 {@code RESERVATION_CONFLICT}）
   *   <li>{@code requires_approval} に応じてステータスを決定（false → {@code APPROVED}、true → {@code PENDING}）
   *   <li>予約を保存
   * </ol>
   *
   * <p>【カテゴリ 6 TODO】{@code requires_approval=true} の場合、{@code approval_steps} を生成し承認者を割り当てる。
   *
   * @param req 予約申請リクエスト
   * @param requester 申請ユーザー
   * @return 作成後の {@link ReservationResponse}
   */
  public ReservationResponse create(CreateReservationRequest req, User requester) {
    // 1. リソース存在確認（悲観ロックで取得し、以降の重複チェックを直列化）
    Resource resource =
        resourceRepository
            .findByIdForUpdate(req.resourceId())
            .orElseThrow(() -> new ResourceNotFoundException("リソースが存在しません: " + req.resourceId()));

    // 2. 日時整合性チェック
    if (!req.endAt().isAfter(req.startAt())) {
      throw new BusinessException(ErrorCode.VALIDATION_ERROR, "終了日時は開始日時より後に設定してください。");
    }

    // 3. 重複予約チェック（自分含む全 PENDING/APPROVED を検索）
    checkConflict(resource.getId(), null, req.startAt(), req.endAt());

    // 4. ステータス決定（requires_approval=false → APPROVED、true → PENDING）
    ReservationStatus status =
        resource.isRequiresApproval() ? ReservationStatus.PENDING : ReservationStatus.APPROVED;

    // 5. 予約保存
    Reservation reservation =
        Reservation.create(
            resource,
            requester,
            req.startAt(),
            req.endAt(),
            req.purpose(),
            req.attendeesCount(),
            status);
    Reservation saved = reservationRepository.save(reservation);

    // 6. 【カテゴリ 6 シーム解消】requires_approval=true の場合、承認ステップを生成する
    if (resource.isRequiresApproval()) {
      approvalService.createInitialStep(saved);
    }

    return ReservationResponse.from(saved);
  }

  // ---------------------------------------------------------------------------
  // 繰り返し予約の一括申請
  // ---------------------------------------------------------------------------

  /**
   * 繰り返し予約（毎週・毎月）を一括で申請する。1 件でも重複があれば、全件を作らない。
   *
   * <p>全体が 1 トランザクションで、途中で例外が出れば、全件がロールバックされる。保存の前に、すべての重複を判定する（保存した予約が、次の重複判定に影響しない）。
   *
   * <ol>
   *   <li>リソース存在確認（404）。悲観ロックで取得し、以降の重複チェックを直列化する
   *   <li>日時整合性チェック（endAt &gt; startAt。422）
   *   <li>繰り返しの設定の検証（終了日の必須、開始日時の日付以降。422 {@code VALIDATION_ERROR}）
   *   <li>時間帯の生成（{@link RecurrenceScheduleGenerator}。20 件を超えたら 422 {@code VALIDATION_ERROR}）
   *   <li>生成した時間帯どうしの重複チェック（409 {@code RESERVATION_CONFLICT}）
   *   <li>生成した時間帯ごとに、既存予約との重複チェック（{@link #checkConflict}。409 {@code RESERVATION_CONFLICT}）
   *   <li>{@code requires_approval} に応じてステータスを決定し、予約を保存
   *   <li>{@code requires_approval=true} の場合、予約 1 件ごとに承認ステップを生成
   * </ol>
   *
   * @param req 予約申請リクエスト（{@code recurrenceType} は {@code WEEKLY} / {@code MONTHLY}）
   * @param requester 申請ユーザー
   * @return 作成した予約の一覧（開始日時の昇順）
   * @throws IllegalArgumentException recurrenceType が {@code NONE} または null の場合（呼び出し側の誤り）
   */
  public List<ReservationResponse> createRecurring(CreateReservationRequest req, User requester) {
    RecurrenceType type = req.recurrenceType();
    if (type == null || type == RecurrenceType.NONE) {
      throw new IllegalArgumentException("createRecurring は WEEKLY / MONTHLY のときだけ呼べます: " + type);
    }

    // 1. リソース存在確認（悲観ロックで取得し、以降の重複チェックを直列化）
    Resource resource =
        resourceRepository
            .findByIdForUpdate(req.resourceId())
            .orElseThrow(() -> new ResourceNotFoundException("リソースが存在しません: " + req.resourceId()));

    // 2. 日時整合性チェック
    if (!req.endAt().isAfter(req.startAt())) {
      throw new BusinessException(ErrorCode.VALIDATION_ERROR, "終了日時は開始日時より後に設定してください。");
    }

    // 3. 繰り返しの設定の検証
    LocalDate until = req.recurrenceUntil();
    if (until == null) {
      throw new BusinessException(ErrorCode.VALIDATION_ERROR, "繰り返しの終了日は必須です。");
    }
    if (until.isBefore(req.startAt().toLocalDate())) {
      throw new BusinessException(ErrorCode.VALIDATION_ERROR, "繰り返しの終了日は、開始日以降の日付を指定してください。");
    }

    // 4. 時間帯の生成（20 件を超えたら例外）
    List<ReservationPeriod> periods =
        RecurrenceScheduleGenerator.generate(type, req.startAt(), req.endAt(), until);

    // 5. 生成した時間帯どうしの重複チェック（所要時間が繰り返しの間隔以上のときに起こりうる）
    checkConflictAmong(periods);

    // 6. 既存予約との重複チェック（保存の前に、すべて判定する）
    for (ReservationPeriod period : periods) {
      checkConflict(resource.getId(), null, period.startAt(), period.endAt());
    }

    // 7. ステータス決定と保存、8. 承認ステップの生成（予約 1 件ごと）
    ReservationStatus status =
        resource.isRequiresApproval() ? ReservationStatus.PENDING : ReservationStatus.APPROVED;
    List<ReservationResponse> responses = new ArrayList<>();
    for (ReservationPeriod period : periods) {
      Reservation saved =
          reservationRepository.save(
              Reservation.create(
                      resource,
                      requester,
                      period.startAt(),
                      period.endAt(),
                      req.purpose(),
                      req.attendeesCount(),
                      status)
                  .withRecurrence(type, until));
      if (resource.isRequiresApproval()) {
        approvalService.createInitialStep(saved);
      }
      responses.add(ReservationResponse.from(saved));
    }
    return responses;
  }

  /** 生成した時間帯どうしが重複していないかを確認する（重複があれば 409）。 */
  private void checkConflictAmong(List<ReservationPeriod> periods) {
    for (int i = 0; i < periods.size(); i++) {
      for (int j = i + 1; j < periods.size(); j++) {
        ReservationPeriod a = periods.get(i);
        ReservationPeriod b = periods.get(j);
        if (ResourceService.overlaps(a.startAt(), a.endAt(), b.startAt(), b.endAt())) {
          throw new ReservationConflictException();
        }
      }
    }
  }

  // ---------------------------------------------------------------------------
  // 予約内容更新
  // ---------------------------------------------------------------------------

  /**
   * 予約内容を更新する（{@code PENDING} 状態のみ可）。
   *
   * <p>業務ロジック：
   *
   * <ol>
   *   <li>予約存在確認（404）
   *   <li>所有権チェック（本人のみ・403）
   *   <li>ステータスガード（PENDING のみ・422）
   *   <li>日時整合性チェック
   *   <li>重複予約チェック（自己除外）
   *   <li>更新保存
   * </ol>
   *
   * @param id 予約 ID
   * @param req 更新リクエスト
   * @param currentUser ログインユーザー
   * @return 更新後の {@link ReservationResponse}
   */
  public ReservationResponse update(UUID id, UpdateReservationRequest req, User currentUser) {
    Reservation reservation = findOrThrow(id);

    // 所有権チェック（本人のみ更新可）
    if (!reservation.getRequester().getId().equals(currentUser.getId())) {
      throw new AccessDeniedException("この予約を更新する権限がありません。");
    }

    // ステータスガード（PENDING のみ）
    if (reservation.getStatus() != ReservationStatus.PENDING) {
      throw new BusinessException(
          ErrorCode.VALIDATION_ERROR, "PENDING 状態の予約のみ更新できます。現在のステータス: " + reservation.getStatus());
    }

    // 日時整合性チェック
    if (!req.endAt().isAfter(req.startAt())) {
      throw new BusinessException(ErrorCode.VALIDATION_ERROR, "終了日時は開始日時より後に設定してください。");
    }

    // 重複予約チェック（悲観ロックでリソース行を先取得し、並行操作を直列化してから自己除外チェック）
    resourceRepository
        .findByIdForUpdate(reservation.getResource().getId())
        .orElseThrow(
            () ->
                new ResourceNotFoundException("リソースが存在しません: " + reservation.getResource().getId()));
    checkConflict(reservation.getResource().getId(), id, req.startAt(), req.endAt());

    reservation.update(req.startAt(), req.endAt(), req.purpose(), req.attendeesCount());
    return ReservationResponse.from(reservationRepository.save(reservation));
  }

  // ---------------------------------------------------------------------------
  // キャンセル
  // ---------------------------------------------------------------------------

  /**
   * 予約をキャンセルする（{@code PENDING}/{@code APPROVED} 状態のみ可）。
   *
   * <p>本人または ADMIN のみ操作可。
   *
   * @param id 予約 ID
   * @param currentUser ログインユーザー
   * @return キャンセル後の {@link ReservationResponse}
   */
  public ReservationResponse cancel(UUID id, User currentUser) {
    Reservation reservation = findOrThrow(id);

    // 所有権チェック（本人または ADMIN）
    boolean isAdmin = currentUser.getRole() == Role.ADMIN;
    if (!isAdmin && !reservation.getRequester().getId().equals(currentUser.getId())) {
      throw new AccessDeniedException("この予約をキャンセルする権限がありません。");
    }

    // ステータスガード（PENDING/APPROVED のみ）
    if (!CANCELLABLE_STATUSES.contains(reservation.getStatus())) {
      throw new BusinessException(
          ErrorCode.VALIDATION_ERROR,
          "PENDING または APPROVED 状態の予約のみキャンセルできます。現在のステータス: " + reservation.getStatus());
    }

    reservation.cancel();
    return ReservationResponse.from(reservationRepository.save(reservation));
  }

  // ---------------------------------------------------------------------------
  // 内部ユーティリティ
  // ---------------------------------------------------------------------------

  private Reservation findOrThrow(UUID id) {
    return reservationRepository
        .findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("予約が存在しません: " + id));
  }

  /**
   * 読み取りアクセスの所有権チェック。
   *
   * <p>MEMBER は本人の予約のみ参照可。ADMIN / APPROVER は全件可。
   */
  private void checkReadAccess(Reservation reservation, User currentUser) {
    if (currentUser.getRole() == Role.MEMBER
        && !reservation.getRequester().getId().equals(currentUser.getId())) {
      throw new AccessDeniedException("この予約を参照する権限がありません。");
    }
  }

  /**
   * 重複予約チェック。
   *
   * <p>指定リソースの {@code PENDING}/{@code APPROVED} 予約のうち、{@code startAt}〜{@code endAt} と重複するものが あれば
   * {@link ReservationConflictException} をスローする。
   *
   * @param resourceId チェック対象リソース ID
   * @param excludeId 自己除外する予約 ID（新規作成時は {@code null}）
   * @param startAt 確認対象の開始日時
   * @param endAt 確認対象の終了日時
   */
  private void checkConflict(
      UUID resourceId,
      UUID excludeId,
      java.time.LocalDateTime startAt,
      java.time.LocalDateTime endAt) {
    boolean conflict =
        reservationRepository.findByResource_IdAndStatusIn(resourceId, OCCUPIED_STATUSES).stream()
            .filter(r -> excludeId == null || !r.getId().equals(excludeId))
            .anyMatch(r -> ResourceService.overlaps(r.getStartAt(), r.getEndAt(), startAt, endAt));
    if (conflict) {
      throw new ReservationConflictException();
    }
  }
}
