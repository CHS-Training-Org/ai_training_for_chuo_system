# Business Logic Model（csv-export）

## 1. コンポーネント構成（新規）

| レイヤー | 名前 | 責務 |
|---|---|---|
| presentation | `ReportController` | `GET /api/reports/reservations/csv`。`@PreAuthorize("hasRole('ADMIN')")`。パラメータ受け取り、条件オブジェクトの生成（検証）、レスポンスヘッダ、`StreamingResponseBody` の返却 |
| application | `ReservationReportCriteria`（record） | 検証済みの絞り込み条件（`fromAt`・`toBefore`・`statuses`）。`of(from, to, statuses)` が検証と変換を担う |
| application | `ReservationReportService` | 条件に合う予約を 500 件ずつ読み、CSV を `OutputStream` に書き出す。ページごとに読み取り専用トランザクションを張る |
| application | `ReservationCsvFormatter` | 純粋なクラス。ヘッダ行・1 行分の整形・セルのエスケープ・インジェクション対策・日時とステータスの整形。HTTP と DB に依存しない |
| application | `ReservationCsvRow`（record） | CSV 1 行ぶんの値（7 項目）。LAZY 関連を持ち出さないための DTO |
| domain | `ReservationRepository`（既存に 1 メソッド追加） | `findForReport(fromAt, toBefore, statuses, pageable)`：`Slice<Reservation>`（`resource`・`requester` を JOIN FETCH） |
| frontend | `/admin/reports` ページ | ネイティブ GET フォーム（詳細は `frontend-components.md`） |
| frontend | Route Handler `api/reports/reservations/csv` | JWT を付けて BE を呼び、本文とヘッダを中継 |

4 レイヤーの依存方向は presentation → application → domain を守る。application は presentation に依存しない（`ReservationReportCriteria` は application 側に置く）。

## 2. 処理フロー

```mermaid
sequenceDiagram
    participant B as ブラウザ
    participant H as Route Handler
    participant C as ReportController
    participant S as ReservationReportService
    participant R as ReservationRepository
    B->>H: GET from to status
    H->>C: GET with Bearer JWT
    C->>C: 権限確認 ADMIN
    C->>C: Criteria.of で検証と変換
    C-->>H: 200 headers と StreamingResponseBody
    H-->>B: 本文を中継
    C->>S: writeCsv criteria out
    S->>S: BOM とヘッダ行を書く
    loop 500 件ずつ
        S->>R: findForReport 1 ページ 読み取り専用 Tx
        R-->>S: Slice
        S->>S: 行へ変換し書き出す
    end
```

注: `Criteria.of` の検証（400）は、レスポンスを返し始める前に Controller のスレッドで行う。書き出しは `StreamingResponseBody` の中（別スレッド）で行う。

## 3. 期間の変換（半開区間）

- `from`（任意）→ `fromAt = from.atStartOfDay()`。省略時は番兵値 `LocalDateTime.of(1970, 1, 1, 0, 0)`
- `to`（任意）→ `toBefore = to.plusDays(1).atStartOfDay()`（その日の終わりまで含める）。省略時は番兵値 `LocalDateTime.of(9999, 1, 1, 0, 0)`
- 条件は `fromAt <= r.startAt AND r.startAt < toBefore`
- 番兵値を使う理由: JPQL に `:param IS NULL OR ...` を書くと、PostgreSQL で型が決まらずエラーになることがある。常に具体的な値を渡せば、クエリは 1 本で済む。
- `from > to`（日付として）は 400。`from == to` は有効（その 1 日）

## 4. ステータス条件

- `status` 省略（または空）→ `{PENDING, APPROVED, REJECTED, CANCELLED}`（DRAFT を除く）
- 指定あり → 重複を除いた指定値のみ（明示した DRAFT は含める）
- 不正な enum 値 → Spring の変換エラー → 既存ハンドラが 400 `VALIDATION_ERROR`

## 5. ストリーミングとトランザクション（NFR-02 の解決）

