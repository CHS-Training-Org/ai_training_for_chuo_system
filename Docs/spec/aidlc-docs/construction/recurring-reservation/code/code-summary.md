# Code Summary: recurring-reservation

Functional Design（BR-01〜19）と Code Generation 計画（13 ステップ）に基づいて生成した、変更の一覧。ビルド・テストの実行結果は、Build and Test の成果物に記録する。

## 仕様（Spec-first）

- Modified: `docs-next/docs/spec/er-diagram.md` - `reservations` に `recurrence_type`、`recurrence_until` を追加。繰り返しの予約の保存の方針（同じ設定を各予約に保存、`series_id` なし）を注記
- Modified: `docs-next/static/diagrams/spec/er-diagram.drawio` - `reservations` のエンティティに 2 行を追加（接続線の位置が変わらないよう、テーブルの `y` を調整）
- Modified: `docs-next/docs/spec/api-spec.md` - `POST /api/reservations` に `recurrenceType`、`recurrenceUntil`、繰り返し予約の規則、応答の形（単一 / 配列）、エラー（422・409）を追記
- Modified: `docs-next/docs/spec/screen-spec.md` - `/reservations/new` に繰り返しの入力欄、バリデーション、成功後のメッセージ、エラー表示を追記

## DB

- Created: `backend/src/main/resources/db/migration/V002__add_reservation_recurrence.sql` - `recurrence_type`（`NOT NULL DEFAULT 'NONE'`、`CHECK`）と `recurrence_until`（`DATE`、NULL 可）を追加

## backend

- Created: `backend/src/main/java/com/example/bookflow/domain/RecurrenceType.java` - 繰り返しの種類（`NONE` / `WEEKLY` / `MONTHLY`）
- Modified: `backend/src/main/java/com/example/bookflow/domain/Reservation.java` - 繰り返しの設定のフィールドと getter を追加。作成直後に設定を付ける `withRecurrence(type, until)` を追加（既存の `create` は変更なし。当初は、引数 9 個の `create` のオーバーロードだったが、Checkstyle の `ParameterNumber` の警告が出るため、`withRecurrence` に変更した）。`recurrence_type` のカラムに `columnDefinition` で DEFAULT を設定（H2 でも、既存の INSERT が動く）
- Created: `backend/src/main/java/com/example/bookflow/application/RecurrenceScheduleGenerator.java` - 日付の生成（状態を持たない静的メソッド）。毎週、毎月（月末寄せ、毎回、最初の開始日を基準）、終了日の当日を含める、上限 20 件（21 件目に達した時点で打ち切り、422 `VALIDATION_ERROR`）
- Modified: `backend/src/main/java/com/example/bookflow/application/ReservationService.java` - `createRecurring` と `checkConflictAmong` を追加（既存の `create` は変更なし）
- Modified: `backend/src/main/java/com/example/bookflow/presentation/dto/CreateReservationRequest.java` - 任意の `recurrenceType`、`recurrenceUntil` を追加
- Modified: `backend/src/main/java/com/example/bookflow/presentation/ReservationController.java` - 繰り返しの種類で、`create` と `createRecurring` に振り分ける（戻り値は `Object`）

## frontend

- Modified: `frontend/src/lib/schemas/reservation.ts` - `RecurrenceTypeSchema`、`recurrenceType`、`recurrenceUntil` を追加
- Modified: `frontend/src/lib/types/api.ts` - 単一または配列を受け付ける `CreateReservationResultSchema` と、`createReservationAction` の戻り値の型 `CreateReservationOutcome` を追加（既存の `ReservationResponseSchema` は変更なし）
- Modified: `frontend/src/server/actions/reservations.ts` - `createReservationAction` が、繰り返しのときだけ設定を送り、成功のときは単一または配列を返す。想定内の業務エラー（409、422）は、例外ではなく `{ ok: false, code, message }` で返す（動作確認の指摘による変更。下記）
- Created: `frontend/src/app/(authenticated)/reservations/new/RecurrenceFields.tsx` - 繰り返しの種類と終了日の入力欄（「繰り返さない」のときは終了日を表示しない。`data-testid` 付き）
- Modified: `frontend/src/app/(authenticated)/reservations/new/ReservationForm.tsx` - `RecurrenceFields` の組み込み、検証（終了日の必須、開始日以降）、成功後のメッセージ（「N 件の予約を作成しました」）、エラー表示（`RESERVATION_CONFLICT`、`VALIDATION_ERROR`）

