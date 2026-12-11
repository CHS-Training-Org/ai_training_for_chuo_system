# Unit Test Execution

## Run Unit Tests

### 1. Execute All Unit Tests

```bash
cd frontend
pnpm test
```

単一ファイルまたはパターンだけを実行する場合:

```bash
pnpm test calendar                          # 日付計算
pnpm test availability-calendar             # カレンダーの描画
pnpm test resource-detail reservation-new   # ページの条件の受け渡し
```

### 2. Review Test Results

- **Expected**: 16 ファイル、155 件がすべて成功
- **今回追加したテスト（61 件）**:
  - `tests/unit/lib/calendar.test.ts`（37 件）
  - `tests/unit/components/availability-calendar.test.tsx`（12 件）
  - `tests/unit/app/resource-detail-page.test.tsx`（6 件）
  - `tests/unit/app/reservation-new-page.test.tsx`（6 件）
- **Test Coverage**: 計測していない（`vitest.config.ts` に v8 のカバレッジ設定はあるが、閾値と実行は未設定）

### 3. タイムゾーンへの依存を確かめる

日付計算は実行環境のタイムゾーンに依存しないはずなので、別のタイムゾーンでも確認できる。

```bash
TZ=Asia/Tokyo pnpm test calendar
TZ=America/New_York pnpm test calendar
```

### 4. Fix Failing Tests

失敗したとき:
1. 出力のファイルとテスト名を確認する
2. 仕様（`docs-next/docs/spec/screen-spec.md`）と `Docs/spec/aidlc-docs/inception/requirements/requirements.md` に照らして、実装とテストのどちらが誤りかを判断する
3. 修正して、成功するまで再実行する
