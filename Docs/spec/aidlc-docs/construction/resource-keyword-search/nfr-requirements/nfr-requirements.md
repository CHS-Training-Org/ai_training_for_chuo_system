# NFR Requirements: resource-keyword-search

## 前提

- Security Baseline と Resiliency Baseline は適用しない。Property-Based Testing は一部に適用する（`PBT-02`・`PBT-03`・`PBT-07`・`PBT-08`・`PBT-09` が必須）。
- リソースの件数の想定は確認していない。課題シートには「リソース数が増えると目当てのリソースを見つけるのに手間がかかる」とあるのみで、数値はない。以下の性能の判断は、件数が数百から数千件程度までという仮定に立つ。

## NFR 一覧

| ID | 区分 | 要求 | 確認方法 |
|----|------|------|----------|
| NFR-01 | 性能 | `keyword` なしの一覧は、既存と同等とする（追加の処理は、`null` と空白の判定だけ）。 | 既存の一覧テストが無修正で pass する |
| NFR-02 | 性能 | `keyword` ありは、`LIKE '%...%'` により索引が効かず、全件走査になる。仮定した件数の範囲では許容し、数値目標は設けない（要求がないため）。件数が大きく増えた場合の対策（`pg_trgm` と GIN 索引など）は範囲外。 | 設計上の記録のみ |
| NFR-03 | セキュリティ | SQL に値を文字列連結しない。キーワードは、パラメータとして束縛される。 | 結合テストで、Hibernate が出力する SQL を確認し、値が埋め込まれていないこと（`?` で束縛されていること）を確かめる |
| NFR-04 | セキュリティ | `%`・`_`・`\` はエスケープし、ユーザーが `LIKE` のパターンを組み立てられないようにする。 | `PBT-03` の不変条件、具体例のテスト |
| NFR-05 | セキュリティ | 認可は変えない。ロールによる有効フラグの条件は、`keyword` があっても必ず適用する。 | 結合テスト（MEMBER が無効リソースを `keyword` で取得できないこと） |
| NFR-06 | セキュリティ | 入力した `keyword` を、エラー応答に含めない（400 のメッセージは固定文）。画面では React のテキストとして描画し、HTML として解釈させない。ログへの出力は追加しない。 | コードレビュー、結合テスト |
| NFR-07 | 信頼性 | 新しく増える失敗は 400（長さの超過と NUL 文字）のみ。エスケープの不備や `ESCAPE` 句の非対応で、500 を発生させない。 | H2 の PostgreSQL モードでの結合テスト（`%`、`_`、`\` を含む検索）。PostgreSQL での確認は、`ci-backend.yml` を一部しか読んでおらず、PostgreSQL を使う CI があるかは未確認のため、範囲外とする |
| NFR-08 | 互換性 | API は後方互換とする（任意パラメータの追加のみ）。`ResourceService.list` の 5 引数の版を残す。`admin/resources` と `reservations/new` の呼び出しは影響を受けない。 | 既存のテストが無修正で pass する |
| NFR-09 | 保守性 | 4 レイヤーを守る（`domain` から `application` を参照しない）。Spotless（google-java-format 1.28.0）と Checkstyle 13.4.2 を通す。公開メソッドに Javadoc を付ける。 | `./gradlew spotlessCheck checkstyleMain` |
| NFR-10 | 保守性 | カテゴリと有効フラグの条件が、既存の派生クエリと `Specification` の両方に現れる。同じ結果になることを、テストで担保する（`business-logic-model.md` の経路間の整合）。 | 結合テスト |
| NFR-11 | ユーザビリティ | 入力欄に `<Label htmlFor>` でラベルを関連付ける。Enter キーで送信できる。`maxLength` で入力を止める。0 件のとき、理由が分かるメッセージを出す。 | コンポーネントの確認、E2E は追加しない |
| NFR-12 | テスト（PBT） | バックエンドの PBT フレームワークは jqwik 1.9.3 とする（`PBT-09`）。縮小（shrinking）は有効のまま使い、失敗時にシード値を出力する（`PBT-08`）。PBT は `./gradlew test` に含まれ、CI（`CI Backend`）で自動的に実行される。 | `tech-stack-decisions.md` の検証、Build and Test |
| NFR-13 | テスト（PBT） | PBT は、具体例のテストの代わりにしない。重要な経路は、具体値のテストでも固定する（`PBT-10` の趣旨）。テストクラスの名前で、PBT と具体例を区別する。 | コードレビュー |
| NFR-14 | ドキュメント | 実装より先に、`api-spec.md` と `screen-spec.md` を更新する（Spec-first）。`docs-next/CLAUDE.md` の文章規範に従う。 | `/update-spec`、`bash scripts/build-docs.sh`（docs コンテナで実行できるかは未確認） |

## 該当しない区分

- **スケーラビリティ、可用性、災害復旧、監視**：検索条件の追加では影響がなく、要求もない。Resiliency Baseline は適用しない。
- **フロントエンドの PBT**：対象となる純粋関数がない（`business-logic-model.md`）。

## CI への影響

- `CI Backend` は `./gradlew test` を実行する。jqwik のテストは JUnit Platform 経由で同じタスクに含まれるため、ワークフローの変更は不要。
- 実行時間は、純粋な関数に対する 1000 回前後の試行なので、短いと見込む。計測は Build and Test で行う。