## テスト

- Created: `backend/src/test/java/com/example/bookflow/domain/ReservationTest.java` - `withRecurrence` の規則の単体テスト 7 件（`NONE` のとき終了日を消す、種類が null のとき `NONE`、毎週・毎月は保持、同じインスタンスを返す、ほかのフィールドを変えない。`withRecurrence` への変更で追加）
- Created: `backend/src/test/java/com/example/bookflow/application/RecurrenceScheduleGeneratorTest.java` - 毎週、毎月、月末寄せ（うるう年を含む）、終了日の境界、所要時間の維持、20 件ちょうどと 21 件、遠い未来の終了日、不正な引数
- Modified: `backend/src/test/java/com/example/bookflow/application/ReservationServiceTest.java` - 既存の `CreateReservationRequest` の呼び出し 6 か所に引数を追加。`createRecurring` のテストを追加（件数分の保存、設定の保存、月末寄せ、承認ステップ、既存予約との重複で保存なし、生成した時間帯どうしの重複、終了日の不正、上限、承認者不在）
- Modified: `backend/src/test/java/com/example/bookflow/presentation/ReservationControllerTest.java` - H2 の結合テストを追加（`NONE`、毎週の配列、設定の保存、月末寄せ、承認が必要なリソース、重複で 409 かつ 1 件も作られない、上限で 422、終了日の不正、不明な種類で 400、未認証、予約ごとの独立したキャンセル）
- Modified: `frontend/tests/unit/server/actions/reservations.test.ts` - 既存のテストの型を、union の戻り値に合わせて修正。繰り返しの送信内容、`NONE` のとき項目を送らない、422 と 409 のテストを追加
- Created: `frontend/tests/unit/reservations/ReservationForm.test.tsx` - フォームのコンポーネントテスト 15 件（入力欄の表示と非表示、検証、送信内容、成功後のメッセージ、エラー表示）

## 動作確認の指摘による変更（2026-12-22）

画面での動作確認で、20 件を超える申請をすると、エラー画面になることが分かった。想定は、「メッセージを表示し、予約は作らず、エラー画面にしない」。

- **原因**: Server Action で投げた例外は、ブラウザ側で元の型のまま受け取れない。フォームの `err instanceof ApiClientError` が偽になり、`throw err` に落ちて、エラー画面になった。既存の重複（409）のメッセージ表示も、同じ仕組みで、動いていなかった可能性が高い。
- **対応**: 想定内の業務エラー（409、422）は、例外ではなく値（`{ ok: false, code, message }`）で返し、フォームが、メッセージを表示する。想定外のエラーは、従来どおり例外として投げる。
- **変更したファイル**: `server/actions/reservations.ts`、`lib/types/api.ts`、`ReservationForm.tsx`、`reservations.test.ts`、`ReservationForm.test.tsx`。backend は変更なし（422 と 409 の応答は、API で確認済み）。
- **設計との関係**: Application Design の Q5（単一または配列を返す）は、成功の `data` として維持した。エラーの返し方だけを変更した。
- **同じ原因の別の箇所（未対応）**: 予約の編集フォーム（`ReservationEditForm.tsx`）の重複（409）の処理も、同じ書き方をしている。今回の課題の範囲外のため、変更していない。

## 確認済み（生成時）

- `./gradlew spotlessApply compileJava compileTestJava` が成功
- `pnpm format:check`、`pnpm lint`、`tsc --noEmit` が成功
- frontend の新しいテスト（`ReservationForm.test.tsx` 15 件、`reservations.test.ts` 20 件）が pass
- 「処理を取り消したらテストが失敗するか」を、6 通りの破壊で確認した（コンポーネントの組み込み、メッセージ、エラー分岐、2 つの検証、Server Action の送信内容。すべてで失敗し、元に戻すと pass）
- drawio の XML の構文（タグの対応と id の重複）を確認した
- 複製ファイル（`*_modified` など）は作っていない

## 未実施（Build and Test で実施）

- backend 全体のテストの実行（`./gradlew test`、`spotlessCheck`、`checkstyleMain`）
- frontend 全体のテストの実行（`pnpm test`）
- `V002` の PostgreSQL での実行確認（H2 のテストでは Flyway が無効のため、SQL が実行されない）
- `bash scripts/build-docs.sh`（docs コンテナが再起動を繰り返しているため、生成時は未実行）
- 既存の E2E（`reservation-request.spec.ts`）への影響の確認
- 画面での動作確認
