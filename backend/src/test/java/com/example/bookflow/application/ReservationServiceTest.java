package com.example.bookflow.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.bookflow.application.exception.BusinessException;
import com.example.bookflow.application.exception.ReservationConflictException;
import com.example.bookflow.application.exception.ResourceNotFoundException;
import com.example.bookflow.domain.RecurrenceType;
import com.example.bookflow.domain.Reservation;
import com.example.bookflow.domain.ReservationRepository;
import com.example.bookflow.domain.ReservationStatus;
import com.example.bookflow.domain.Resource;
import com.example.bookflow.domain.ResourceCategory;
import com.example.bookflow.domain.ResourceRepository;
import com.example.bookflow.domain.Role;
import com.example.bookflow.domain.User;
import com.example.bookflow.presentation.dto.CreateReservationRequest;
import com.example.bookflow.presentation.dto.ReservationResponse;
import com.example.bookflow.presentation.dto.UpdateReservationRequest;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

/**
 * {@link ReservationService} 単体テスト（ADR-018 準拠・Mockito）。
 *
 * <p>業務ルール（重複予約チェック・requires_approval 分岐・所有権チェック・ステータスガード）を単体で検証する。 テスト命名規約（ADR-018）: {@code
 * methodName_condition_expectedBehavior}
 */
