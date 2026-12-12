package com.example.bookflow.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.example.bookflow.application.exception.ValidationException;
import com.example.bookflow.domain.Reservation;
import com.example.bookflow.domain.ReservationRepository;
import com.example.bookflow.domain.ReservationStatus;
import com.example.bookflow.domain.Resource;
import com.example.bookflow.domain.ResourceCategory;
import com.example.bookflow.domain.Role;
import com.example.bookflow.domain.User;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

/**
 * {@link ReportService} 単体テスト（ADR-018 準拠・Mockito）。
 *
 * <p>期間・ステータスの絞り込みが実際にデータへ効くことは {@code ReportControllerTest}（H2）で確認する。ここでは CSV
 * の中身（列・書式・BOM・ファイル名・並び順の指定）と入力検証を確認する。
 */
@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

  @Mock private ReservationRepository reservationRepository;

  @InjectMocks private ReportService reportService;

  private static final String HEADER_LINE = "予約ID,リソース名,申請者名,開始日時,終了日時,目的,承認状態\r\n";

  // ---------------------------------------------------------------------------
  // テストヘルパー
  // ---------------------------------------------------------------------------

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

  private static Reservation makeReservation(
      UUID id,
      String resourceName,
      String requesterName,
      LocalDateTime start,
      LocalDateTime end,
      String purpose,
      ReservationStatus status) {
    try {
      Resource resource = new Resource() {};
      setField(resource, "id", UUID.randomUUID());
      setField(resource, "name", resourceName);
      setField(resource, "category", ResourceCategory.ROOM);
      User user = new User() {};
      setField(user, "id", UUID.randomUUID());
      setField(user, "name", requesterName);
      setField(user, "role", Role.MEMBER);
      Reservation rv = new Reservation() {};
      setField(rv, "id", id);
      setField(rv, "resource", resource);
      setField(rv, "requester", user);
      setField(rv, "startAt", start);
      setField(rv, "endAt", end);
      setField(rv, "purpose", purpose);
      setField(rv, "status", status);
      return rv;
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }

  private static String bodyWithoutBom(CsvFile file) {
    return new String(file.content(), 3, file.content().length - 3, StandardCharsets.UTF_8);
  }

  // ---------------------------------------------------------------------------
  // 出力内容
  // ---------------------------------------------------------------------------

  @Test
  void exportReservations_withReservation_outputsSevenColumnsWithJapaneseLabelAndFormattedDate()
      throws Exception {
    UUID id = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    Reservation rv =
        makeReservation(
            id,
            "会議室A",
            "山田 太郎",
            LocalDateTime.of(2026, 12, 15, 10, 0, 30),
            LocalDateTime.of(2026, 12, 15, 11, 30),
            "週次定例",
            ReservationStatus.APPROVED);
    when(reservationRepository.findAll(any(Specification.class), any(Sort.class)))
        .thenReturn(List.of(rv));

    CsvFile file = reportService.exportReservations(null, null, null);

    assertThat(bodyWithoutBom(file))
        .isEqualTo(
            HEADER_LINE + id + ",会議室A,山田 太郎,2026-12-15 10:00,2026-12-15 11:30,週次定例,承認済み\r\n");
  }

  @Test
  void exportReservations_noReservations_returnsHeaderOnly() {
    when(reservationRepository.findAll(any(Specification.class), any(Sort.class)))
        .thenReturn(List.of());

    CsvFile file = reportService.exportReservations(null, null, null);

    assertThat(bodyWithoutBom(file)).isEqualTo(HEADER_LINE);
  }

  @Test
  void exportReservations_always_startsWithUtf8Bom() {
    when(reservationRepository.findAll(any(Specification.class), any(Sort.class)))
        .thenReturn(List.of());

    CsvFile file = reportService.exportReservations(null, null, null);

    assertThat(file.content()[0]).isEqualTo((byte) 0xEF);
    assertThat(file.content()[1]).isEqualTo((byte) 0xBB);
    assertThat(file.content()[2]).isEqualTo((byte) 0xBF);
  }

  @Test
  void exportReservations_always_namesFileWithTodayDate() {
    when(reservationRepository.findAll(any(Specification.class), any(Sort.class)))
        .thenReturn(List.of());

    CsvFile file = reportService.exportReservations(null, null, null);

    assertThat(file.fileName()).matches("reservations_\\d{8}\\.csv");
  }

  @Test
  void exportReservations_purposeWithSpecialChars_isEscaped() {
    Reservation rv =
        makeReservation(
            UUID.randomUUID(),
            "会議室A",
            "山田 太郎",
            LocalDateTime.of(2026, 12, 15, 10, 0),
            LocalDateTime.of(2026, 12, 15, 11, 0),
            "=HYPERLINK(\"x\",\"y\")",
            ReservationStatus.PENDING);
    when(reservationRepository.findAll(any(Specification.class), any(Sort.class)))
        .thenReturn(List.of(rv));

    CsvFile file = reportService.exportReservations(null, null, null);

    assertThat(bodyWithoutBom(file)).contains(",\"'=HYPERLINK(\"\"x\"\",\"\"y\"\")\",承認待ち\r\n");
  }

  @Test
  void exportReservations_always_sortsByStartAtThenId() {
    when(reservationRepository.findAll(any(Specification.class), any(Sort.class)))
        .thenReturn(List.of());

    reportService.exportReservations(null, null, List.of(ReservationStatus.APPROVED));

    ArgumentCaptor<Sort> sort = ArgumentCaptor.forClass(Sort.class);
    verify(reservationRepository).findAll(any(Specification.class), sort.capture());
    assertThat(sort.getValue()).isEqualTo(Sort.by(Sort.Order.asc("startAt"), Sort.Order.asc("id")));
  }

  // ---------------------------------------------------------------------------
  // 入力検証
  // ---------------------------------------------------------------------------

  @Test
  void exportReservations_fromAfterTo_throwsValidationException() {
    assertThatThrownBy(
            () ->
                reportService.exportReservations(
                    LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 1), null))
        .isInstanceOf(ValidationException.class);

    verifyNoInteractions(reservationRepository);
  }

  @Test
  void exportReservations_fromEqualsTo_isAccepted() {
    when(reservationRepository.findAll(any(Specification.class), any(Sort.class)))
        .thenReturn(List.of());

    reportService.exportReservations(LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 15), null);

    verify(reservationRepository).findAll(any(Specification.class), any(Sort.class));
  }

  @Test
  void exportReservations_onlyFrom_isAccepted() {
    when(reservationRepository.findAll(any(Specification.class), any(Sort.class)))
        .thenReturn(List.of());

    reportService.exportReservations(LocalDate.of(2026, 12, 15), null, List.of());

    verify(reservationRepository).findAll(any(Specification.class), any(Sort.class));
    verify(reservationRepository, never()).findAll();
  }
}