- 方式: ページング（Q1=A・Q2=A）。1 ページ 500 件（定数 `PAGE_SIZE = 500`）。
- 各ページは `TransactionTemplate`（読み取り専用）の中で `findForReport` を呼び、**トランザクション内で** `Reservation` を `ReservationCsvRow` に変換する（LAZY 関連が必要な値の取り出しを終えてから、トランザクションを抜ける）。書き出し（I/O）はトランザクションの外で行う。
- 並び順は `startAt ASC, id ASC`。`Pageable` は `PageRequest.of(n, 500)`（ソートはクエリの ORDER BY に固定）。`Slice` を返し、件数の `count` クエリは発行しない。`hasNext()` で次ページの有無を判定する。
- 1 ページ書き終えるごとに `flush` する。
- 取得に使う JPQL: `SELECT r FROM Reservation r JOIN FETCH r.resource JOIN FETCH r.requester WHERE r.startAt >= :fromAt AND r.startAt < :toBefore AND r.status IN :statuses ORDER BY r.startAt ASC, r.id ASC`
- 注意（許容するリスク）: ページ間でトランザクションが分かれるため、出力中に予約が追加・削除されると、行の重複や欠落が起こりうる（スナップショットではない）。管理者向けの帳票であり許容する。

## 6. 書き出し中のエラー（Q3=A）

- DB 例外など: ログ（ERROR）に記録し、例外を再スローして接続を異常終了させる。
- クライアントの切断（`IOException`、`ClientAbortException`）: 通常の事象として DEBUG ログのみ。再スローはするが ERROR にはしない。

## 7. セキュリティ上の確認事項（設計リスク。Code Generation で検証する）

- `StreamingResponseBody` は Callable の非同期処理で完了し、Spring Security 6 は ASYNC ディスパッチにも認可を適用する。JWT のステートレス構成（`NullSecurityContextRepository`）では、ASYNC ディスパッチで認証情報が復元されず、書き出し後に AccessDenied が記録される事例がある。
- 対応: Code Generation で `MockMvc`（`asyncStarted` → `asyncDispatch`）と実機（開発専用ロールログイン）で確認する。問題があれば、`SecurityConfig` に ASYNC ディスパッチの扱いを追加する。または、設計をフォールバック（要件 Q8 の B、`ResponseEntity<byte[]>`）に切り替えるかを、再度ユーザーに確認する。
- ADMIN の認可は 200 を返す前（最初のディスパッチ）に `@PreAuthorize` で確定するため、非 ADMIN に CSV が漏れることはない。

## 8. Testable Properties（PBT-01）

| ID | 対象 | カテゴリ | 性質 |
|---|---|---|---|
| P-01 | `ReservationCsvFormatter` のセルのエスケープ | Round-trip | 任意の文字列 `x` について、RFC 4180 の読み戻し（テスト用パーサ）が、`sanitize(x)` を返す |
| P-02 | `sanitize`（インジェクション対策） | Invariant | 結果の先頭は `= + - @` のいずれでもない。`x` が先頭 `= + - @` でなければ `sanitize(x) == x`。先頭が `= + - @` なら `sanitize(x) == "'" + x` |
| P-03 | `sanitize` | Idempotence | `sanitize(sanitize(x)) == sanitize(x)` |
| P-04 | 全体の CSV | Invariant | `n` 行の入力で、読み戻した行数は `n + 1`（ヘッダ込み）で、どの行も列数は 7。出力の先頭は BOM（`EF BB BF`）がちょうど 1 回 |
| P-05 | 全体の CSV | Round-trip | 読み戻した各行は、入力の行（各セルを `sanitize` し、日時・ステータスを整形したもの）と一致する |
| P-06 | `ReservationReportCriteria.of` | Invariant | 任意の `from <= to` について、`fromAt < toBefore`。`startAt` が `from` の日付内なら範囲内、`to` の翌日 0:00 ちょうどなら範囲外 |

Partial のため必須は PBT-02（P-01・P-05）、PBT-03（P-02・P-04・P-06）、PBT-07（生成器）、PBT-08（シード）、PBT-09（jqwik）。P-03 は助言（任意）。
