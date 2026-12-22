# Build and Test Summary

実施日: 2026-12-22。対象ブランチ: `feature/CHS-TARIKI-MASATO/31-recurring-reservation`。

## Build Status
- **Build Tool**: Gradle wrapper（backend）、pnpm（frontend）
- **Build Status**: コンパイル・整形・静的検査・型チェックは成功。docs ビルドは未実行（下記）
- **Build Artifacts**: `backend/build/`（git 管理外）

| 確認 | コマンド | 結果 |
|---|---|---|
| backend コンパイル | `./gradlew compileJava compileTestJava` | 成功 |
| backend 整形 | `./gradlew spotlessCheck` | 成功 |
| backend 静的検査 | `./gradlew checkstyleMain` | 成功（警告 2 件。どちらも既存の `ReservationRepository` の `MethodName`。今回の変更で増えた `ParameterNumber` の警告は、`withRecurrence` への変更で解消。下記） |
| frontend 整形 | `pnpm format:check` | 成功 |
| frontend lint | `pnpm lint` | 成功（指摘なし） |
| frontend 型 | `npx tsc --noEmit` | 成功 |
| DB マイグレーション | `./gradlew bootRun`（`V002` を適用） | 成功（下記） |
| docs | `bash scripts/build-docs.sh` | 成功（リンク・アンカーの破損なし。`Generated static files in "build"`）。docs コンテナの不調（古い空のマウントを指していた）を、docs コンテナだけの再作成で解消したあとに実行した。配信ページ（`docs:8000`）にも、`recurrenceType` の仕様が反映されている |
| frontend ビルド | `pnpm build` | 実行していない（CI の `CI Frontend` で実行される） |

## Test Execution Summary

### Unit Tests
- **backend**（`./gradlew cleanTest test`）: 197 件、pass 197、failed 0、skipped 0
  - 本件で追加・変更: `RecurrenceScheduleGeneratorTest` 20 件（新規）、`ReservationTest` 7 件（新規。`withRecurrence` の規則）、`ReservationServiceTest` の `CreateRecurring` 16 件、`ReservationControllerTest` 34 件
- **frontend**（`pnpm test`）: 13 ファイル 119 件、pass 119、failed 0（画面確認の指摘による変更の後。下記）
  - 本件で追加・変更: `ReservationForm.test.tsx` 15 件（新規）、`reservations.test.ts` 22 件
- **処理を取り消したらテストが失敗するか**: frontend の新しいテストについて、6 通りの破壊で確認した（すべてで失敗し、元に戻すと pass）
- **Coverage**: 計測なし
- **Status**: Pass

### Integration Tests
- **自動（H2）**: `ReservationControllerTest` の 34 件が pass（上記に含む）
- **`V002` の PostgreSQL への適用**: 成功
  - Flyway: `Migrating schema "public" to version "002 - add reservation recurrence"` から `Successfully applied 1 migration`。`flyway_schema_history` に `002 ... success = t`
  - カラム: `recurrence_type character varying NOT NULL DEFAULT 'NONE'`、`recurrence_until date`（NULL 可）。`chk_reservations_recurrence_type`（`NONE` / `WEEKLY` / `MONTHLY`）が付いている
  - 既存データ: 予約 2 件は、`recurrence_type = NONE`、`recurrence_until` は NULL のまま（影響なし）
  - 整合: 起動時の `ddl-auto: validate` が通り、エンティティとスキーマが一致している
- **PostgreSQL に接続した API（手動、MEMBER の JWT で `POST /api/reservations`）**: 次のとおり、期待どおり
  - 繰り返しの設定なし: 201、単一のオブジェクト
  - 毎週（2027-03-08 から 3/29）: 201、配列 4 件（昇順）
  - 毎月（2027-01-31 から 4/30）: 201、配列 4 件（1/31、2/28、3/31、4/30）
  - 重複あり（2 件目が、作成済みの予約と重なる）: 409 `RESERVATION_CONFLICT`、重ならない予約も作られない（全件ロールバック）
  - 21 件: 422 `VALIDATION_ERROR`（メッセージは「一括で登録できるのは 20 件までです。…」）、予約は 1 件も作られない
  - 20 件ちょうど: 201、配列 20 件
  - 終了日なし、終了日が開始日より前: どちらも 422 `VALIDATION_ERROR`
  - 承認が必要なリソース（第1会議室）で毎週 3 件: 201、すべて `PENDING`、承認ステップは 3 件（予約 1 件ごと）
  - 保存された設定: すべての予約が `WEEKLY`、`recurrence_until = 2027-03-29`
  - 独立したキャンセル: 1 件目だけをキャンセルしても、残りは `APPROVED` のまま
  - 不明な種類（`DAILY`）: 400
  - 検証用のデータは、確認後に削除した（予約は元の 2 件）
