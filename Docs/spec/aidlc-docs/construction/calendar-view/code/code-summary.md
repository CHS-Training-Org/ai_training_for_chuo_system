# Code Summary: calendar-view

リソース詳細画面（`/resources/{id}`）に、週・月の空き状況カレンダーを追加した。frontend のみの変更で、backend と依存は変更していない。

## 変更したファイル（Modified）

- `frontend/src/app/(authenticated)/resources/[id]/page.tsx`
  - `searchParams`（`view`、`date`）を解釈し、表示期間の空き照会を行ってカレンダーを配置する
  - 空き照会が失敗しても詳細は表示し、カレンダーの位置に取得失敗の文言を出す
  - 全体の幅を `max-w-2xl` から `max-w-5xl` に広げ、先頭コメントの古い記述を直した
  - 既存の空き状況リスト（当日〜7 日後）は変更せず、カレンダーの下に残した
- `frontend/src/app/(authenticated)/reservations/new/page.tsx`
  - `startAt` と `endAt` を `parseDateTimeLocal` で検証し、妥当な値だけを `ReservationForm` に渡す
- `frontend/src/app/(authenticated)/reservations/new/ReservationForm.tsx`
  - `defaultStartAt` と `defaultEndAt` を受け取り、`defaultValues` の初期値にする（未指定は従来どおり空文字）
- `docs-next/docs/spec/screen-spec.md`（Update Spec ステージで更新済み）

## 新規ファイル（Created）

- `frontend/src/lib/calendar.ts` - 日付計算の純粋関数
- `frontend/src/app/(authenticated)/resources/[id]/AvailabilityCalendar.tsx` - ツールバー、週表示、月表示（Server Component）

## テスト（Created）

- `frontend/tests/unit/lib/calendar.test.ts`（37 件）: 日曜始まりの週、月グリッド、期間、半開区間、過去と無効の判定、不正値の解釈、日本時間の「今」。UTC、日本、ニューヨークの 3 つのタイムゾーンで確認した
- `frontend/tests/unit/components/availability-calendar.test.tsx`（12 件）: 週表示の枠、ツールバーのリンク、月表示
- `frontend/tests/unit/app/resource-detail-page.test.tsx`（6 件）: クエリから決まる照会期間、不正値の既定値、照会失敗
- `frontend/tests/unit/app/reservation-new-page.test.tsx`（6 件）: 初期値の受け渡しと、フォームの入力欄の初期値

## 設計上の判断

- **クライアントコンポーネントを作らない。** 表示モード、基準日、期間移動、空き枠のクリックはすべて `Link`（URL のクエリ）で表す。クライアント状態がないので、Zustand も `useState` も使っていない。
- **日付は壁時計（タイムゾーンなし）で扱う。** API の `LocalDateTime` と `datetime-local` 入力に合わせた。「今」はサーバーのタイムゾーン（UTC）に依存しないよう、`nowInTokyo()` で日本時間の壁時計を取る。`toISOString()` は使っていない。
- **重なりは半開区間 `[開始, 終了)`。** バックエンドの `overlaps()` と同じ。1 時間枠の終端に隣接する予約は、その枠を占有しない。
- **外部のカレンダーライブラリを導入していない。**

## 既知の事項

- 既存の空き状況リストの期間計算は UTC のまま（今回の範囲外。`code-quality-assessment.md` の技術的負債）。
- 空き照会の失敗時の表示は、`screen-spec.md` に書いていない（`requirements.md` の NFR-05 にある）。
- ブラウザでの表示確認は、このステージでは行っていない（Build and Test で扱う）。

## 検証結果

- `pnpm test`: 16 ファイル、155 件が成功
- `pnpm lint`: 警告なし
- `pnpm format:check`: 指摘なし
- `pnpm exec tsc --noEmit`: エラーなし
