# Code Generation Plan: recurring-reservation

この計画が、Code Generation の唯一の根拠である。承認後は、ここに書かれた順序とファイルのとおりに実装する。ブラウンフィールドなので、既存ファイルは直接修正し、コピーを作らない。

## Unit Context

- **作業単位**: 繰り返し予約（課題シート `docs-next/docs/spec/enhancements/intermediate/recurring-reservation.md`、Issue #31）
- **ワークスペースのルート**: `/workspace`（アプリのコードは、既存の構成に置く。`Docs/spec/aidlc-docs/` には置かない）
- **入力**: 要件定義書（FR-01〜15、NFR-01〜08、前提 1〜6）、Application Design、Functional Design（BR-01〜19、`V002` の SQL、フォームの構成）
- **ユーザーストーリー**: なし（スキップ）。トレーサビリティは FR と BR で取る
- **依存**: 他の作業単位なし。frontend は、backend の `POST /api/reservations`（応答の形を含む）に依存する
- **データベース**: `reservations` に 2 カラムを追加する（Flyway `V002`）
- **サービス境界**: `POST /api/reservations` の任意パラメータの追加と、繰り返しのときの応答の形（配列）の追加

## 生成ステップ

テストコードは、このステージで作成する。実行（ビルド、全テスト、`V002` の PostgreSQL での確認）は、次の Build and Test で行う。各ステップの終了時に、コンパイルと整形のみ確認する。

### Part A: 仕様（Spec-first。実装より先）

- [x] **Step 1: 仕様の更新（`/update-spec`）** - 完了（`er-diagram.md`、`er-diagram.drawio`、`api-spec.md`、`screen-spec.md` と `last_updated`。drawio の XML の構文は検証済み）。`scripts/build-docs.sh` は docs コンテナが再起動中のため未実行。Build and Test で実行する
  - 変更: `docs-next/docs/spec/er-diagram.md` §`reservations`。`recurrence_type`（`VARCHAR(20)`、NOT NULL、DEFAULT `NONE`、CHECK）と `recurrence_until`（`DATE`、NULL 可）を、表に追加する。「重複予約防止」の注記は、変更しない。繰り返しの設定は、予約ごとに保存し、同じ繰り返しの予約を、グループとして識別する仕組みは持たないことを、注記する
  - 変更: `docs-next/static/diagrams/spec/er-diagram.drawio`（`reservations` のエンティティに、2 カラムを追記する。draw.io の XML を、既存の書式に合わせて編集する）
  - 変更: `docs-next/docs/spec/api-spec.md` §`POST /api/reservations`。リクエストフィールドに `recurrenceType` と `recurrenceUntil` を追加する。繰り返しのときの応答（配列、開始日時の昇順、`201 Created`）と、繰り返さないときの応答（従来どおり単一）を、書き分ける。エラー（20 件の超過、終了日の不正は 422 `VALIDATION_ERROR`、重複は 409 `RESERVATION_CONFLICT`）を追記する。20 件の上限と、終了日の当日を含めること、毎月の月末寄せと基準を、補足に書く
  - 変更: `docs-next/docs/spec/screen-spec.md` §`/reservations/new`。繰り返しの入力欄（種類と終了日）、「繰り返さない」のときは終了日を表示しないこと、バリデーション（終了日の必須と、開始日以降）、成功後のメッセージ（「N 件の予約を作成しました」）、エラー表示を追記する
  - 変更: 上記 3 つの md の `last_updated`
  - 確認: `bash scripts/build-docs.sh`（docs コンテナが動いていれば実行。動いていなければ、Build and Test に回す）
  - 対応: FR-14、BR-01〜BR-19

### Part B: DB と backend

- [x] **Step 2: マイグレーションの生成**
  - 新規: `backend/src/main/resources/db/migration/V002__add_reservation_recurrence.sql`（`domain-entities.md` の SQL。ヘッダーコメントは V001 と同じ形式）
  - 対応: FR-01
