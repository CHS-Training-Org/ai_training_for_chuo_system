# Component Dependency

## Dependency Matrix
| 呼び出し元 | 呼び出し先 |
|---|---|
| ReportController | ReportService |
| ReportService | ReservationRepository、CsvWriter、ReservationStatusLabel |
| Route Handler | backend の `/api/reports/reservations/csv`（api-client 経由） |
| ReservationCsvForm | Route Handler（`<a href>`） |

## Communication Patterns
- ブラウザ -> Route Handler（同一オリジン、Cookie のセッション）-> backend（Bearer JWT）
- backend の 4 レイヤー: presentation -> application -> domain。`CsvWriter` は application 内で外部依存なし

## Data Flow
```
Browser --(GET /api/admin/reports/reservations?from&to&status)--> Route Handler
Route Handler --(Bearer JWT)--> ReportController (ADMIN only)
ReportController --> ReportService --> ReservationRepository --> DB
ReportService --> CsvWriter --> bytes(BOM + CSV)
bytes --> ReportController --> Route Handler --> Browser (download)
```

## 認可の二重化
- backend: `@PreAuthorize("hasRole('ADMIN')")`（実質の制御）
- frontend: `admin/layout.tsx` の 403 表示、Route Handler でも ADMIN 以外を backend の 403 のまま返す
