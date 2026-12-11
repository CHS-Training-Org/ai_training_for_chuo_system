# Code Generation Summary: resource-list-filter

計画: `Docs/spec/aidlc-docs/construction/plans/resource-list-filter-code-generation-plan.md`（14 ステップすべて完了）

## 変更・追加したファイル

### Backend

- Created: `backend/src/main/java/com/example/bookflow/domain/ResourceSpecifications.java` - 一覧の絞り込み条件（有効フラグ、カテゴリ、キーワード）を JPA Specification で組み立てる。キーワードの正規化とエスケープを含む
- Modified: `backend/src/main/java/com/example/bookflow/domain/ResourceRepository.java` - `JpaSpecificationExecutor<Resource>` を継承。置き換えた派生クエリ 6 本を削除
- Modified: `backend/src/main/java/com/example/bookflow/application/ResourceService.java` - `list(category, keyword, from, to, isAdmin, pageable)` にシグネチャ変更。両経路で同じ Specification を使う
- Modified: `backend/src/main/java/com/example/bookflow/presentation/ResourceController.java` - `keyword` を受け取り Service に渡す
- Created: `backend/src/test/java/com/example/bookflow/domain/ResourceSpecificationsTest.java` - 正規化とエスケープの単体テスト（12 件）
- Modified: `backend/src/test/java/com/example/bookflow/application/ResourceServiceTest.java` - 既存 4 件のモックと呼び出しを更新し、keyword の経路のテストを 3 件追加
- Modified: `backend/src/test/java/com/example/bookflow/presentation/ResourceControllerTest.java` - H2 の実データでの keyword 検索のテストを 14 件追加（21 → 35 件）

削除した派生クエリ（`ResourceRepository`）: `findByIsActiveTrue`（ページ有・無）、`findByCategoryAndIsActiveTrue`（同）、`findByCategory`（同）。他に利用箇所がないことを確認した。

### Frontend

- Modified: `frontend/src/server/actions/resources.ts` - `keyword` を受け取り、空でなければクエリに付ける
- Modified: `frontend/src/app/(authenticated)/resources/page.tsx` - `keyword` の受け渡し。フォームに `key` を付与（下記「計画からの差分」）
- Modified: `frontend/src/app/(authenticated)/resources/ResourceFilterForm.tsx` - キーワード入力欄を追加。送信時は trim し、空なら URL に付けない
- Modified: `frontend/tests/unit/server/actions/resources.test.ts` - keyword の受け渡しのテストを 4 件追加
- Created: `frontend/tests/unit/app/(authenticated)/resources/ResourceFilterForm.test.tsx` - フォームのコンポーネントテスト（10 件）。配置は `coding-conventions.md` の「テスト対象とディレクトリ構造を合わせる」に従い、`src/app/(authenticated)/resources/ResourceFilterForm.tsx` を `tests/unit/` に写した位置

## 受入条件との対応

| 受入条件 | 結果 | 根拠 |
|---|---|---|
| キーワードで名前または説明を含む結果のみ表示される | 満たす | `ResourceControllerTest` の name / description 一致、不一致の除外 |
| 空にして「絞り込む」で条件が解除される | 満たす | フォームのテスト（空・空白のみは URL に付かない）、BE の空白のみは条件なし |
| カテゴリ・期間・キーワードの AND | 満たす | `ResourceControllerTest` のカテゴリとの AND、`from` / `to`（占有・空き）との AND |
| `keyword` 未指定時は既存と同じ | 満たす | 既存の一覧テストが変更なしで pass |
| 既存のバックエンドテストが pass | 満たす | バックエンド全 152 件が失敗 0 |
| 検索ロジックのユニットテストを BE に追加 | 満たす | `ResourceSpecificationsTest`、`ResourceServiceTest`、`ResourceControllerTest` |

## 依頼された必須ケース（ステップ 7）

すべて `ResourceControllerTest` に追加済み。

- 大文字小文字を区別しない: `list_keywordWithDifferentCase_matchesCaseInsensitively`
- `%` を文字として検索: `list_keywordWithPercent_treatsPercentAsLiteralCharacter`
- `_` を文字として検索: `list_keywordWithUnderscore_treatsUnderscoreAsLiteralCharacter`
- 空白のみは条件なし: `list_keywordOnlyWhitespace_isTreatedAsNoCondition`（半角と全角）
- description が null でも name で一致: `list_keywordMatchesNameWhenDescriptionIsNull_returnsResource`
- MEMBER には keyword が一致しても無効なリソースが返らない: `list_memberKeywordMatchesInactiveResource_doesNotReturnInactiveResource`（ADMIN は返る: `list_adminKeywordMatchesInactiveResource_returnsInactiveResource`）
- `from` / `to` 指定時にも keyword が効く: `list_keywordWithOccupiedTimeRange_...`、`list_keywordWithFreeTimeRange_...`

## 検証結果

| 対象 | コマンド | 結果 |
|---|---|---|
| backend | `./gradlew spotlessApply` / `spotlessCheck` / `checkstyleMain` | 成功 |
| backend | `./gradlew test` | 152 件、失敗 0、スキップ 0 |
| frontend | `pnpm format` / `pnpm format:check` / `pnpm lint` | 成功 |
| frontend | `pnpm test` | 94 件、失敗 0 |
| frontend | `pnpm build` | 成功 |

テストが不具合を検出できることを、変異で確認した。エスケープ処理を一時的に外すと `%` と `_` のテスト 6 件が落ち、フォームから `keyword` の付与を外すと 3 件が落ちた。いずれも元に戻し、再び通ることを確認した。

## 計画からの差分

- **フォームの `key`**（学習者が残すことを決定。PR に計画からの差分として記載する）: 計画にはなかった。入力欄が非制御（`defaultValue` のみ）のため、入力後に「リセット」で `/resources` に遷移しても入力済みの文字が画面に残る。`page.tsx` で `ResourceFilterForm` に検索条件から作った `key` を付け、条件が変わるたびにフォームを作り直す。既存の開始日時・終了日時の入力欄も同じ挙動で直る（挙動が変わるのはリセット時の表示のみ）
- **空白の除去に全角空白を含める**（学習者が現状の動作のままとすることを決定）: `String.strip()`（BE）と `trim()`（FE）が、全角空白（U+3000）も前後から除去する。`api-spec.md` と `screen-spec.md` に、全角空白を含むことを明記した。FE のテストに全角空白の 2 ケースを追加した
- **フォームのテストの置き場所**: 当初 `tests/unit/resources/resource-filter-form.test.tsx` に置いたが、規約（テスト対象とディレクトリ構造を合わせる）に合わないため、対象の `src/` のパスと名前に合わせた場所へ移した

## 既知の制約・未実施

- **PostgreSQL での実機確認は未実施**: 自動テストは H2。`lower()` と `ESCAPE` は標準的な SQL だが、PostgreSQL での動作は Build and Test の手動確認で行う
- **ドキュメントサイトのビルドは未実施**: `docs` コンテナが `npm ci` の失敗で再起動を繰り返している（環境の問題）
- **E2E（Playwright）は追加していない**: 計画の範囲外
- **インデックス**: `lower(name)` の関数インデックスは追加していない。件数が増えた場合の課題

## PR への申し送り

- 規約（派生クエリまたは JPQL）と ADR-012（JPQL の Specification / `@Query` を優先）の記述の違いを、PR の任意メモで運営者に伝える
- `docs` コンテナの問題（`npm ci` の失敗）は、今回の変更とは無関係である
