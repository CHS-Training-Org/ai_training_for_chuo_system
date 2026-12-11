# Tech Stack Decisions（csv-export）

| # | 決定 | 理由 |
|---|---|---|
| TS-1 | 返し方は `StreamingResponseBody`（要件 Q8=A）。`ResponseEntity<byte[]>` は使わない | 件数に依存しないメモリ使用量（NFR-P1）。リスクと確認方法は NFR-S5。確認で問題が出れば、`SecurityConfig` の調整か `byte[]` への切り替えをあらためて相談する |
| TS-2 | CSV は手書き（要件 Q9=A）。opencsv などは追加しない | 列が 7 つで、エスケープは数行。依存を増やさない |
| TS-3 | DB アクセスは JPQL（`@Query`）＋`Slice`、500 件ずつ、`TransactionTemplate`（読み取り専用） | `open-in-view=false` でも LAZY 関連で落ちない。`count` を発行しない |
| TS-4 | 認可は `@PreAuthorize("hasRole('ADMIN')")`（`@EnableMethodSecurity` は既存） | `ResourceController`・`UserController` と同じ流儀 |
| TS-5 | ダウンロード記録は SLF4J + 既存の `logstash-logback-encoder`。構造化引数（`StructuredArguments.kv`）で出す | 新しい依存なし。ADR-017（構造化ログ）に従う |
| TS-6 | FE はネイティブ GET フォーム＋Route Handler（Node ランタイム）。`fetch` の本文をそのままストリームで返す | JS 不要、ブラウザが直接保存できる（Q5=A） |
| TS-7 | **PBT フレームワーク: jqwik 1.10.2（PBT-09）** | 下記 |

## TS-7 jqwik の選定（PBT-09）

- **選定**: Java 向けで、JUnit 5/Platform 統合、独自の生成器（`@Provide`・`Arbitraries`）、自動縮小、シードによる再現を備える。PBT-09 の 4 要件をすべて満たす。
- **追加先**: `backend/build.gradle.kts` の `dependencies`
  ```kotlin
  testImplementation("net.jqwik:jqwik:1.10.2")
  ```
  （BOM では管理されない。バージョンを明示する。ほかのテスト依存と同様に `testImplementation`）
- **設定**: `backend/src/test/resources/jqwik.properties`
  ```properties
  jqwik.tries.default = 1000
  ```
  再生用データベースは既定の `.jqwik-database`（作業ディレクトリ）を使い、`.gitignore`（リポジトリ直下または `backend/`）に追加する。
- **JUnit との共存**: jqwik は独自のテストエンジン（`net.jqwik:jqwik-engine`）で、`useJUnitPlatform()` の下で JUnit Jupiter と並走する。既存の JUnit 5 テストは変えない。
- **未確認のリスク（Q1=A の方針）**: jqwik 1.10.2 は JUnit Platform 1.14.4（JUnit 5.14 系）に依存してビルドされている。このプロジェクトは Spring Boot 4.0 により JUnit 6.0.3（Platform 6.x）に解決される。互換性は実測でしか確かめられない。
  - Code Generation の**最初のステップ**で、`build.gradle.kts` に追加し、最小のプロパティテスト 1 本（例: 任意の `String` の `sanitize` が例外を投げない）を `./gradlew test --tests "*Pbt*"` で走らせて確かめる。
  - 動かない場合（エンジンが見つからない、`NoSuchMethodError` など）は、そこで作業を止め、代替案（jqwik の別バージョン、または他の方式）をユーザーに再度確認する。勝手に手書きのランダムテストへ切り替えない。
- **テスト用ユーティリティ**:
  - `RfcCsvParser`（`src/test/java/.../support/`）: RFC 4180 の読み戻し用のテスト専用パーサ。P-01・P-04・P-05 の検証に使う。
  - `ReservationCsvRowArbitraries`（同 `support/`）: 生成器を集約する（PBT-07）。`purpose`・`resourceName`・`requesterName` は、カンマ・`"`・`\r`・`\n`・先頭が `= + - @`・Unicode（日本語・絵文字）・空白のみ・長い文字列を含む。日時は妥当な範囲に制約する。`ReservationStatus` は 5 値すべて。

## 追加しないもの

- opencsv / Apache Commons CSV、キャッシュ、非同期ジョブ基盤、Flyway マイグレーション、Next.js の新しい npm 依存。

## ツール・ルールへの影響

- `./gradlew spotlessApply`・`checkstyleMain` を通す（jqwik の注釈を使う場合もテストコードは Spotless の対象）。
- `docs-next/docs/reference/claude-code/agent-config.md` の同期は、`.claude/` を変えないため不要。
- ADR: 新規の依存（jqwik）の追加は、ADR の追加までは要しない（テスト専用）。必要なら Build and Test でユーザーに確認する。
