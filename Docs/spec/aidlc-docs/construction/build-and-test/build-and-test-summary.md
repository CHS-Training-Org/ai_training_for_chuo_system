# Build and Test Summary（csv-export）

実施日: 2026-12-11。数値はすべてこの環境での実測。

## Build Status
- **backend**: `./gradlew clean build` 成功（約 36 秒）。`bookflow-0.0.1-SNAPSHOT.jar` を生成
- **frontend**: `pnpm build` 成功（約 45 秒）。ルート一覧に `/admin/reports` と `/api/reports/reservations/csv` が出る
- **CI 相当**: backend の `test` / `spotlessCheck` / `checkstyleMain`、frontend の `lint` / `format:check` / `build` / `test` を、すべてローカルで実行して成功

## Test Execution Summary

### Unit Tests
- **backend**: 27 スイート 202 件、失敗 0、スキップ 0（うち本課題の新規 47 件。PBT の 5 プロパティは各 1000 試行）
- **frontend**: 13 ファイル 103 件、失敗 0（うち本課題の新規 14 件 + nav-items 更新）
- **カバレッジ**: 計測なし（未導入）
- **Status**: Pass

### Integration Tests
- **自動（Tomcat 実 HTTP、MockMvc + H2、MSW）**: 手順書の表のとおり。すべて Pass
- **手動に準じた確認（実 PostgreSQL・実 JWT。BE=8081、FE=3100 に今回のビルドを起動し、`curl` で実施）**

| 確認 | 結果 |
|---|---|
| BE 直: ADMIN 全件 | 200、BOM（`ef bb bf`）、`text/csv;charset=UTF-8`、`Content-Disposition`、`Cache-Control: no-store` |
| BE 直: 期間（2026-06）、`status=APPROVED`、0 件（2040 年） | 絞り込みどおり。0 件はヘッダ行のみ |
| BE 直: MEMBER / `from > to` / 不正な `status` | 403 / 400 / 400 |
| 画面: ADMIN の `/admin/reports` | 200。GET フォーム（`action=/api/reports/reservations/csv`）、`from`・`to`、`status` ×4、「CSV ダウンロード」、サイドナビに「帳票出力」 |
| BFF: ADMIN（`from=&to=&status=APPROVED&status=PENDING`） | 200、BOM とヘッダが通り、空の `from`・`to` は捨てられ、2 ステータスで絞り込めた |
| 画面・BFF: MEMBER | `/admin/reports` は「権限がありません」画面（フォームは描画されない）。サイドナビに「帳票出力」なし。BFF は 403 |
| BFF: 未ログイン | 401 |

- **Status**: Pass（ブラウザでの操作を除く。下記）

### Performance Tests
- 未実施（NFR-P3。任意の手動確認）。手順は `performance-test-instructions.md`
- **Status**: Not run

### Additional Tests
- **Contract Tests**: N/A（単一リポジトリ、`api-spec.md` を更新済み）
- **Security Tests**: 認可（ADMIN のみ）、CSV インジェクション対策（プロパティテスト）、ASYNC ディスパッチ後の認可（実 Tomcat）を自動テストで確認。脆弱性スキャンは未実施
- **E2E Tests（Playwright）**: 未実施。本課題では E2E は計画に含めていない

## 確認できていないこと
1. **ブラウザでの操作**（日付の入力、ボタンのクリック、ファイル保存、Excel で開いて文字化けしないこと、`=1+1` の表示）。HTML と HTTP のレベルまでしか見ていない
2. **10 万件規模の性能・メモリ**（上記のとおり未実施）
3. **本番プロファイルの JSON ログ**での監査項目（開発プロファイルでメッセージの出力のみ確認）
4. 本番相当の環境（Cognito 実体、ALB など）での、ストリーミングのタイムアウトやバッファリング

## 要判断
- **PBT 失敗時のシードが CI で見えない**: `./gradlew test` は失敗時もテストの標準出力をコンソールに出さず、CI はテストレポートを保存しない。CI で PBT が落ちると、シードと縮小後の入力を知るにはローカルでの再実行（`.jqwik-database` は CI にない）が要る。`build.gradle.kts` の `testLogging`、または CI へのレポート保存（`upload-artifact`）で解消できるが、今回の要件範囲外のため変更していない。→ 必要なら別課題にするか、ここで対応するかを決めてほしい
- **jqwik の追加に ADR が要るか**: 新しいテスト依存の追加。ADR-018（テスト規約）などとの関係で判断が要る

## Overall Status
- **Build**: Success
- **All Tests**: Pass（実行したもの）
- **Ready for Operations（CI）**: Yes。上記「確認できていないこと」は、PR で学習者が目視する項目として残る