- [x] **Step 3: domain 層の生成**
  - 新規: `backend/src/main/java/com/example/bookflow/domain/RecurrenceType.java`（`NONE` / `WEEKLY` / `MONTHLY`）
  - 変更: `backend/src/main/java/com/example/bookflow/domain/Reservation.java`（`recurrenceType`、`recurrenceUntil` のフィールドと getter を追加。`recurrenceType` のカラムに `columnDefinition = "VARCHAR(20) NOT NULL DEFAULT 'NONE'"`。既存の `create(...)` は残し、繰り返しの設定を受け取る `create(...)` を、オーバーロードで追加する。既存の `create` は、`NONE` と null で、新しいほうを呼ぶ）
  - 対応: FR-01、FR-06、BR-14
- [x] **Step 4: 日付の生成の部品**
  - 新規: `backend/src/main/java/com/example/bookflow/application/RecurrenceScheduleGenerator.java`（状態を持たない final クラス。静的メソッド `generate(type, startAt, endAt, until)`。`ReservationPeriod` record を持つ。毎週は `plusWeeks(k)`、毎月は `plusMonths(k)`、終了日の当日を含める、上限 20 件を超えたら、21 件目に達した時点で打ち切り、`BusinessException`（`ErrorCode.VALIDATION_ERROR`、メッセージは Functional Design の文言）を投げる）
  - 対応: FR-03、FR-04、FR-05、BR-02〜BR-06
- [x] **Step 5: API の入力と Service の生成**
  - 変更: `backend/src/main/java/com/example/bookflow/presentation/dto/CreateReservationRequest.java`（任意の `recurrenceType`（`RecurrenceType`）と `recurrenceUntil`（`LocalDate`）を追加）
  - 変更: `backend/src/main/java/com/example/bookflow/application/ReservationService.java`（`createRecurring(CreateReservationRequest, User)` を追加。順序は `business-logic-model.md` のとおり: リソースのロック、日時の検証、繰り返しの設定の検証（終了日の必須と下限）、時間帯の生成、生成した時間帯どうしの重複判定、時間帯ごとの `checkConflict`、ステータスの決定、保存、承認ステップ、リストを返す。既存の `create` は、変更しない）
  - 対応: FR-02、FR-06〜FR-08、FR-12、BR-07〜BR-13
- [x] **Step 6: API 層の生成**
  - 変更: `backend/src/main/java/com/example/bookflow/presentation/ReservationController.java`（`recurrenceType` が未指定または `NONE` なら `create`、それ以外は `createRecurring` に振り分ける。戻り値は `Object`、`@ResponseStatus(CREATED)` のまま。Javadoc を更新する）
  - 対応: FR-09、FR-10、BR-01、BR-15、BR-16
- [x] **Step 7: backend のテスト（作成）**
  - 新規: `backend/src/test/java/com/example/bookflow/application/RecurrenceScheduleGeneratorTest.java`（毎週、毎月、終了日の当日を含める、月末寄せと基準（1 月 31 日から 2 月 28 日、3 月 31 日、4 月 30 日）、うるう年、所要時間の維持、終了日が開始日と同じ日で 1 件、20 件ちょうどは許す、21 件で例外、終了日が遠い未来でも打ち切る）
  - 変更: `backend/src/test/java/com/example/bookflow/application/ReservationServiceTest.java`（`createRecurring`: 件数分を保存する、承認が必要なら 1 件ごとに承認ステップを作る、既存予約との重複で例外を投げ、保存が 1 件も行われない、生成した時間帯どうしの重複で例外、終了日が未指定または開始日より前で例外、上限超過で例外、承認者不在で例外。既存の `create` のテストは、変更しない）
  - 変更: `backend/src/test/java/com/example/bookflow/presentation/ReservationControllerTest.java`（H2 の結合テスト。繰り返さないときは単一のオブジェクト、毎週は配列で `recurrenceType` と日時を確認、繰り返しの設定が各予約に保存されること、既存予約との重複で 409 かつ 1 件も作られない、20 件の超過で 422 かつ 1 件も作られない、`NONE` で `recurrenceUntil` が指定されても 1 件だけ作られる、未認証は 401）
  - 対応: FR-15、BR-02〜BR-16
- [x] **Step 8: backend の整形とコンパイル確認**
  - `./gradlew spotlessApply compileJava compileTestJava`（実行のみ。テストの実行は Build and Test）

