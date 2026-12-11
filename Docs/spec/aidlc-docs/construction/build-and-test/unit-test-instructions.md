# Unit Test Execution

## Run Unit Tests
```bash
# バックエンド（全件 / 本課題の対象のみ）
cd backend && ./gradlew test
cd backend && ./gradlew test --tests "*ResourceSpecificationsTest" --tests "*ResourceServiceTest" --tests "*ResourceControllerTest"

# フロントエンド
cd frontend && pnpm test
cd frontend && pnpm test resources
```

## Review Test Results
- **Expected**: BE 151 件・FE 82 件がすべて pass、failures 0
- **Test Report Location**: `backend/build/reports/tests/test/index.html`、`backend/build/test-results/test/*.xml`

## 本課題で追加・変更したテスト
| テスト | 内容 |
|---|---|
| `ResourceSpecificationsTest`（新規 19 件） | 実 DB（H2）に対する検索条件。名称・説明の一致、大文字小文字、description が null、カテゴリとの AND、`%` `_` `\` のリテラル、半角・全角スペース、ADMIN/一般の active 出し分け、未指定 |
| `ResourceControllerTest`（9 件追加） | API 経由の絞り込み。期間指定あり×一致しないキーワードで 0 件、期間指定あり×一致するキーワードで返る、占有時間帯の除外、全角スペースのみは未指定扱い、ADMIN/MEMBER の出し分け |
| `ResourceServiceTest` | 新しい `list` のシグネチャと Specification のモックに追従 |
| `resources.test.ts`（2 件追加） | `keyword` がクエリに載ること、未指定・空文字では載らないこと |

## Fix Failing Tests
1. `backend/build/reports/tests/test/index.html` で失敗ケースを確認する
2. `ResourceSpecificationsTest` が落ちたら、`ResourceSpecifications` のエスケープ・`lower()` 比較を見直す
3. 直したら再実行して全件 pass を確認する
