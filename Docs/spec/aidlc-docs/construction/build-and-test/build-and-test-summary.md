# Build and Test Summary

対象: リソース一覧の検索・フィルタ追加（resource-list-filter）。実施日: 2026-12-11

## Build Status

- **Build Tool**: Gradle 9.5.1（backend）、pnpm と Next.js（frontend）
- **Build Status**: 成功（backend `./gradlew clean build`、frontend `pnpm build`）
- **Build Artifacts**: `backend/build/libs/bookflow-0.0.1-SNAPSHOT.jar`、`frontend/.next/`
- **Build Time**: backend 約 25 秒、frontend 約 50 秒

## Test Execution Summary

### Unit Tests

| 対象 | 合計 | 成功 | 失敗 | スキップ | Status |
|---|---|---|---|---|---|
| backend（JUnit 5 + Mockito + H2） | 152 | 152 | 0 | 0 | Pass |
| frontend（Vitest + MSW + Testing Library） | 94 | 94 | 0 | 0 | Pass |

- **Coverage**: 計測していない（カバレッジの基準は本課題の受入条件にない）
- **本課題で追加したテスト**: backend 29 件（`ResourceSpecificationsTest` 12、`ResourceServiceTest` 3、`ResourceControllerTest` 14）、frontend 14 件（Server Action 4、フォーム 10）
- **テストの検出力**: 変異で確認した。エスケープ処理を外すと backend 6 件が失敗し、フォームの `keyword` 付与を外すと frontend 3 件が失敗した（確認後に元へ戻した）

### Integration Tests

- **Test Scenarios**: 2（自動: H2 の `ResourceControllerTest` 35 件、手動: PostgreSQL での同テスト 35 件）
- **Passed**: 2 / 2
- **PostgreSQL での確認**: 専用の一時 DB（`bookflow_kwverify`）で `ResourceControllerTest` を実行した。接続先は `jdbc:postgresql://postgres:5432/bookflow_kwverify`、`Database version: 16.15` で、35 件が成功した。開発用の `bookflow` DB のテーブル数（6）は変わらず、一時 DB は削除した
- **Status**: Pass

### Performance Tests

- **N/A**: 性能要件は本課題にない。`from` / `to` 指定時の全候補取得は既存の方式のままで、`lower()` 比較は検索対象の列にインデックスが効かない（現在の件数では問題にならない見込み。件数が増えた場合の課題として PR のメモに残す）

### Additional Tests

- **Contract Tests**: N/A（マイクロサービスではない。API の契約は `api-spec.md` に反映済み）
- **Security Tests**: N/A（拡張は無効）。入力は文字列連結ではなく JPA の Criteria API のパラメータとして渡し、ネイティブクエリは使っていない
- **E2E Tests**: 未実施。Playwright のテストは追加しておらず、既存の E2E も今回は実行していない
- **ブラウザでの手動確認**: 学習者が実施し、すべて期待どおり（`%` のみで 0 件、リセットで入力欄が空に戻る、全角空白のみで条件なし、カテゴリ・期間との AND、レイアウト崩れなし）。AI は実施しておらず、学習者の報告に基づく記録

## 静的検査

| 対象 | 結果 |
|---|---|
| backend `spotlessCheck` | 成功 |
| backend `checkstyleMain` | 警告 2 件（いずれも今回の変更と無関係のファイル） |
| backend `checkstyleTest` | 警告 155 件（すべて `MethodName`。ADR-018 の命名規約による。今回追加分を含み、既存のテストにも同種の警告がある。ビルドは失敗しない） |
| frontend `format:check` / `lint` | 成功 |

## 未実施・確認が必要な点

- **ドキュメントサイトのビルド**（`bash scripts/build-docs.sh`）: `docs` コンテナが `npm ci` の失敗で再起動を繰り返しており、実行できなかった。仕様 3 ファイルの変更では、リンクとアンカーを増やしていない。コンテナが直った後に、実行して確認する
- **E2E**: 未実施（上記のとおり）
- `lower()` 関数インデックス: 追加していない

## Overall Status

- **Build**: Success
- **All Tests**: Pass（backend 152、frontend 94、PostgreSQL での統合テスト 35）
- **Ready for Operations**: Yes（CI の品質ゲート `CI Frontend` / `CI Backend` が Operations 相当。ドキュメントサイトのビルドは、PR の前に残る確認事項）

## Next Steps

- 承認後、`/create-pr` で PR を作る。PR に次を記載する
  - 計画からの差分: フォームの `key`（リセット時に入力済みの文字が残る不具合の修正）、全角空白（U+3000）の除去を仕様に明記
  - 運営者への任意メモ: 規約（派生クエリまたは JPQL）と ADR-012（JPQL の Specification / `@Query` を優先）の記述の違い、`lower()` のインデックスは件数が増えた場合の課題
  - `docs` コンテナの `npm ci` 失敗（今回の変更とは無関係）
- コミットの分割と push は `/commit-push` で行う