@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

  @Mock private ReservationRepository reservationRepository;
  @Mock private ResourceRepository resourceRepository;
  @Mock private ApprovalService approvalService;

  @InjectMocks private ReservationService reservationService;

  // ---------------------------------------------------------------------------
  // テストヘルパー：リフレクションでエンティティのフィールドを設定する
  // ---------------------------------------------------------------------------

  private static Resource makeResource(UUID id, boolean requiresApproval) {
    try {
      Resource r = new Resource() {};
      setField(r, "id", id);
      setField(r, "name", "テスト会議室");
      setField(r, "category", ResourceCategory.ROOM);
      setField(r, "isActive", true);
      setField(r, "requiresApproval", requiresApproval);
      setField(r, "createdAt", LocalDateTime.of(2025, 4, 1, 9, 0));
      return r;
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }

  private static User makeUser(UUID id, Role role) {
    try {
      User u = new User() {};
      setField(u, "id", id);
      setField(u, "name", "テストユーザー");
      setField(u, "cognitoSub", "test-sub-" + id);
      setField(u, "email", "test-" + id + "@example.com");
      setField(u, "role", role);
      setField(u, "createdAt", LocalDateTime.of(2025, 4, 1, 9, 0));
      return u;
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }

  private static Reservation makeReservation(
      UUID id,
      Resource resource,
      User requester,
      LocalDateTime start,
      LocalDateTime end,
      ReservationStatus status) {
    try {
      Reservation rv = new Reservation() {};
      setField(rv, "id", id);
      setField(rv, "resource", resource);
      setField(rv, "requester", requester);
      setField(rv, "startAt", start);
      setField(rv, "endAt", end);
      setField(rv, "status", status);
      setField(rv, "purpose", "テスト会議");
      setField(rv, "createdAt", LocalDateTime.of(2025, 6, 1, 9, 0));
      setField(rv, "updatedAt", LocalDateTime.of(2025, 6, 1, 9, 0));
      return rv;
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }

  private static void setField(Object obj, String name, Object value) throws Exception {
    Class<?> clazz = obj.getClass().getSuperclass();
    if (clazz == Object.class) clazz = obj.getClass();
    Field field;
    try {
      field = clazz.getDeclaredField(name);
    } catch (NoSuchFieldException e) {
      field = clazz.getSuperclass().getDeclaredField(name);
    }
    field.setAccessible(true);
    field.set(obj, value);
  }

  // ---------------------------------------------------------------------------
  // create — 予約申請
  // ---------------------------------------------------------------------------

  @Nested
  class Create {

    private final UUID resourceId = UUID.fromString("20000000-0000-0000-0000-000000000001");
    private final UUID userId = UUID.fromString("20000000-0000-0000-0000-000000000002");
    private final LocalDateTime start = LocalDateTime.of(2025, 6, 10, 10, 0);
    private final LocalDateTime end = LocalDateTime.of(2025, 6, 10, 12, 0);

    private Resource resource;
    private User requester;

    @BeforeEach
    void setUp() {
      resource = makeResource(resourceId, false);
      requester = makeUser(userId, Role.MEMBER);
      // findByIdForUpdate: 悲観ロック取得（create/update の重複チェック直列化に使用）
      lenient()
          .when(resourceRepository.findByIdForUpdate(resourceId))
          .thenReturn(Optional.of(resource));
      lenient()
          .when(reservationRepository.findByResource_IdAndStatusIn(eq(resourceId), anyCollection()))
          .thenReturn(List.of());
      lenient()
          .when(reservationRepository.save(any(Reservation.class)))
          .thenAnswer(inv -> inv.getArgument(0));
      // ApprovalService.createInitialStep は void のため lenient doNothing で登録
      // requires_approval=true のテストのみ実際に呼ばれるが、他テストで UnnecessaryStubbingException を
      // 防ぐため lenient() を使用（Cat 5 と同じパターン）
      lenient().doNothing().when(approvalService).createInitialStep(any(Reservation.class));
    }

    @Test
    void create_noConflictRequiresApprovalFalse_returnsApproved() {
      CreateReservationRequest req =
          new CreateReservationRequest(resourceId, start, end, "週次ミーティング", 5, null, null);

      ReservationResponse response = reservationService.create(req, requester);

      assertThat(response.status()).isEqualTo("APPROVED");
      assertThat(response.resourceId()).isEqualTo(resourceId);
    }

    @Test
    void create_noConflictRequiresApprovalTrue_returnsPending() throws Exception {
      setField(resource, "requiresApproval", true);
      CreateReservationRequest req =
          new CreateReservationRequest(resourceId, start, end, "承認が必要な会議", null, null, null);

      ReservationResponse response = reservationService.create(req, requester);

      assertThat(response.status()).isEqualTo("PENDING");
    }

    @Test
    void create_withConflict_throwsReservationConflictException() {
      // 重複する既存予約を stub
      Reservation existing =
          makeReservation(
              UUID.randomUUID(),
              resource,
              requester,
              start.minusHours(1),
              start.plusHours(1),
              ReservationStatus.APPROVED);
      when(reservationRepository.findByResource_IdAndStatusIn(eq(resourceId), anyCollection()))
          .thenReturn(List.of(existing));

      CreateReservationRequest req =
          new CreateReservationRequest(resourceId, start, end, "テスト", null, null, null);

      assertThatThrownBy(() -> reservationService.create(req, requester))
          .isInstanceOf(ReservationConflictException.class);
    }

    @Test
    void create_adjacentReservation_returnsApproved() {
      // 隣接する既存予約（end == start）は重複ではない
      Reservation existing =
          makeReservation(
              UUID.randomUUID(),
              resource,
              requester,
              start.minusHours(2),
              start, // end == start
              ReservationStatus.APPROVED);
      when(reservationRepository.findByResource_IdAndStatusIn(eq(resourceId), anyCollection()))
          .thenReturn(List.of(existing));

      CreateReservationRequest req =
          new CreateReservationRequest(resourceId, start, end, "テスト", null, null, null);

      ReservationResponse response = reservationService.create(req, requester);

      assertThat(response.status()).isEqualTo("APPROVED");
    }

    @Test
    void create_endBeforeStart_throwsBusinessException() {
      CreateReservationRequest req =
          new CreateReservationRequest(
              resourceId, end, start, "テスト", null, null, null); // endAt < startAt

      assertThatThrownBy(() -> reservationService.create(req, requester))
          .isInstanceOf(BusinessException.class);
    }

    @Test
    void create_resourceNotFound_throwsResourceNotFoundException() {
      UUID unknownId = UUID.randomUUID();
      when(resourceRepository.findByIdForUpdate(unknownId)).thenReturn(Optional.empty());

      CreateReservationRequest req =
          new CreateReservationRequest(unknownId, start, end, "テスト", null, null, null);

      assertThatThrownBy(() -> reservationService.create(req, requester))
          .isInstanceOf(ResourceNotFoundException.class);
    }
  }

  // ---------------------------------------------------------------------------
  // createRecurring — 繰り返し予約の一括申請
  // ---------------------------------------------------------------------------

  @Nested
  class CreateRecurring {

    private final UUID resourceId = UUID.fromString("20000000-0000-0000-0000-000000000101");
    private final UUID userId = UUID.fromString("20000000-0000-0000-0000-000000000102");
    // 2025-06-02 は月曜日
    private final LocalDateTime start = LocalDateTime.of(2025, 6, 2, 10, 0);
    private final LocalDateTime end = LocalDateTime.of(2025, 6, 2, 12, 0);

    private Resource resource;
    private User requester;

    @BeforeEach
    void setUp() {
      resource = makeResource(resourceId, false);
      requester = makeUser(userId, Role.MEMBER);
      lenient()
          .when(resourceRepository.findByIdForUpdate(resourceId))
          .thenReturn(Optional.of(resource));
      lenient()
          .when(reservationRepository.findByResource_IdAndStatusIn(eq(resourceId), anyCollection()))
          .thenReturn(List.of());
      lenient()
          .when(reservationRepository.save(any(Reservation.class)))
          .thenAnswer(inv -> inv.getArgument(0));
      lenient().doNothing().when(approvalService).createInitialStep(any(Reservation.class));
    }

    private CreateReservationRequest request(
        LocalDateTime startAt, LocalDateTime endAt, RecurrenceType type, LocalDate until) {
      return new CreateReservationRequest(resourceId, startAt, endAt, "定例会議", 5, type, until);
    }

    @Test
    void createRecurring_weekly_savesOneReservationPerWeekAndReturnsThemInOrder() {
      // 6/2（月）から 6/23（月）まで毎週 → 4 件（終了日の当日を含む）
      CreateReservationRequest req =
          request(start, end, RecurrenceType.WEEKLY, LocalDate.of(2025, 6, 23));

      List<ReservationResponse> responses = reservationService.createRecurring(req, requester);

      assertThat(responses).hasSize(4);
      assertThat(responses)
          .extracting(ReservationResponse::startAt)
          .containsExactly(
              LocalDateTime.of(2025, 6, 2, 10, 0),
              LocalDateTime.of(2025, 6, 9, 10, 0),
              LocalDateTime.of(2025, 6, 16, 10, 0),
              LocalDateTime.of(2025, 6, 23, 10, 0));
      assertThat(responses)
          .extracting(ReservationResponse::endAt)
          .containsExactly(
              LocalDateTime.of(2025, 6, 2, 12, 0),
              LocalDateTime.of(2025, 6, 9, 12, 0),
              LocalDateTime.of(2025, 6, 16, 12, 0),
              LocalDateTime.of(2025, 6, 23, 12, 0));
      assertThat(responses).extracting(ReservationResponse::status).containsOnly("APPROVED");
    }

    @Test
    void createRecurring_weekly_savesRecurrenceSettingsOnEveryReservation() {
      CreateReservationRequest req =
          request(start, end, RecurrenceType.WEEKLY, LocalDate.of(2025, 6, 16));

      reservationService.createRecurring(req, requester);

      ArgumentCaptor<Reservation> captor = ArgumentCaptor.forClass(Reservation.class);
      verify(reservationRepository, times(3)).save(captor.capture());
      assertThat(captor.getAllValues())
          .allSatisfy(
              r -> {
                assertThat(r.getRecurrenceType()).isEqualTo(RecurrenceType.WEEKLY);
                assertThat(r.getRecurrenceUntil()).isEqualTo(LocalDate.of(2025, 6, 16));
              });
    }

    @Test
    void createRecurring_monthlyFromEndOfMonth_clampsToLastDayOfEachMonth() {
      // 1/31 から毎月 → 1/31、2/28、3/31、4/30（毎回、最初の開始日を基準にする）
      CreateReservationRequest req =
          request(
              LocalDateTime.of(2025, 1, 31, 10, 0),
              LocalDateTime.of(2025, 1, 31, 12, 0),
              RecurrenceType.MONTHLY,
              LocalDate.of(2025, 4, 30));

      List<ReservationResponse> responses = reservationService.createRecurring(req, requester);

      assertThat(responses)
          .extracting(r -> r.startAt().toLocalDate())
          .containsExactly(
              LocalDate.of(2025, 1, 31),
              LocalDate.of(2025, 2, 28),
              LocalDate.of(2025, 3, 31),
              LocalDate.of(2025, 4, 30));
    }

    @Test
    void createRecurring_requiresApproval_createsPendingReservationsAndOneApprovalStepEach()
        throws Exception {
      setField(resource, "requiresApproval", true);
      CreateReservationRequest req =
          request(start, end, RecurrenceType.WEEKLY, LocalDate.of(2025, 6, 16));

      List<ReservationResponse> responses = reservationService.createRecurring(req, requester);

      assertThat(responses).extracting(ReservationResponse::status).containsOnly("PENDING");
      verify(approvalService, times(3)).createInitialStep(any(Reservation.class));
    }

    @Test
    void createRecurring_noApprovalRequired_doesNotCreateApprovalSteps() {
      CreateReservationRequest req =
          request(start, end, RecurrenceType.WEEKLY, LocalDate.of(2025, 6, 16));

      reservationService.createRecurring(req, requester);

      verify(approvalService, never()).createInitialStep(any(Reservation.class));
    }

    @Test
    void createRecurring_oneOccurrenceConflictsWithExisting_throwsAndSavesNothing() {
      // 2 件目（6/9 10:00-12:00）に、既存の承認済み予約が重なる
      Reservation existing =
          makeReservation(
              UUID.randomUUID(),
              resource,
              requester,
              LocalDateTime.of(2025, 6, 9, 11, 0),
              LocalDateTime.of(2025, 6, 9, 13, 0),
              ReservationStatus.APPROVED);
      when(reservationRepository.findByResource_IdAndStatusIn(eq(resourceId), anyCollection()))
          .thenReturn(List.of(existing));
      CreateReservationRequest req =
          request(start, end, RecurrenceType.WEEKLY, LocalDate.of(2025, 6, 23));

      assertThatThrownBy(() -> reservationService.createRecurring(req, requester))
          .isInstanceOf(ReservationConflictException.class);

      // 保存の前に、すべての重複を判定する（1 件も保存されない）
      verify(reservationRepository, never()).save(any(Reservation.class));
      verify(approvalService, never()).createInitialStep(any(Reservation.class));
    }

    @Test
    void createRecurring_generatedPeriodsOverlapEachOther_throwsAndSavesNothing() {
      // 所要時間（8 日）が間隔（7 日）以上のため、生成した時間帯どうしが重なる
      CreateReservationRequest req =
          request(start, start.plusDays(8), RecurrenceType.WEEKLY, LocalDate.of(2025, 6, 16));

      assertThatThrownBy(() -> reservationService.createRecurring(req, requester))
          .isInstanceOf(ReservationConflictException.class);

      verify(reservationRepository, never()).save(any(Reservation.class));
    }

    @Test
    void createRecurring_untilIsNull_throwsValidationErrorAndSavesNothing() {
      CreateReservationRequest req = request(start, end, RecurrenceType.WEEKLY, null);

      assertThatThrownBy(() -> reservationService.createRecurring(req, requester))
          .isInstanceOfSatisfying(
              BusinessException.class, e -> assertThat(e.getCode()).isEqualTo("VALIDATION_ERROR"));

      verify(reservationRepository, never()).save(any(Reservation.class));
    }

    @Test
    void createRecurring_untilBeforeStartDate_throwsValidationErrorAndSavesNothing() {
      CreateReservationRequest req =
          request(start, end, RecurrenceType.MONTHLY, LocalDate.of(2025, 6, 1));

      assertThatThrownBy(() -> reservationService.createRecurring(req, requester))
          .isInstanceOfSatisfying(
              BusinessException.class, e -> assertThat(e.getCode()).isEqualTo("VALIDATION_ERROR"));

      verify(reservationRepository, never()).save(any(Reservation.class));
    }

    @Test
    void createRecurring_untilSameDayAsStart_createsExactlyOneReservation() {
      CreateReservationRequest req =
          request(start, end, RecurrenceType.WEEKLY, LocalDate.of(2025, 6, 2));

      List<ReservationResponse> responses = reservationService.createRecurring(req, requester);

      assertThat(responses).hasSize(1);
    }

    @Test
    void createRecurring_exactlyTwentyOccurrences_isAllowed() {
      // 6/2 から 19 週後（20 件目）まで
      CreateReservationRequest req =
          request(start, end, RecurrenceType.WEEKLY, start.plusWeeks(19).toLocalDate());

      List<ReservationResponse> responses = reservationService.createRecurring(req, requester);

      assertThat(responses).hasSize(20);
    }

    @Test
    void createRecurring_moreThanTwentyOccurrences_throwsValidationErrorBeforeAnyConflictCheck() {
      // 20 週後（21 件目）まで → 上限超過
      CreateReservationRequest req =
          request(start, end, RecurrenceType.WEEKLY, start.plusWeeks(20).toLocalDate());

      assertThatThrownBy(() -> reservationService.createRecurring(req, requester))
          .isInstanceOfSatisfying(
              BusinessException.class, e -> assertThat(e.getCode()).isEqualTo("VALIDATION_ERROR"));

      // 生成の段階で打ち切るため、重複判定にも保存にも進まない
      verify(reservationRepository, never()).findByResource_IdAndStatusIn(any(), anyCollection());
      verify(reservationRepository, never()).save(any(Reservation.class));
    }

    @Test
    void createRecurring_endBeforeStart_throwsBusinessException() {
      CreateReservationRequest req =
          request(end, start, RecurrenceType.WEEKLY, LocalDate.of(2025, 6, 23));

      assertThatThrownBy(() -> reservationService.createRecurring(req, requester))
          .isInstanceOf(BusinessException.class);
    }

    @Test
    void createRecurring_resourceNotFound_throwsResourceNotFoundException() {
      UUID unknownId = UUID.randomUUID();
      when(resourceRepository.findByIdForUpdate(unknownId)).thenReturn(Optional.empty());
      CreateReservationRequest req =
          new CreateReservationRequest(
              unknownId,
              start,
              end,
              "定例会議",
              null,
              RecurrenceType.WEEKLY,
              LocalDate.of(2025, 6, 23));

      assertThatThrownBy(() -> reservationService.createRecurring(req, requester))
          .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createRecurring_recurrenceTypeNone_throwsIllegalArgumentException() {
      CreateReservationRequest req =
          request(start, end, RecurrenceType.NONE, LocalDate.of(2025, 6, 23));

      assertThatThrownBy(() -> reservationService.createRecurring(req, requester))
          .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void createRecurring_approverNotAvailable_propagatesExceptionForRollback() throws Exception {
      setField(resource, "requiresApproval", true);
      doThrow(new BusinessException("APPROVER_NOT_AVAILABLE", "承認者が存在しません。"))
          .when(approvalService)
          .createInitialStep(any(Reservation.class));
      CreateReservationRequest req =
          request(start, end, RecurrenceType.WEEKLY, LocalDate.of(2025, 6, 16));

      // 例外が伝わることで、@Transactional により、保存済みの分も含めて全件ロールバックされる
      assertThatThrownBy(() -> reservationService.createRecurring(req, requester))
          .isInstanceOfSatisfying(
              BusinessException.class,
              e -> assertThat(e.getCode()).isEqualTo("APPROVER_NOT_AVAILABLE"));
    }
  }

  // ---------------------------------------------------------------------------
  // get — 予約詳細（所有権チェック）
  // ---------------------------------------------------------------------------

  @Nested
  class Get {

    private final UUID reservationId = UUID.fromString("20000000-0000-0000-0000-000000000010");
    private final UUID ownerId = UUID.fromString("20000000-0000-0000-0000-000000000011");
    private final UUID otherId = UUID.fromString("20000000-0000-0000-0000-000000000012");

    @Test
    void get_ownerAccess_returnsResponse() {
      Resource resource = makeResource(UUID.randomUUID(), false);
      User owner = makeUser(ownerId, Role.MEMBER);
      Reservation reservation =
          makeReservation(
              reservationId,
              resource,
              owner,
              LocalDateTime.of(2025, 6, 10, 10, 0),
              LocalDateTime.of(2025, 6, 10, 12, 0),
              ReservationStatus.PENDING);
      when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(reservation));

      ReservationResponse response = reservationService.get(reservationId, owner);

      assertThat(response.id()).isEqualTo(reservationId);
    }

    @Test
    void get_otherMemberAccess_throwsAccessDeniedException() {
      Resource resource = makeResource(UUID.randomUUID(), false);
      User owner = makeUser(ownerId, Role.MEMBER);
      User other = makeUser(otherId, Role.MEMBER);
      Reservation reservation =
          makeReservation(
              reservationId,
              resource,
              owner,
              LocalDateTime.of(2025, 6, 10, 10, 0),
              LocalDateTime.of(2025, 6, 10, 12, 0),
              ReservationStatus.PENDING);
      when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(reservation));

      assertThatThrownBy(() -> reservationService.get(reservationId, other))
          .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void get_adminAccess_returnsResponse() {
      Resource resource = makeResource(UUID.randomUUID(), false);
      User owner = makeUser(ownerId, Role.MEMBER);
      User admin = makeUser(UUID.randomUUID(), Role.ADMIN);
      Reservation reservation =
          makeReservation(
              reservationId,
              resource,
              owner,
              LocalDateTime.of(2025, 6, 10, 10, 0),
              LocalDateTime.of(2025, 6, 10, 12, 0),
              ReservationStatus.PENDING);
      when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(reservation));

      ReservationResponse response = reservationService.get(reservationId, admin);

      assertThat(response.id()).isEqualTo(reservationId);
    }

    @Test
    void get_notFound_throwsResourceNotFoundException() {
      UUID unknownId = UUID.randomUUID();
      when(reservationRepository.findById(unknownId)).thenReturn(Optional.empty());
      User user = makeUser(UUID.randomUUID(), Role.MEMBER);

      assertThatThrownBy(() -> reservationService.get(unknownId, user))
          .isInstanceOf(ResourceNotFoundException.class);
    }
  }

  // ---------------------------------------------------------------------------
  // update — 予約更新
  // ---------------------------------------------------------------------------

  @Nested
  class Update {

    private final UUID reservationId = UUID.fromString("20000000-0000-0000-0000-000000000020");
    private final UUID ownerId = UUID.fromString("20000000-0000-0000-0000-000000000021");
    private final UUID otherId = UUID.fromString("20000000-0000-0000-0000-000000000022");
    private final UUID resourceId = UUID.fromString("20000000-0000-0000-0000-000000000023");

    private final LocalDateTime newStart = LocalDateTime.of(2025, 6, 10, 14, 0);
    private final LocalDateTime newEnd = LocalDateTime.of(2025, 6, 10, 16, 0);

    @Test
    void update_pendingReservationByOwner_returnsUpdated() {
      Resource resource = makeResource(resourceId, false);
      User owner = makeUser(ownerId, Role.MEMBER);
      Reservation reservation =
          makeReservation(
              reservationId,
              resource,
              owner,
              LocalDateTime.of(2025, 6, 10, 10, 0),
              LocalDateTime.of(2025, 6, 10, 12, 0),
              ReservationStatus.PENDING);
      when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(reservation));
      // findByIdForUpdate: 悲観ロック取得（update の重複チェック直列化に使用）
      when(resourceRepository.findByIdForUpdate(resourceId)).thenReturn(Optional.of(resource));
      when(reservationRepository.findByResource_IdAndStatusIn(eq(resourceId), anyCollection()))
          .thenReturn(List.of(reservation)); // 自己のみ → 自己除外でコンフリクトなし
      when(reservationRepository.save(any(Reservation.class)))
          .thenAnswer(inv -> inv.getArgument(0));

      UpdateReservationRequest req = new UpdateReservationRequest(newStart, newEnd, "更新後の会議", 3);
      ReservationResponse response = reservationService.update(reservationId, req, owner);

      assertThat(response.startAt()).isEqualTo(newStart);
      assertThat(response.endAt()).isEqualTo(newEnd);
    }

    @Test
    void update_approvedReservation_throwsBusinessException() {
      Resource resource = makeResource(resourceId, false);
      User owner = makeUser(ownerId, Role.MEMBER);
      Reservation reservation =
          makeReservation(
              reservationId,
              resource,
              owner,
              LocalDateTime.of(2025, 6, 10, 10, 0),
              LocalDateTime.of(2025, 6, 10, 12, 0),
              ReservationStatus.APPROVED);
      when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(reservation));

      UpdateReservationRequest req = new UpdateReservationRequest(newStart, newEnd, "テスト", null);

      assertThatThrownBy(() -> reservationService.update(reservationId, req, owner))
          .isInstanceOf(BusinessException.class);
    }

    @Test
    void update_otherMemberAccess_throwsAccessDeniedException() {
      Resource resource = makeResource(resourceId, false);
      User owner = makeUser(ownerId, Role.MEMBER);
      User other = makeUser(otherId, Role.MEMBER);
      Reservation reservation =
          makeReservation(
              reservationId,
              resource,
              owner,
              LocalDateTime.of(2025, 6, 10, 10, 0),
              LocalDateTime.of(2025, 6, 10, 12, 0),
              ReservationStatus.PENDING);
      when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(reservation));

      UpdateReservationRequest req = new UpdateReservationRequest(newStart, newEnd, "テスト", null);

      assertThatThrownBy(() -> reservationService.update(reservationId, req, other))
          .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void update_conflictWithOtherReservation_throwsReservationConflictException() {
      Resource resource = makeResource(resourceId, false);
      User owner = makeUser(ownerId, Role.MEMBER);
      Reservation reservation =
          makeReservation(
              reservationId,
              resource,
              owner,
              LocalDateTime.of(2025, 6, 10, 10, 0),
              LocalDateTime.of(2025, 6, 10, 12, 0),
              ReservationStatus.PENDING);
      // 別の予約が新しい時間帯と重複
      User other = makeUser(otherId, Role.MEMBER);
      Reservation conflicting =
          makeReservation(
              UUID.randomUUID(),
              resource,
              other,
              newStart.minusHours(1),
              newStart.plusHours(1),
              ReservationStatus.APPROVED);
      when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(reservation));
      // findByIdForUpdate: 悲観ロック取得（update の重複チェック直列化に使用）
      when(resourceRepository.findByIdForUpdate(resourceId)).thenReturn(Optional.of(resource));
      when(reservationRepository.findByResource_IdAndStatusIn(eq(resourceId), anyCollection()))
          .thenReturn(List.of(reservation, conflicting)); // 自己 + 重複他予約

      UpdateReservationRequest req = new UpdateReservationRequest(newStart, newEnd, "テスト", null);

      assertThatThrownBy(() -> reservationService.update(reservationId, req, owner))
          .isInstanceOf(ReservationConflictException.class);
    }
  }

  // ---------------------------------------------------------------------------
  // cancel — キャンセル
  // ---------------------------------------------------------------------------

  @Nested
  class Cancel {

    private final UUID reservationId = UUID.fromString("20000000-0000-0000-0000-000000000030");
    private final UUID ownerId = UUID.fromString("20000000-0000-0000-0000-000000000031");
    private final UUID otherId = UUID.fromString("20000000-0000-0000-0000-000000000032");

    @Test
    void cancel_pendingByOwner_returnsCancelled() {
      Resource resource = makeResource(UUID.randomUUID(), false);
      User owner = makeUser(ownerId, Role.MEMBER);
      Reservation reservation =
          makeReservation(
              reservationId,
              resource,
              owner,
              LocalDateTime.of(2025, 6, 10, 10, 0),
              LocalDateTime.of(2025, 6, 10, 12, 0),
              ReservationStatus.PENDING);
      when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(reservation));
      when(reservationRepository.save(any(Reservation.class)))
          .thenAnswer(inv -> inv.getArgument(0));

      ReservationResponse response = reservationService.cancel(reservationId, owner);

      assertThat(response.status()).isEqualTo("CANCELLED");
    }

    @Test
    void cancel_approvedByAdmin_returnsCancelled() {
      Resource resource = makeResource(UUID.randomUUID(), false);
      User owner = makeUser(ownerId, Role.MEMBER);
      User admin = makeUser(UUID.randomUUID(), Role.ADMIN);
      Reservation reservation =
          makeReservation(
              reservationId,
              resource,
              owner,
              LocalDateTime.of(2025, 6, 10, 10, 0),
              LocalDateTime.of(2025, 6, 10, 12, 0),
              ReservationStatus.APPROVED);
      when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(reservation));
      when(reservationRepository.save(any(Reservation.class)))
          .thenAnswer(inv -> inv.getArgument(0));

      ReservationResponse response = reservationService.cancel(reservationId, admin);

      assertThat(response.status()).isEqualTo("CANCELLED");
    }

    @Test
    void cancel_otherMemberAccess_throwsAccessDeniedException() {
      Resource resource = makeResource(UUID.randomUUID(), false);
      User owner = makeUser(ownerId, Role.MEMBER);
      User other = makeUser(otherId, Role.MEMBER);
      Reservation reservation =
          makeReservation(
              reservationId,
              resource,
              owner,
              LocalDateTime.of(2025, 6, 10, 10, 0),
              LocalDateTime.of(2025, 6, 10, 12, 0),
              ReservationStatus.PENDING);
      when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(reservation));

      assertThatThrownBy(() -> reservationService.cancel(reservationId, other))
          .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void cancel_rejectedReservation_throwsBusinessException() {
      Resource resource = makeResource(UUID.randomUUID(), false);
      User owner = makeUser(ownerId, Role.MEMBER);
      Reservation reservation =
          makeReservation(
              reservationId,
              resource,
              owner,
              LocalDateTime.of(2025, 6, 10, 10, 0),
              LocalDateTime.of(2025, 6, 10, 12, 0),
              ReservationStatus.REJECTED);
      when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(reservation));

      assertThatThrownBy(() -> reservationService.cancel(reservationId, owner))
          .isInstanceOf(BusinessException.class);
    }

    @Test
    void cancel_cancelledReservation_throwsBusinessException() {
      Resource resource = makeResource(UUID.randomUUID(), false);
      User owner = makeUser(ownerId, Role.MEMBER);
      Reservation reservation =
          makeReservation(
              reservationId,
              resource,
              owner,
              LocalDateTime.of(2025, 6, 10, 10, 0),
              LocalDateTime.of(2025, 6, 10, 12, 0),
              ReservationStatus.CANCELLED);
      when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(reservation));

      assertThatThrownBy(() -> reservationService.cancel(reservationId, owner))
          .isInstanceOf(BusinessException.class);
    }
  }
}
