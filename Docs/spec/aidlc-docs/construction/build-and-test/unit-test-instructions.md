# Unit Test Execution

## Run Unit Tests

### 1. Backend

```bash
cd backend
./gradlew test                                              # 全テスト
./gradlew test --tests "*ResourceSpecificationsTest"        # 正規化とエスケープ
./gradlew test --tests "*ResourceServiceTest"               # Service（Mockito）
./gradlew test --tests "*ResourceControllerTest"            # Controller（H2 の実データ）
```

- **Expected**: 全 152 件が成功、失敗 0、スキップ 0
- **Test Report Location**: `backend/build/reports/tests/test/index.html`、`backend/build/test-results/test/*.xml`

### 2. Frontend

```bash
cd frontend
pnpm test                                      # 全テスト
pnpm test resources                            # Server Action のテスト
pnpm test ResourceFilterForm                   # フォームのコンポーネントテスト
```

- **Expected**: 全 94 件が成功（11 ファイル）
- **配置**: テストは対象の `src/` のパスを `tests/unit/` に写した場所に置く（`coding-conventions.md`）。フォームのテストは `tests/unit/app/(authenticated)/resources/ResourceFilterForm.test.tsx`

## 本課題で追加・更新したテスト

| 場所 | 内容 | 件数 |
|---|---|---|
| `ResourceSpecificationsTest` | 空白の除去（半角・全角）、`%` と `_` と `\` のエスケープ | 12（新規） |
| `ResourceServiceTest` | list 系の既存 4 件の更新と、keyword の経路 3 件の追加（モック） | クラス全体で 20（17 → 20） |
| `ResourceControllerTest` | H2 の実データでの絞り込み 14 件を追加 | 35（21 → 35） |
| `resources.test.ts` | `keyword` の付与と未指定・空文字の扱い | 15（11 → 15） |
| `ResourceFilterForm.test.tsx` | 入力、復元、trim、全角空白、空の扱い、期間との同時指定、リセット | 10（新規） |

## 実装の中身を検証できる範囲

- `ResourceServiceTest` は Mockito でリポジトリをモックするため、Specification の中身（実際に絞り込めているか）は検証できない。その検証は `ResourceControllerTest`（H2 の実データ）が担う
- テストが不具合を検出できることは、変異で確認した（エスケープ処理を外すと 6 件、フォームの `keyword` 付与を外すと 3 件が失敗）

## Fix Failing Tests

失敗した場合は、`build/reports/tests/test/index.html`（backend）または `pnpm test` の出力（frontend）で失敗したケースを特定し、コードを直して再実行する。
