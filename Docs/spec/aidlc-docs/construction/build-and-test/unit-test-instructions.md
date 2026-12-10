# Unit Test Execution

## Run Unit Tests

### バックエンド
```bash
cd backend
./gradlew test                                   # 全テスト
./gradlew test --tests "*ResourceServiceTest"    # 特定のクラスのみ
./gradlew test --tests "*ResourceSpecificationsTest"
```
- **Expected**: 全 152 件 pass、failures 0、errors 0
- **Test Report Location**: `backend/build/reports/tests/test/index.html`、`backend/build/test-results/test/`

### フロントエンド
```bash
cd frontend
pnpm test                       # 全テスト（Vitest）
pnpm test resources             # resources を含むファイルのみ
pnpm lint && pnpm format:check
npx tsc --noEmit                # 型チェック
```
- **Expected**: 11 ファイル 89 件 pass

## 今回追加・変更したテスト

| 対象 | 件数 | 確認する内容 |
|---|---|---|
| `ResourceSpecificationsTest`（新規） | 14 | 名前と説明への一致、大文字小文字の無視、`description` が NULL、空白の除去、空白を含むキーワード、`%` と `_` と `\` のリテラル扱い、category や有効フラグとの AND |
| `ResourceServiceTest` | 既存 4 件のスタブを変更、3 件を追加 | `Specification` による検索、期間指定の経路で DB 側の絞り込み後に重複判定する |
| `ResourceControllerTest` | 12 件を追加 | `keyword` の一致、空白の除去、空白のみ、ロール別、category や期間との AND、100 文字と 101 文字 |
| `ResourceFilterForm.test.tsx`（新規） | 7 件 | 入力欄の `maxlength`、初期値、`keyword` の付与、空白の除去、空のとき付けない、`page` を付けない |
| `resources.test.ts` | 2 件を追加 | `keyword` を BE に渡す、空や未指定のときは渡さない |

## Fix Failing Tests
1. 失敗したテストの出力と上記のレポートを確認する
2. 仕様（`requirements.md` の FR-01 から FR-14）と照らして、コードとテストのどちらが誤っているかを判断する
3. 修正して、同じコマンドで再実行する
