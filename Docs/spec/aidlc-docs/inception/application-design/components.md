# Components: 繰り返し予約

Application Design の回答（Q1: application 層、Q2: 静的メソッドだけのクラス、Q3: `createRecurring` の追加、Q4: オーバーロード、Q5: union、Q6: 別コンポーネント）に基づく。新規と変更の別を明記する。詳細な業務ルールは、Functional Design で決める。

## backend

### RecurrenceType（新規、domain）
- **Purpose**: 繰り返しの種類を表す列挙（`NONE` / `WEEKLY` / `MONTHLY`）
- **Responsibilities**: 種類の定義だけを持つ。`reservations.recurrence_type` に、文字列で保存される（`@Enumerated(STRING)`）
- **Interfaces**: 列挙の値

### RecurrenceScheduleGenerator（新規、application）
- **Purpose**: 繰り返しの種類と、最初の予約の日時、終了日から、生成する予約の時間帯の一覧を求める部品。他の処理から切り離して、単体で検証できる（NFR-06）
- **Responsibilities**: 日付の計算だけを行う。状態を持たず、データベースにも、他の部品にも依存しない。どの時間帯の予約を作るかを返すだけで、保存や重複判定は行わない
- **Interfaces**: 静的メソッド `generate(...)`（`component-methods.md`）。生成した 1 件の時間帯を表す値（`ReservationPeriod`、record）を返す

### Reservation（変更、domain）
- **Purpose**: 予約の Entity
- **Responsibilities**: 繰り返しの設定（`recurrenceType`、`recurrenceUntil`）を、フィールドとして追加で持つ
- **Interfaces**: 既存の `create(...)` は変更せず、作成直後に繰り返しの設定を付ける `withRecurrence(type, until)` を追加する（Q4 の決定は、オーバーロードだったが、Checkstyle の引数の数の警告を避けるため、実装の段階で変更した。2026-12-22）

### ReservationService（変更、application）
- **Purpose**: 予約のユースケース
- **Responsibilities**: 既存の `create`（1 件）はそのまま残し、繰り返しの一括作成を、新しい `createRecurring` が担う（Q3）。一括作成の流れ（ロック、日付の生成、重複判定、保存、承認ステップ）を取りまとめる
- **Interfaces**: `create`（変更なし）、`createRecurring`（新規）

### ReservationController（変更、presentation）
- **Purpose**: `POST /api/reservations` の受け口
- **Responsibilities**: リクエストの繰り返しの種類を見て、`create` か `createRecurring` に振り分ける。応答は、繰り返さないときは単一、繰り返しのときは配列（FR-09）
- **Interfaces**: `POST /api/reservations`（リクエストとレスポンスの契約は `api-spec.md`）

### CreateReservationRequest（変更、presentation の DTO）
- **Purpose**: 予約申請の入力
- **Responsibilities**: 任意の `recurrenceType` と `recurrenceUntil` を、追加で受け取る。未指定は、繰り返さない（`NONE`）として扱う
- **Interfaces**: record のフィールドの追加

### ReservationResponse（変更なし、presentation の DTO）
- **Purpose**: 予約 1 件の応答
- **Responsibilities**: 従来の形のまま（FR-09）。繰り返しのときは、これの配列を返す

### V002 マイグレーション（新規、DB）
- **Purpose**: `reservations` に、`recurrence_type` と `recurrence_until` を追加する
- **Responsibilities**: 既存のデータを `NONE`（終了日は null）にする。エンティティの名前・型・NULL 可否と一致させる（NFR-05）

## frontend

### RecurrenceFields（新規、Client Component）
- **Purpose**: 繰り返しの入力欄（繰り返しの種類の選択と、終了日の入力）を担う（Q6）
- **Responsibilities**: 「繰り返さない」のときは、終了日の入力欄を表示しない（FR-11）。フォームの状態は、親から受け取る
- **Interfaces**: Props（フォームの制御オブジェクト）

### ReservationForm（変更、Client Component）
- **Purpose**: 予約申請フォーム
- **Responsibilities**: `RecurrenceFields` を組み込む。送信時に、繰り返しの設定を、`createReservationAction` に渡す。繰り返しの入力の検証（終了日の必須と、開始日以降）を、フォームの検証に加える（FR-12）。重複と件数の上限のエラーメッセージを表示する（FR-13）

### 予約の入力スキーマ（変更、`lib/schemas/reservation.ts`）
- **Purpose**: 予約申請の入力の検証
- **Responsibilities**: `recurrenceType` と `recurrenceUntil` を追加する。`'use server'` ファイルから Zod を export できないため、既存と同じく、ここに置く

### createReservationAction（変更、Server Action）
- **Purpose**: 予約の申請を backend に送る
- **Responsibilities**: 繰り返しの設定を、リクエストに含める。成功の応答は、単一または配列のまま返す（Q5）。想定内の業務エラー（409、422）は、例外ではなく値（`{ ok: false, code, message }`）で返す（動作確認の指摘による変更）

### 応答のスキーマ（変更、`lib/types/api.ts`）
- **Purpose**: API の応答の検証
- **Responsibilities**: 単一または配列を受け付ける union のスキーマを、追加する（Q5）。既存の `ReservationResponseSchema` は、変更しない
