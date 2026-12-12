package com.example.bookflow.application;

import com.example.bookflow.application.exception.ResourceNotFoundException;
import com.example.bookflow.domain.Reservation;
import com.example.bookflow.domain.ReservationRepository;
import com.example.bookflow.domain.ReservationStatus;
import com.example.bookflow.domain.Resource;
import com.example.bookflow.domain.ResourceCategory;
import com.example.bookflow.domain.ResourceRepository;
import com.example.bookflow.domain.ResourceSpecifications;
import com.example.bookflow.presentation.dto.CreateResourceRequest;
import com.example.bookflow.presentation.dto.OccupiedSlot;
import com.example.bookflow.presentation.dto.ResourceResponse;
import com.example.bookflow.presentation.dto.UpdateResourceRequest;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * リソース（施設・備品）のユースケース Service。
 *
 * <p>カテゴリ 4 で導入する初の Service 層。業務ルールを集約し、Controller は薄く保つ。
 *
 * <ul>
 *   <li>ロール別一覧（ADMIN は inactive 含む、それ以外は active のみ）
 *   <li>空き照会の重複判定（半開区間 {@code [start, end)}・隣接は非重複）
 *   <li>CRUD・ステータス切替
 * </ul>
 *
 * <p>時間帯の重複判定ロジック（{@link #overlaps}）はカテゴリ 5 の {@code 409 RESERVATION_CONFLICT} チェックでも再利用する。
 */
@Service
@Transactional
public class ResourceService {

  private static final List<ReservationStatus> OCCUPIED_STATUSES =
      List.of(ReservationStatus.PENDING, ReservationStatus.APPROVED);

  private final ResourceRepository resourceRepository;
  private final ReservationRepository reservationRepository;

  public ResourceService(
      ResourceRepository resourceRepository, ReservationRepository reservationRepository) {
    this.resourceRepository = resourceRepository;
    this.reservationRepository = reservationRepository;
  }

  // ---------------------------------------------------------------------------
  // リソース一覧
  // ---------------------------------------------------------------------------

  /**
   * リソース一覧を返す（キーワード指定なし）。
   *
   * <p>{@link #list(ResourceCategory, String, LocalDateTime, LocalDateTime, boolean, Pageable)} を
   * {@code keyword = null} で呼ぶ。
   *
   * @param category カテゴリフィルタ（null の場合は全カテゴリ）
   * @param from 空き確認の開始日時（null の場合はフィルタしない）
   * @param to 空き確認の終了日時（null の場合はフィルタしない）
   * @param isAdmin ADMIN ロールであれば inactive を含む
   * @param pageable ページネーション
   * @return {@link ResourceResponse} のページ
   */
  @Transactional(readOnly = true)
  public Page<ResourceResponse> list(
      ResourceCategory category,
      LocalDateTime from,
      LocalDateTime to,
      boolean isAdmin,
      Pageable pageable) {
    return list(category, null, from, to, isAdmin, pageable);
  }

  /**
   * リソース一覧を返す。
   *
   * <p>ADMIN は {@code is_active = false} のリソースも含む。 {@code keyword}
   * を指定した場合は、名称または説明への部分一致（大文字・小文字を区別しない）で 絞り込む。 {@code from} / {@code to} を指定した場合は、当該時間帯に {@code
   * PENDING} / {@code APPROVED} の予約が存在するリソースを除外する（Java 側で重複判定）。 各条件は AND で組み合わせる。
   *
   * @param category カテゴリフィルタ（null の場合は全カテゴリ）
   * @param keyword キーワード（null・空・空白のみの場合はフィルタしない。前後の空白は除去する）
   * @param from 空き確認の開始日時（null の場合はフィルタしない）
   * @param to 空き確認の終了日時（null の場合はフィルタしない）
   * @param isAdmin ADMIN ロールであれば inactive を含む
   * @param pageable ページネーション
   * @return {@link ResourceResponse} のページ
   */
  @Transactional(readOnly = true)
  public Page<ResourceResponse> list(
      ResourceCategory category,
      String keyword,
      LocalDateTime from,
      LocalDateTime to,
      boolean isAdmin,
      Pageable pageable) {
    String normalizedKeyword = normalizeKeyword(keyword);
    if (from != null && to != null) {
      return listWithAvailabilityFilter(category, normalizedKeyword, from, to, isAdmin, pageable);
    }
    return listPaginated(category, normalizedKeyword, isAdmin, pageable);
  }

  /** キーワードの前後の空白を除去する。空・空白のみは null（フィルタなし）にする。 */
  private static String normalizeKeyword(String keyword) {
    if (keyword == null) {
      return null;
    }
    // strip() は全角スペースも除去する（フロントエンドの trim() と挙動をそろえる）
    String stripped = keyword.strip();
    return stripped.isEmpty() ? null : stripped;
  }

  /**
   * キーワード指定時の検索条件を組み立てる（キーワード・カテゴリ・有効フラグの AND）。
   *
   * @param category カテゴリ（null の場合は条件に含めない）
   * @param keyword 正規化済みのキーワード（空でないこと）
   * @param isAdmin ADMIN でなければ有効リソースのみに絞る
   * @return キーワード・（非 ADMIN なら）有効フラグ・（指定があれば）カテゴリを AND で合成した検索条件
   */
  private static Specification<Resource> keywordSpec(
      ResourceCategory category, String keyword, boolean isAdmin) {
    Specification<Resource> spec = ResourceSpecifications.keywordContains(keyword);
    if (!isAdmin) {
      spec = spec.and(ResourceSpecifications.isActive());
    }
    if (category != null) {
      spec = spec.and(ResourceSpecifications.categoryEquals(category));
    }
    return spec;
  }

  /** from/to 指定なし：通常ページネーション。 */
  private Page<ResourceResponse> listPaginated(
      ResourceCategory category, String keyword, boolean isAdmin, Pageable pageable) {
    if (keyword != null) {
      return resourceRepository
          .findAll(keywordSpec(category, keyword, isAdmin), pageable)
          .map(ResourceResponse::from);
    }
    Page<Resource> page;
    if (isAdmin) {
      page =
          category != null
              ? resourceRepository.findByCategory(category, pageable)
              : resourceRepository.findAll(pageable);
    } else {
      page =
          category != null
              ? resourceRepository.findByCategoryAndIsActiveTrue(category, pageable)
              : resourceRepository.findByIsActiveTrue(pageable);
    }
    return page.map(ResourceResponse::from);
  }

  /**
   * from/to 指定あり：全候補を取得し Java で重複判定してから手動ページネーション。
   *
   * <p>重複するリソース ID を一括取得（1 クエリ）し、候補リストから除外する。
   */
  private Page<ResourceResponse> listWithAvailabilityFilter(
      ResourceCategory category,
      String keyword,
      LocalDateTime from,
      LocalDateTime to,
      boolean isAdmin,
      Pageable pageable) {
    // 1. 候補リソースを全取得（ページネーション前）
    List<Resource> candidates = fetchAllCandidates(category, keyword, isAdmin);

    // 2. 候補のうち占有済み予約があるリソース ID を特定（1 クエリ）
    List<UUID> candidateIds = candidates.stream().map(Resource::getId).toList();
    if (!candidateIds.isEmpty()) {
      Set<UUID> occupiedIds =
          reservationRepository
              .findByResource_IdInAndStatusIn(candidateIds, OCCUPIED_STATUSES)
              .stream()
              .filter(r -> overlaps(r.getStartAt(), r.getEndAt(), from, to))
              .map(r -> r.getResource().getId())
              .collect(Collectors.toSet());
      candidates = candidates.stream().filter(r -> !occupiedIds.contains(r.getId())).toList();
    }

    // 3. フィルタ後リストを手動ページネーション
    int total = candidates.size();
    int start = (int) pageable.getOffset();
    int end = Math.min(start + pageable.getPageSize(), total);
    List<ResourceResponse> content =
        start >= total
            ? List.of()
            : candidates.subList(start, end).stream().map(ResourceResponse::from).toList();
    return new PageImpl<>(content, pageable, total);
  }

  private List<Resource> fetchAllCandidates(
      ResourceCategory category, String keyword, boolean isAdmin) {
    if (keyword != null) {
      return resourceRepository.findAll(keywordSpec(category, keyword, isAdmin));
    }
    if (isAdmin) {
      return category != null
          ? resourceRepository.findByCategory(category)
          : resourceRepository.findAll();
    } else {
      return category != null
          ? resourceRepository.findByCategoryAndIsActiveTrue(category)
          : resourceRepository.findByIsActiveTrue();
    }
  }

  // ---------------------------------------------------------------------------
  // リソース詳細
  // ---------------------------------------------------------------------------

  /**
   * 指定 ID のリソースを返す。存在しない場合は 404。
   *
   * @param id リソース ID
   * @return {@link ResourceResponse}
   */
  @Transactional(readOnly = true)
  public ResourceResponse get(UUID id) {
    Resource resource = findOrThrow(id);
    return ResourceResponse.from(resource);
  }

  // ---------------------------------------------------------------------------
  // 登録・更新・ステータス切替
  // ---------------------------------------------------------------------------

  /**
   * リソースを新規登録する（ADMIN のみ）。
   *
   * @param req 登録リクエスト
   * @return 作成後の {@link ResourceResponse}
   */
  public ResourceResponse create(CreateResourceRequest req) {
    Resource resource =
        Resource.create(
            req.name(),
            req.category(),
            req.capacity(),
            req.location(),
            req.requiresApproval(),
            req.isActive(),
            req.description());
    return ResourceResponse.from(resourceRepository.save(resource));
  }

  /**
   * リソースを更新する（ADMIN のみ）。
   *
   * @param id リソース ID
   * @param req 更新リクエスト
   * @return 更新後の {@link ResourceResponse}
   */
  public ResourceResponse update(UUID id, UpdateResourceRequest req) {
    Resource resource = findOrThrow(id);
    resource.update(
        req.name(),
        req.category(),
        req.capacity(),
        req.location(),
        req.requiresApproval(),
        req.isActive(),
        req.description());
    return ResourceResponse.from(resourceRepository.save(resource));
  }

  /**
   * リソースの有効/無効を切り替える（ADMIN のみ）。
   *
   * @param id リソース ID
   * @param isActive true = 有効、false = 無効
   * @return 更新後の {@link ResourceResponse}
   */
  public ResourceResponse changeStatus(UUID id, boolean isActive) {
    Resource resource = findOrThrow(id);
    resource.changeActive(isActive);
    return ResourceResponse.from(resourceRepository.save(resource));
  }

  // ---------------------------------------------------------------------------
  // 空き照会
  // ---------------------------------------------------------------------------

  /**
   * 指定リソース・指定期間の占有済み時間スロットを返す。
   *
   * <p>{@code status IN ('PENDING', 'APPROVED')} の予約のうち、指定期間と重複する予約を返す。 空きスロットの計算はフロントエンド側の責務。
   *
   * @param id リソース ID
   * @param from 照会開始日時（必須）
   * @param to 照会終了日時（必須）
   * @return 占有スロットリスト
   */
  @Transactional(readOnly = true)
  public List<OccupiedSlot> availability(UUID id, LocalDateTime from, LocalDateTime to) {
    findOrThrow(id); // 存在確認（404 チェック）
    return reservationRepository.findByResource_IdAndStatusIn(id, OCCUPIED_STATUSES).stream()
        .filter(r -> overlaps(r.getStartAt(), r.getEndAt(), from, to))
        .map(OccupiedSlot::from)
        .toList();
  }

  // ---------------------------------------------------------------------------
  // 内部ユーティリティ
  // ---------------------------------------------------------------------------

  private Resource findOrThrow(UUID id) {
    return resourceRepository
        .findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("リソースが存在しません: " + id));
  }

  /**
   * 2 つの時間帯が重複するか判定する（半開区間 {@code [start, end)}）。
   *
   * <p>隣接（{@code existingEnd == from} または {@code to == existingStart}）は重複とみなさない。 予約時間帯の重複判定（カテゴリ
   * 4・5 共通ロジック）。
   *
   * @param existingStart 既存予約の開始日時
   * @param existingEnd 既存予約の終了日時
   * @param from 確認対象の開始日時
   * @param to 確認対象の終了日時
   * @return 重複する場合 {@code true}
   */
  public static boolean overlaps(
      LocalDateTime existingStart,
      LocalDateTime existingEnd,
      LocalDateTime from,
      LocalDateTime to) {
    return existingStart.isBefore(to) && existingEnd.isAfter(from);
  }

  /**
   * {@link Collection} 版の {@link #overlaps}（{@link Reservation} バッチフィルタ用）。
   *
   * @param reservation 対象予約
   * @param from 確認対象の開始日時
   * @param to 確認対象の終了日時
   * @return 重複する場合 {@code true}
   */
  static boolean overlaps(Reservation reservation, LocalDateTime from, LocalDateTime to) {
    return overlaps(reservation.getStartAt(), reservation.getEndAt(), from, to);
  }
}
