# Tech Stack Decisions: resource-keyword-search

## TD-01 バックエンドの PBT フレームワーク（PBT-09）

**決定**: jqwik 1.10.2 を、バックエンドのテスト依存として追加する。

```kotlin
testImplementation("net.jqwik:jqwik:1.10.2")
```

`PBT-09` が求める条件との対応
- 独自のジェネレーター：`@Provide` と `Arbitraries` で作れる。
- 失敗の自動縮小：検証で確認（下記）。
- シードによる再現：失敗時にシードが出力されることを確認（下記）。
- 既存のテストランナーとの統合：JUnit Platform のテストエンジンとして動き、`useJUnitPlatform()` のまま使える。

### 検証（互換性の確認）

jqwik 1.10.2 が前提とする JUnit Platform は 1.14.4（JUnit 5.14 系）である。一方、このバックエンドは Spring Boot 4.0.6 の BOM により JUnit 6.0.3 を使う。公式の対応表は確認できなかったため、実際に動かして確かめた。

- **方法**：リポジトリの外の作業用プロジェクト（`/tmp/claude-1000/s/049923935975/scratchpad/jqwik-check`）で、本体と同じ `org.springframework.boot` プラグイン 4.0.6、BOM、Java 25 の構成に、jqwik 1.10.2 と Jupiter のテストを置いて `./gradlew test` を実行した。
- **結果**
  - Jupiter のテストと jqwik の `@Property` が、両方とも実行され、成功した。
  - 解決された `junit-platform-engine` は 6.0.3。jqwik が要求した 1.14.4 は、Gradle が BOM の 6.0.3 に引き上げた。
  - 失敗するプロパティ（`i < 100`）で、縮小が 4 ステップ動作し、最小の例が報告された。
  - 失敗時に、シード値が出力された。
  - Java は OpenJDK 25.0.5.1。
- **確認できていないこと**
  - 実際のバックエンドのビルド（`@SpringBootTest` を含む既存のテストとの共存）では確認していない。Code Generation で、依存を追加したあとに既存のテストを全件実行して確かめる。
  - jqwik が JUnit 6 を公式にサポートしているかは、確認できていない。動作する組み合わせだが、公式の保証があるとは言えない。JUnit や Spring Boot を更新したときに、壊れる可能性がある。

### 検討して採用しなかった案
- **手書きの乱数ループ**：縮小とシードによる再現を満たせず、`PBT-08` に反するため。
- **フロントエンドの PBT（fast-check など）**：対象となる純粋関数がないため。

### 実装時に必要な付随作業
- jqwik は実行時に、プロジェクトのルート（`backend/`）に `.jqwik-database` を作る（失敗したサンプルを次回に優先して試すための記録）。リポジトリの `.gitignore` に載っていないため、`backend/.gitignore` に追加する。
- jqwik の依存のバージョンは、Spring Boot の BOM が管理しているか確認していない。明示的にバージョンを指定する。

## TD-02 検索条件の実装

**決定**: Spring Data JPA の `JpaSpecificationExecutor` と `Specification` を使う。新しい依存は不要（`spring-boot-starter-data-jpa` に含まれる）。

- Spring Data JPA 4.0 の `Specification` の API の細部は、未確認。Code Generation の計画の前に確認する。

## TD-03 フロントエンド

新しい依存は追加しない。既存の shadcn/ui の `Input`、`Label`、`Button` を使う。テストは既存の Vitest と MSW を使う。

## TD-04 データベースとテスト環境

変更なし。PostgreSQL（本番）と H2 の PostgreSQL モード（テスト）のまま。Flyway のマイグレーションは追加しない。

## NFR Design で決めること

- PBT のシード方針：固定シードか、ランダムのシードを失敗時に出力するか。毎回のシード出力（`PBT-08` は、固定か、毎回のログのいずれかを求める）。
- `jqwik.properties`（試行回数、報告の設定）の内容と置き場所。設定のキー名は、jqwik の公式ドキュメントで確認してから決める（ここでは確認していない）。
- ジェネレーターの置き場所（共通のテスト用ユーティリティ）。
