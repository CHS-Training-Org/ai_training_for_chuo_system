# Code Generation Plan: calendar-view

> この計画が Code Generation の唯一の真実の源。実装はこの順序のとおりに進め、完了した手順は直ちに `[x]` にする。

## Unit Context

- **Unit**: calendar-view（単一ユニット。frontend のみ）
- **Stories**: なし（User Stories はスキップ）。要件は `Docs/spec/aidlc-docs/inception/requirements/requirements.md` の FR-01〜FR-09、NFR-01〜NFR-08
- **仕様**: `docs-next/docs/spec/screen-spec.md`（`/resources/{id}`、`/reservations/new`。更新・承認済み）
- **Dependencies**: backend の `GET /api/resources/{id}/availability`（変更なし）
- **Database entities**: なし
- **Code Location**: ワークスペースルート直下の `frontend/`（`Docs/spec/aidlc-docs/` にコードは置かない）

## 設計方針

1. **クライアントコンポーネントを作らない。** 表示モード、基準日、期間移動、空き枠のクリックはすべて `next/link` のリンクで表し、Server Component だけで完結させる（Server Components 優先の規約、Zustand 不要）。
2. **日付計算は `frontend/src/lib/calendar.ts` の純粋関数に集める。** `now` は引数で受け取り、テストで固定できるようにする（NFR-06）。
3. **日付はタイムゾーンなしの壁時計（ローカル日時）として扱う。** API の `LocalDateTime` と `datetime-local` 入力が同じ扱いで、運用上は日本時間の壁時計である。
   - サーバー（Node）のタイムゾーンは UTC で設定もないため、「今」を `new Date()` のローカル時刻から取ると 9 時間ずれる。`nowInTokyo()` で Asia/Tokyo の壁時計を取り、過去の枠の判定と「今日」に使う。
   - 日付の演算は、`new Date(年, 月, 日, 時, 分)` のローカル部品で行う。`toISOString()` は使わない（NFR-03）。
   - 既存の「空き状況リスト」の期間計算（UTC）は、今回の範囲では変更しない。
4. **既存ファイルは、その場で変更する。** コピーは作らない。

## ファイル一覧

| 区分 | パス | 内容 |
|---|---|---|
| 新規 | `frontend/src/lib/calendar.ts` | 日付計算の純粋関数 |
| 新規 | `frontend/src/app/(authenticated)/resources/[id]/AvailabilityCalendar.tsx` | ツールバー、週表示、月表示（Server Component） |
| 変更 | `frontend/src/app/(authenticated)/resources/[id]/page.tsx` | `searchParams` の解釈、期間の空き照会、カレンダーの配置 |
| 変更 | `frontend/src/app/(authenticated)/reservations/new/page.tsx` | `startAt` と `endAt` の解釈、フォームへの受け渡し |
| 変更 | `frontend/src/app/(authenticated)/reservations/new/ReservationForm.tsx` | 開始日時と終了日時の初期値 |
| 新規 | `frontend/tests/unit/lib/calendar.test.ts` | 純粋関数のテスト |
| 新規 | `frontend/tests/unit/components/availability-calendar.test.tsx` | カレンダーの描画のテスト |
| 新規 | `frontend/tests/unit/app/resource-detail-page.test.tsx` | 詳細ページの条件の受け渡しのテスト |
| 新規 | `frontend/tests/unit/app/reservation-new-page.test.tsx` | 申請ページの初期値の受け渡しのテスト |
| 新規 | `Docs/spec/aidlc-docs/construction/calendar-view/code/code-summary.md` | 実装の要約 |

`backend/` は変更しない。依存の追加（`pnpm add`）もしない。

## Steps

### Business Logic Generation

- [x] **Step 1: 日付計算の純粋関数** — `frontend/src/lib/calendar.ts`（新規）
  - 型: `CalendarView`（`week` または `month`）
  - `nowInTokyo(now?: Date)`: Asia/Tokyo の壁時計を表す `Date` を返す
  - `parseCalendarParams(params, today)`: `view` と `date` を解釈する。不正または未指定なら、週表示と今日にする
  - `startOfWeek(date)`: 日曜日始まり。`addDays`、`addMonths`（月末は切り詰める）
  - `getWeekDays(date)`、`getMonthGrid(date)`: 7 日の配列、日曜始まりの週の配列
  - `getVisibleRange(view, date)`: `from` と `to`。週は日曜 0:00 から翌日曜 0:00、月はグリッド全体
  - `shiftDate(view, date, direction)`: 前へ、次へ
  - `formatDate`（`YYYY-MM-DD`）、`formatLocalDateTime`（`YYYY-MM-DDTHH:mm`）、`formatApiDateTime`（`YYYY-MM-DDTHH:mm:ss`）
  - `isSlotOccupied(slotStart, slots)`: 1 時間枠と予約を、半開区間 `[開始, 終了)` で判定する
  - `countSlotsOnDay(day, slots)`: その日に重なる予約の件数
  - `isSlotSelectable({ slotStart, now, isActive, slots })`: 過去、無効、予約済みのいずれでもなければ true
  - `buildReservationHref(resourceId, slotStart)`: `/reservations/new?resourceId=…&startAt=…&endAt=…`（終了は 1 時間後）
  - `parseDateTimeLocal(value)`: 予約申請ページで使う。`YYYY-MM-DDTHH:mm` として妥当なら値を返し、そうでなければ `undefined`

### Business Logic Unit Testing