### Part C: frontend

- [x] **Step 9: スキーマ・応答の型・Server Action の生成**
  - 変更: `frontend/src/lib/schemas/reservation.ts`（`recurrenceType`（`NONE` / `WEEKLY` / `MONTHLY`、デフォルト `NONE`）、`recurrenceUntil`（任意の日付文字列）を追加）
  - 変更: `frontend/src/lib/types/api.ts`（単一または配列を受け付ける union のスキーマを追加。既存の `ReservationResponseSchema` は変更しない）
  - 変更: `frontend/src/server/actions/reservations.ts`（`createReservationAction`: `NONE` または未指定のときは、`recurrenceType` と `recurrenceUntil` を、リクエストに含めない。戻り値は、単一または配列）
  - 対応: FR-02、FR-09、NFR-01
- [x] **Step 10: フロントエンドコンポーネントの生成**
  - 新規: `frontend/src/app/(authenticated)/reservations/new/RecurrenceFields.tsx`（繰り返しの種類の選択と、終了日の入力。「繰り返さない」のときは、終了日を表示しない。`data-testid` を付ける）
  - 変更: `frontend/src/app/(authenticated)/reservations/new/ReservationForm.tsx`（`RecurrenceFields` の組み込み、`defaultValues` に `recurrenceType: "NONE"`、検証（繰り返しのときは終了日が必須で、開始日以降）、成功後（繰り返しは `toast.success("N 件の予約を作成しました")` と一覧へ遷移、単一は従来どおり）、エラー表示（`RESERVATION_CONFLICT` は既存のメッセージ、`VALIDATION_ERROR` はサーバーのメッセージ））
  - 備考: `sonner` の `Toaster` は、ルートの `layout.tsx` に組み込み済み
  - 対応: FR-11〜FR-13、BR-17〜BR-19
- [x] **Step 11: frontend のテスト（作成）**
  - 変更: `frontend/tests/unit/server/actions/reservations.test.ts`（繰り返しのとき `recurrenceType` と `recurrenceUntil` が送られる、`NONE` のとき含まれない、配列の応答を受け取れる、単一の応答を受け取れる）
  - 新規: `frontend/tests/unit/reservations/ReservationForm.test.tsx`（コンポーネントテスト。「繰り返さない」のとき終了日が表示されない、「毎週」で表示される、繰り返しで終了日が未入力ならエラー、終了日が開始日より前ならエラー、繰り返しの送信で `createReservationAction` に設定が渡る、「繰り返さない」の送信で設定が渡らない、配列の応答で「N 件の予約を作成しました」を表示、`RESERVATION_CONFLICT` と `VALIDATION_ERROR` のメッセージ表示）
  - 備考: `next/navigation`、`createReservationAction`、`sonner` はモックする（既存の `ResourceFilterForm.test.tsx` と同じ方針）
  - 対応: FR-11〜FR-13、NFR-07
- [x] **Step 12: frontend の整形・lint 確認**
  - `pnpm format`、`pnpm lint`、`npx tsc --noEmit`（実行のみ。単体テストの実行は Build and Test）

### Part D: ドキュメント

- [x] **Step 13: コード生成の要約の作成**
  - 新規: `Docs/spec/aidlc-docs/construction/recurring-reservation/code/code-summary.md`（変更したファイル、新規ファイル、テストの一覧。markdown のみ）

## 対象外（この計画で作らないもの）

- `V002` の PostgreSQL での実行確認（Build and Test で実施）
- E2E テストの追加と変更（既存の `reservation-request.spec.ts` は、「繰り返さない」の従来の動作で、影響を受けないはず。Build and Test で、影響の有無を確認する）
- `series_id` や別テーブル、一括変更・一括キャンセル・一括承認（要件の対象外）
- `requirements.md` の更新（要件の決定 Q1）

## ステップの合計

13 ステップ。仕様 1、DB と backend 7、frontend 4、ドキュメント 1。

## 品質確認（Build and Test で実施）

`./gradlew test`、`spotlessCheck`、`checkstyleMain`、`pnpm test`、`pnpm lint`、`pnpm format:check`、`V002` の PostgreSQL での実行確認、課題シートの受入条件の確認