- **画面（Scenario 4、ユーザーによる確認）**: 初回の確認で、**20 件を超える申請でエラー画面になる不具合が見つかった**（下記「画面確認で見つかった不具合」）。修正後の再確認で、次の 4 項目がすべて OK
  - 20 件を超える登録: メッセージが表示され、登録が行われない
  - 重複した予約: メッセージが表示され、登録が行われない
  - 20 件の予約: 上限ちょうどは、はじかれずに、正しく登録される
  - 複数登録後のキャンセル: 単一単位でキャンセルでき、キャンセル後も、ほかの予約に影響しない
- **Status**: 自動は Pass、PostgreSQL と API は Pass、画面は Pass（修正後の再確認）

### E2E Tests
- **既存の E2E への影響**: あり（修正済み）。`reservation-request.spec.ts` は、リソース選択欄を `getByRole("combobox")` で探していたが、繰り返しの選択欄が増え、フォームの `combobox` が 2 つになった（コンポーネントで確認）。Playwright の厳格モードで、2 つに一致して失敗する。`getByRole("combobox", { name: "リソース *" })` に直した（名前で絞ると 1 つに定まることを、コンポーネントで確認）
- **E2E の実行**: Playwright のブラウザが未インストール（システムパッケージの導入が必要なため、環境を変えずに、アクセシビリティ上の役割で確認した）。E2E は、CI では実行されない
- **計画との差**: 計画では、E2E の変更は対象外で、「影響の有無を確認する」としていた。影響があったため、1 行を修正した
- **Status**: 修正済み、E2E の実行は未実施

### Performance Tests
- **Status**: N/A。新しい性能要件はなく、一括作成は最大 20 件。重複判定は、`checkConflict` を時間帯ごとに呼ぶ（最大 20 回）設計

### Additional Tests
- **Contract Tests**: N/A（frontend は、単一と配列の両方を、union のスキーマで検証する）
- **Security Tests**: N/A（Security Baseline を適用しない。検索条件は、パラメータ化した問い合わせで渡している）

## 画面確認で見つかった不具合（修正済み）

- **内容**: 20 件を超える繰り返しを申請すると、メッセージが表示されず、エラー画面になった。想定は、メッセージを表示し、予約は作らず、エラー画面にしない。
- **原因**: Server Action で投げた例外は、ブラウザ側で元の型（`ApiClientError`）のまま受け取れない。フォームの `err instanceof ApiClientError` が偽になり、エラー画面になった。API（backend）は、422 と 409 を正しく返しており（PostgreSQL での API 確認で確認済み）、不具合は frontend の例外の受け方にあった。自動テストで検出できなかったのは、テストが、例外のクラスが保たれる前提（モック）だったため。
- **修正**: `createReservationAction` が、想定内の業務エラー（409、422）を、`{ ok: false, code, message }` の値で返す。フォームは、その値を見て、メッセージを表示する。想定外のエラーは、従来どおり、例外として投げる。
- **テスト**: 元の不具合を再現する変更（例外として投げる、失敗の値を無視する）で、テストが失敗することを確認した。
- **既存の重複（409）の表示**: 同じ原因で、動いていなかった可能性が高い。今回の修正で、あわせて直る。
- **未対応（範囲外）**: 予約の編集フォーム（`ReservationEditForm.tsx`）の重複（409）の処理も、同じ書き方をしている。

## 確認が必要な点

1. **Checkstyle の警告（解消済み）**: 繰り返しの設定を受け取る `Reservation.create(...)` が、引数 9 個で、`ParameterNumber` の警告が 1 件増えていた。ユーザーの判断で、`create(...)` の後に `withRecurrence(type, until)` を呼ぶ形に変更し、警告は既存の 2 件に戻った。Application Design の Q4（オーバーロード）の決定を、実装の段階で変更したため、設計成果物に反映した。変更後も、backend 190 件がすべて pass、PostgreSQL の API でも、設定が保存されることを確認した（毎週は `WEEKLY` と終了日、繰り返さない予約は `NONE` と NULL）。
2. **E2E の修正（上記）**: 計画外の 1 行の変更。不要であれば、差し戻せる。

## Overall Status
- **Build**: 成功（docs ビルドを除く）
- **All Tests**: Pass（backend 197 件、frontend 119 件）
- **Ready for Operations**: Yes

## Next Steps
- コミットと PR の作成（`/commit-push`、`/create-pr`。Operations は CI の品質ゲートで代替）
