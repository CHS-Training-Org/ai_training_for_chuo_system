# Component Methods

業務ルールの詳細は Functional Design で定める。

## backend
```java
// ReportController
ResponseEntity<byte[]> reservationsCsv(
    LocalDate from, LocalDate to, List<ReservationStatus> status);   // 全て任意

// ReportService
CsvFile exportReservations(LocalDate from, LocalDate to, Collection<ReservationStatus> statuses);
// CsvFile = record(String fileName, byte[] content)

// CsvWriter
static String write(List<String> header, List<List<String>> rows);   // 改行は CRLF
static String escape(String value);                                   // RFC 4180 + 先頭の = + - @ 対策

// ReservationRepository（追加）
List<Reservation> findForReport(LocalDateTime fromAt, LocalDateTime toAt, Collection<ReservationStatus> statuses);
```

## frontend
```ts
// Route Handler
export async function GET(request: Request): Promise<Response>;  // クエリをそのまま backend に渡す

// api-client（追加）
getRaw(path: string, params?: Record<string, string | string[]>): Promise<Response>;
```
