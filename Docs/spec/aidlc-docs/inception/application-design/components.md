# Components

## 方針（AskUserQuestion の回答）
- 返し方: `ResponseEntity<byte[]>` で一括返却
- CSV 生成: 手書きの `CsvWriter`（依存追加なし）
- frontend: Route Handler で中継し、`<a href>` でダウンロード
- 「承認状態」列: 日本語ラベル

## backend
| コンポーネント | レイヤー | 責務 |
|---|---|---|
| `ReportController` | presentation | `GET /api/reports/reservations/csv`。`@PreAuthorize("hasRole('ADMIN')")` で ADMIN 限定。クエリ（from / to / status）を受け、CSV のバイト列と `Content-Type` / `Content-Disposition` を返す |
| `ReportService` | application | 条件で予約を取得し、行データを組み立て、`CsvWriter` で CSV 化し、BOM を付けたバイト列を返す。読み取り専用トランザクション |
| `CsvWriter` | application（純粋なユーティリティ） | RFC 4180 のエスケープと CSV インジェクション対策。業務を知らない |
| `ReservationRepository`（既存に追加） | domain | 期間とステータスで絞り、開始日時の昇順で返す JOIN FETCH クエリ |
| `ReservationStatusLabel`（新規 enum の拡張またはメソッド） | domain | ステータスの日本語ラベル |

## frontend
| コンポーネント | 責務 |
|---|---|
| `app/api/admin/reports/reservations/route.ts`（Route Handler） | ADMIN のトークンを付けて backend の CSV を取得し、バイト列と `Content-Disposition` をそのまま返す |
| `api-client.ts`（既存に追加） | バイナリ（`Response`）を取得するメソッド |
| `app/(authenticated)/admin/reservations/page.tsx` | 新規画面（Server Component）。ADMIN ガードは `admin/layout.tsx` |
| `ReservationCsvForm`（Client Component） | 期間・ステータスの入力と、`<a href>` のクエリ組み立て（「CSV ダウンロード」ボタン） |
| `nav-items.ts`（既存に追加） | ADMIN のメニューに「予約管理」を追加 |
