# Frontend Components: recurring-reservation

## Component Hierarchy

```
ReservationNewPage（Server Component: reservations/new/page.tsx。変更なし）
  +-- ReservationForm（Client Component。変更）
        +-- リソース選択（既存）
        +-- 開始日時・終了日時（既存）
        +-- RecurrenceFields（Client Component。新規）
        |     +-- 繰り返しの種類（「繰り返さない」「毎週」「毎月」）
        |     +-- 繰り返し終了日（種類が「繰り返さない」以外のときだけ）
        +-- 利用目的・参加人数（既存）
        +-- エラーメッセージ（重複、上限の超過）
        +-- 「申請する」ボタン（既存）
```

## 入力スキーマ（`lib/schemas/reservation.ts`、変更）

- `recurrenceType`: `NONE` / `WEEKLY` / `MONTHLY`、デフォルトは `NONE`
- `recurrenceUntil`: 日付の文字列（`YYYY-MM-DD`）、任意
- 既存のフィールド（`resourceId`、`startAt`、`endAt`、`purpose`、`attendeesCount`）は、変更しない。
- `'use server'` ファイルから、Zod を export できないため、既存と同じく、スキーマは、このファイルに置く。
- 繰り返しに関する条件付きの検証（終了日の必須、開始日以降）は、`.refine` のクロージャが必要なため、既存の `endAt > startAt` の検証と同じく、`ReservationForm` 側で組み立てる。

## RecurrenceFields（新規）

- **Props（概念）**: フォームの制御オブジェクト（`react-hook-form` の `control`）。
- **状態**: 自前では持たない。親のフォームの状態を使う。
- **表示**
  - 繰り返しの種類: `Select`（「繰り返さない」「毎週」「毎月」）。デフォルトは「繰り返さない」。
  - 終了日: `Input type="date"`。種類が「繰り返さない」以外のときだけ表示する。
- **`data-testid`**: 繰り返しの種類の選択欄と、終了日の入力欄に、安定した値を付ける。

## ReservationForm（変更）

- `defaultValues` に、`recurrenceType: "NONE"` を追加する。
- **検証**（既存の `endAt > startAt` の検証に追加）
  - 種類が「繰り返さない」以外のとき、終了日は必須（未入力なら、終了日の欄にエラーを表示）。
  - 終了日は、開始日時の日付以降でなければならない（満たさないときは、終了日の欄にエラーを表示）。
- **送信**: `createReservationAction(values)` を呼ぶ。「繰り返さない」のときは、`recurrenceType` も `recurrenceUntil` も、リクエストに含めない（従来と同じ内容を送る）。
- **成功後**（Q7）
  - 応答が配列（繰り返し）のとき、予約一覧へ遷移し、「N 件の予約を作成しました」を表示する（N は配列の長さ）。
  - 応答が単一（繰り返さない）のとき、従来どおり、予約一覧へ遷移する。
- **エラー表示**
  - 戻り値が `{ ok: false }` のとき、エラー画面にせず、フォームにメッセージを表示する（予約は 1 件も作られていない）。
  - `RESERVATION_CONFLICT`（409）: 既存のメッセージを表示する。
  - `VALIDATION_ERROR`（422）: サーバーが返したメッセージを、そのままフォームに表示する（20 件の超過のメッセージを含む。終了日の不正など、そのほかの 422 も、同じ扱い）。
  - 想定外のエラーは、例外として伝わる（エラー画面）。

## Server Action（`server/actions/reservations.ts`、変更）

- `createReservationAction(input)`: 入力に、`recurrenceType` と `recurrenceUntil` を追加する。
- リクエストの本文: `recurrenceType` が `NONE` または未指定のときは、両方を含めない。それ以外のときは、`recurrenceType` と `recurrenceUntil` を含める。
- 戻り値: `CreateReservationOutcome`。成功は `{ ok: true, data }`（`data` は、単一または配列。Application Design の Q5）、想定内の業務エラーは `{ ok: false, code, message }`。
- **想定内の業務エラーは、例外ではなく値で返す**（動作確認の指摘による変更。2026-12-22）: 重複（409 `RESERVATION_CONFLICT`）と、件数の上限超過・設定の不正（422 `VALIDATION_ERROR`）。Server Action で投げた例外は、ブラウザ側で元の型（`ApiClientError`）のまま受け取れず、`instanceof` が偽になって、エラー画面になるため。想定外のエラー（認証切れ、サーバーエラーなど）は、従来どおり例外として投げる。

## 応答のスキーマ（`lib/types/api.ts`、変更）

- 既存の `ReservationResponseSchema` は、変更しない。
- 追加: 単一または配列を受け付ける union のスキーマ（名前は、Code Generation で決める。たとえば `CreateReservationResultSchema`）。

## API Integration Points

| 部品 | 呼び先 |
|---|---|
| `createReservationAction` | `POST /api/reservations`。繰り返しのときだけ、`recurrenceType` と `recurrenceUntil` を含める。応答は、単一または配列 |

## User Interaction Flows

1. 利用者が、予約申請フォームで、リソース、日時、目的を入力し、繰り返しの種類を選ぶ。
2. 「毎週」または「毎月」を選ぶと、終了日の入力欄が現れる。「繰り返さない」に戻すと、消える。
3. 終了日を入力して「申請する」を押す。
4. 成功すると、予約一覧に遷移し、繰り返しのときは、「N 件の予約を作成しました」が表示される。
5. 重複があるときは、既存のメッセージが表示される。20 件を超えるときは、「一括で登録できるのは 20 件までです。指定された終了日では 20 件を超えるため、登録できません。終了日を見直してください。」が表示される。いずれも、予約は 1 件も作られない。

## Code Generation での確認事項

- 「N 件の予約を作成しました」を表示する通知の仕組み（`sonner` の `Toaster` が、レイアウトに組み込まれているか）を確認する。組み込まれていなければ、組み込み方を、計画で決める。
- 応答のスキーマ（union）で、配列の要素の検証が、期待どおり動くことを、単体テストで確認する。
