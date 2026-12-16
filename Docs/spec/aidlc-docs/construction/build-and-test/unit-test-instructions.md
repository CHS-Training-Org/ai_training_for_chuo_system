# Unit Test Execution

## Run Unit Tests

### 1. Execute All Unit Tests
```bash
# backend（Mockito の単体テストと、H2 を使った Controller の結合テストを含む）
cd backend && ./gradlew cleanTest test

# frontend（Vitest + MSW）
cd frontend && pnpm test
```
`cleanTest` は、前回の結果の再利用（`UP-TO-DATE`）を避けて、テストを実際に実行するために付ける。

### 2. 本件で追加・変更したテスト
| ファイル | 内容 |
|---|---|
| `backend/src/test/java/com/example/bookflow/application/ResourceServiceTest.java` | `Specification` 経路の使用、既存の派生クエリが呼ばれないこと、空白だけのキーワードが trim されないこと、期間指定との併用 |
| `backend/src/test/java/com/example/bookflow/presentation/ResourceControllerTest.java` | 名称・説明の一致、大文字小文字、説明が null の行、カテゴリとの AND、期間指定との併用、ロール別、`%` `_` `\` のリテラル扱い、空文字は未指定、空白のみと末尾の空白 |
| `frontend/tests/unit/resources/ResourceFilterForm.test.tsx`、`resources-page.test.tsx` | フォームの `keyword` 付与（入力、空、空白を trim しない、リセット）、ページの 0 件文言の出し分けと `keyword` の受け渡し |
| `frontend/tests/unit/server/actions/resources.test.ts` | `keyword` がクエリに載る、未指定または空文字のときは載らない、空白を含む値が trim されずに渡る |

### 3. 結果の確認
- **Expected**: backend 139 件、frontend 95 件がすべて pass（失敗 0）
- **Test Coverage**: カバレッジの計測は設定されていない
- **Test Report Location**: backend は `backend/build/test-results/test/`（XML）と `backend/build/reports/tests/test/`、frontend は標準出力

### 4. テストが失敗したとき
1. 失敗したテスト名と、アサーションの差分を確認する
2. 検索ロジックの失敗は `ResourceSpecifications`、`ResourceService`、`ResourceController` を疑う
3. 修正して、同じコマンドで再実行する
