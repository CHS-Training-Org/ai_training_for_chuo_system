# Build Instructions（csv-export）

## Prerequisites
- **Build Tool**: Gradle wrapper（`backend/gradlew`、Gradle 9.5.1）/ pnpm（`frontend/`）
- **JDK**: 25（Gradle toolchain が解決する）。**Node.js**: プロジェクトの `.nvmrc` / devcontainer に従う
- **Dependencies（今回の追加）**: `net.jqwik:jqwik:1.10.2`（テスト専用。Maven Central から取得する）
- **Environment Variables**: ビルドとテストには不要（テストは H2 を使う）。アプリの実行時のみ `DB_URL` など（`backend/src/main/resources/application.yml`）と `frontend/.env.local`

## Build Steps

### 1. 依存関係の取得
```bash
cd frontend && pnpm install --frozen-lockfile
# backend は Gradle が自動で取得する
```

### 2. 環境設定（実行する場合のみ）
```bash
cp frontend/.env.local.example frontend/.env.local   # 初回のみ
bash scripts/provision-cognito.sh                    # 初回のみ。出力された ID を .env.local に記入
docker compose -f .devcontainer/docker-compose.yml up -d
```

### 3. ビルド
```bash
cd backend && ./gradlew clean build     # コンパイル + テスト + checkstyle + spotlessCheck
cd frontend && pnpm build               # Next.js の production ビルド
```
CI（`CI Backend` / `CI Frontend`）が実行するコマンドは次のとおり。
- backend: `./gradlew test` → `./gradlew spotlessCheck` → `./gradlew checkstyleMain`
- frontend: `pnpm lint` → `pnpm format:check` → `pnpm build` → `pnpm test`

### 4. ビルド成功の確認
- **backend**: `BUILD SUCCESSFUL`。成果物 `backend/build/libs/bookflow-0.0.1-SNAPSHOT.jar`（実行用）と `-plain.jar`
- **frontend**: `✓ Compiled successfully`。ルート一覧に `/admin/reports` と `/api/reports/reservations/csv`（どちらも `ƒ` = 動的）が出る
- **許容する警告**:
  - `checkstyleTest` の `[MethodName]` / `[NeedBraces]` / `[TypeName]`（テストの命名規約 ADR-018 による。既存テストにも出る）
  - `checkstyleMain` の `ReservationRepository` の `findByResource_Id...` 2 件（既存コード）
  - `HHH90000025`（H2Dialect の明示指定）、`SpringDoc /v3/api-docs endpoint is enabled`（既存）

## Troubleshooting

### jqwik が解決できない / テストが 0 件と表示される
- **原因**: `net.jqwik:jqwik` を取得できない（ネットワーク）、または JUnit Platform とのバージョン不整合
- **解決**: `./gradlew dependencies --configuration testRuntimeClasspath` で `net.jqwik:jqwik:1.10.2` と `org.junit.platform:junit-platform-engine:6.0.3` が解決されていることを確認する。本リポジトリでは jqwik 1.10.2 が JUnit 6.0.3 上で動作することを確認済み

### コンパイルエラー（`character literal contains more than one UTF-16 code unit`）
- **原因**: 絵文字などのサロゲートペアを `char` リテラルに書いた
- **解決**: `String` として扱う（`ReservationCsvRowArbitraries.surrogatePairs()` を参照）

### `spotlessCheck` が失敗する
- **解決**: `./gradlew spotlessApply` を実行して再確認する
