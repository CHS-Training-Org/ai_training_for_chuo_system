# Build and Test Summary

実施日: 2026-12-16。対象ブランチ: `feature/CHS-TARIKI-MASATO/23-resource-list-filter-aidlc`。

## Build Status
- **Build Tool**: Gradle wrapper（backend）、pnpm（frontend）
- **Build Status**: コンパイル・整形・静的検査・型チェックは成功。docs ビルドは未実行（下記）
- **Build Artifacts**: `backend/build/`（git 管理外）

| 確認 | コマンド | 結果 |
|---|---|---|
| backend コンパイル | `./gradlew compileJava compileTestJava` | 成功 |
| backend 整形 | `./gradlew spotlessCheck` | 成功 |
| backend 静的検査 | `./gradlew checkstyleMain` | 成功（既存の `ReservationRepository` の警告 2 件のみ） |
| frontend 整形 | `pnpm format:check` | 成功 |
| frontend lint | `pnpm lint` | 成功（指摘なし） |
| frontend 型 | `npx tsc --noEmit` | 成功 |
| docs | `bash scripts/build-docs.sh` | **未実行**: docs コンテナが `npm ci`（`EUSAGE`）で再起動を繰り返しており、スクリプトが「container is restarting」で失敗する。今回の変更は仕様 2 ファイルの記述追加のみで、リンクとアンカーの追加はない |
| frontend ビルド | `pnpm build` | 実行していない（CI の `CI Frontend` で実行される） |

## Test Execution Summary

### Unit Tests
- **backend**（`./gradlew cleanTest test`）: 139 件、pass 139、failed 0、skipped 0
  - 本件で追加・変更: `ResourceServiceTest` の一覧（`List_`）9 件、`ResourceControllerTest` 32 件
- **frontend**（`pnpm test`）: 12 ファイル 95 件、pass 95、failed 0
- **Coverage**: 計測なし
- **Status**: Pass

### Integration Tests
- **自動（H2）**: `ResourceControllerTest` の 32 件が pass（上記に含む）
- **手動（PostgreSQL と起動中の API）**: 次の入力で、期待どおりの結果を確認した（MEMBER の JWT で `GET /api/resources`）
  - 未指定: 5 件（全件）
  - `会議`: 第1会議室のみ
  - `プロジェクター`: 第1会議室（説明）とプロジェクターA（名称）の 2 件
  - `4k` と `4K`: どちらもプロジェクターA（説明の「4K」。大文字・小文字を区別しない）
  - 空文字: 5 件（未指定と同じ）
  - 半角空白 1 文字: プロジェクターAのみ（説明に空白を含むため。空白を含む名称・説明だけがヒット）
  - `%`: `%%%%` という名称のリソースのみ（全件にならない。リテラル扱い）
  - `_`: 0 件（リテラル扱い）
  - `\`: 0 件、エラーなし。`会議\`: 0 件、エラーなし
  - `会議` と `category=EQUIPMENT`: 0 件、`ROOM`: 第1会議室（AND 条件）
  - `4k` と期間指定: プロジェクターA（期間と併用できる）
  - ADMIN で `マイ`: マイカー
- **画面（Scenario 3）**: 未実施（ユーザーによる確認が必要）
- **Status**: 自動は Pass、手動 API は Pass、画面は未確認

### Performance Tests
- **Status**: N/A。新しい性能要件はなく、キーワードの絞り込みは DB 側の条件で行う（NFR-02）。計画で NFR 系のステージをスキップしている

### Additional Tests
- **Contract Tests**: N/A（単一サービスで、後方互換の任意パラメータの追加）
- **Security Tests**: N/A（Security Baseline を適用しない。検索語はパラメータ化した問い合わせで渡しており、SQL 文字列に連結しない）
- **E2E Tests**: N/A（既存の E2E は 1 spec で CI 対象外。追加は計画の対象外）

## Overall Status
- **Build**: 成功（docs ビルドを除く）
- **All Tests**: Pass（139 件と 95 件）
- **Ready for Operations**: Yes。ただし、docs ビルドの実行と、画面での確認が残っている

## Next Steps
- docs コンテナが復帰したら `bash scripts/build-docs.sh` を実行する
- 画面での動作確認（ユーザー）
- PR の作成（`/create-pr`。Operations は CI の品質ゲートで代替）