- [x] **Step 2: 純粋関数のテスト** — `frontend/tests/unit/lib/calendar.test.ts`（新規）
  - 日曜始まりの週（日曜、土曜、月またぎ、年またぎ）
  - 月グリッド（1 日が日曜のとき、1 日が土曜のとき、2 月、12 月から 1 月）
  - `getVisibleRange` の `from` と `to`
  - 半開区間: 枠の終端に隣接する予約は占有しない。枠をまたぐ予約は占有する
  - 過去の枠、無効なリソース、予約済みの枠は選べない
  - `parseCalendarParams` と `parseDateTimeLocal` が不正値を弾く
  - `nowInTokyo` が UTC の時刻から日本時間の壁時計を返す（日付をまたぐ例を含む）
  - 実行: `cd frontend && pnpm test calendar`

### Business Logic Summary

- [x] **Step 3: 要約の下書き** — Step 1 と Step 2 で確定した関数を、`code-summary.md` に追記する準備（最終版は Step 11）

### Frontend Components Generation

- [x] **Step 4: カレンダーの描画** — `frontend/src/app/(authenticated)/resources/[id]/AvailabilityCalendar.tsx`（新規。Server Component）
  - props: `resourceId`、`isActive`、`view`、`date`、`slots`、`now`
  - ツールバー: 「前へ」「次へ」「今日」、「週」「月」の切替、表示期間の見出し。すべて `Link`（URL は `?view=…&date=…`）。現在の表示モードは強調する
  - 週表示: 日曜から土曜の 7 列と 0:00〜24:00 の行。予約済みは灰色で「予約済み」と表示。選べる空き枠は `Link`（`buildReservationHref`）。過去と無効は押せない見た目で、リンクにしない（`aria-disabled`）
  - 月表示: 日付グリッド。予約がある日は件数を表示。当月以外は薄く表示。セルはその日の週表示へのリンク
  - 既存の `ui` コンポーネント（`Button`、`Card`）と Tailwind を使う。`data-testid` を付ける（例：`availability-calendar-prev-button`、`availability-calendar-slot-2026-12-14T10`）
- [x] **Step 5: 詳細ページへの組み込み** — `frontend/src/app/(authenticated)/resources/[id]/page.tsx`（変更）
  - `searchParams`（`view`、`date`）を受け取り、`parseCalendarParams` で解釈する
  - `getVisibleRange` で `from` と `to` を決め、`getAvailabilityAction` で取得する。失敗してもリソース詳細は表示し、カレンダーの位置に取得失敗の文言を出す（NFR-05）
  - カレンダーを「予約ボタン」の下、既存の空き状況リストの上に置く。リストは今までどおり当日〜7 日後を表示する
  - 週表示の幅に合わせて、全体の `max-w-2xl` を広げる
  - ファイル先頭のコメントの古い記述（「カテゴリ 5 で実装予定」）を、実態に合わせて直す
- [x] **Step 6: 予約申請ページの初期値** — `frontend/src/app/(authenticated)/reservations/new/page.tsx`（変更）と `ReservationForm.tsx`（変更）
  - `page.tsx` で `startAt` と `endAt` を `parseDateTimeLocal` で検証し、妥当な値だけを `ReservationForm` に渡す
  - `ReservationForm` は `defaultStartAt`、`defaultEndAt` を受け取り、`defaultValues` に設定する（未指定なら今までどおり空文字）

### Frontend Components Unit Testing

- [x] **Step 7: カレンダーの描画のテスト** — `frontend/tests/unit/components/availability-calendar.test.tsx`（新規）
  - 週表示: 予約済みの枠に「予約済み」と表示され、リンクにならない。空き枠のリンクの `href` が正しい
  - 過去の枠と、無効なリソースの枠がリンクにならない
  - 月表示: 予約がある日に件数が出る。セルのリンクが、その日の週表示を指す
  - ツールバーのリンクの `href`（前へ、次へ、今日、週、月）
- [x] **Step 8: ページの条件の受け渡しのテスト** — `frontend/tests/unit/app/resource-detail-page.test.tsx`（新規）と `frontend/tests/unit/app/reservation-new-page.test.tsx`（新規）
  - 詳細ページ: `searchParams` から決まる `from` と `to` が `getAvailabilityAction` に渡る（週表示、月表示、不正なクエリの既定値）。空き照会が失敗してもページが返る
  - 申請ページ: 妥当な `startAt` と `endAt` が `ReservationForm` の props に渡り、不正な値は渡らない
  - 実行: `cd frontend && pnpm test resource-detail reservation-new`

### Frontend Components Summary

- [x] **Step 9: 全ユニットテストの実行** — `cd frontend && pnpm test`（既存のテストが壊れていないことを確認する。`pnpm build` は実行しない。動作中の `next dev` を壊すため）

### Documentation Generation

- [x] **Step 10: 仕様との突合** — 実装が `screen-spec.md` の `/resources/{id}` と `/reservations/new` の記述と一致しているかを確認し、ずれがあれば仕様と実装のどちらを直すかをあなたに確認する
- [x] **Step 11: コード要約** — `Docs/spec/aidlc-docs/construction/calendar-view/code/code-summary.md`（新規）に、変更したファイル（変更と新規を区別）、テスト、設計上の判断（クライアントコンポーネントなし、日本時間の壁時計）を書く

### 対象外のステージ

- Repository Layer、API Layer、Database Migration Scripts、Deployment Artifacts: backend とデータの変更がないため、この計画には含めない。

## Story Traceability

| 要件 | 手順 |
|---|---|
| FR-01、FR-02、FR-03、FR-08 | Step 1、4、5 |
| FR-04、FR-05 | Step 1、4 |
| FR-06 | Step 1、6 |
| FR-07 | Step 4 |
| FR-09 | Step 4 |
| NFR-03、NFR-04、NFR-06 | Step 1、2 |
| NFR-05 | Step 5 |

## Total

11 ステップ（新規ファイル 7、変更ファイル 3、文書 1）。受入条件 6 項目の検証は、Build and Test で行う。
