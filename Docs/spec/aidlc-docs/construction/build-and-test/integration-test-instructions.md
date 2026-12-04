# Integration Test Instructions

## Purpose

frontend（Server Action）と backend（API）が、`keyword` で連携することを確認する。

## 自動で確認済みの範囲

- backend の `ResourceControllerTest`：HTTP リクエストから H2 の実データまでの一覧取得（`keyword` と、カテゴリ、期間、ロールの組み合わせ）
- frontend の `resources.test.ts`：Server Action が `keyword` を API に中継すること（API は MSW のスタブ）

## 自動では確認していない範囲（手動で確認する）

frontend と実際の backend をつなぐ確認、PostgreSQL での動作、画面の動作は、今回は実行していない。

### 手動確認の手順

1. ローカルサービスを起動する
   ```bash
   docker compose -f .devcontainer/docker-compose.yml up -d
   cd backend && ./gradlew bootRun     # http://localhost:8080
   cd frontend && pnpm dev             # http://localhost:3000
   ```
2. サインイン画面の「開発専用ロール別ログインボタン」でログインする（ブラウザのサインインはローカルで動作しない）
3. `/resources` で、次を確認する
   - キーワード入力欄が表示される
   - キーワードを入れて「絞り込む」を押すと、名称または説明に一致するリソースだけが出る。URL に `keyword` が付く
   - 大文字・小文字を変えても同じ結果になる
   - `%` だけを入力すると、全件ではなく、`%` を含むものだけが出る（該当がなければ 0 件）
   - 空欄で「絞り込む」を押すと、条件が解除される
   - カテゴリや開始・終了日時と同時に指定できる
   - 「リセット」を押すと、キーワードの入力欄も空になる（D3 の確認）
   - 21 件以上の結果で「次へ」を押しても、`keyword` が保たれる
4. 終了したらサービスを止める
   ```bash
   docker compose -f .devcontainer/docker-compose.yml down
   ```

## Cleanup

手動確認で追加したデータはない（読み取りだけ）。
