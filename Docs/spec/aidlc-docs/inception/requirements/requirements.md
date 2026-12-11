# 要件定義書（csv-export：CSV 帳票出力）

対象シート: `docs-next/docs/spec/enhancements/intermediate/csv-export.md`
回答の出典: `requirement-verification-questions.md`（Q1〜Q18）

## 1. Intent Analysis

- **User Request**: 管理者が予約一覧を CSV でダウンロードできるようにする（UC-09 として要件定義書に追加）
- **Request Type**: New Feature（新規エンドポイントと新規画面）
- **Scope Estimate**: Multiple Components（backend と frontend、仕様書 3 ファイル）
- **Complexity Estimate**: Moderate（ストリーミング出力、BFF でのバイナリ中継、CSV のエスケープ）
- **Requirements Depth**: Standard

## 2. 確定事項（質問への回答）

| # | 論点 | 決定 |
|---|------|------|
| Q1 | 対象 | 予約一覧のみ。利用実績は別課題（usage-statistics） |
| Q2 | 期間条件 | 開始日時（`startAt`）が `from` 以上 `to` 以下 |
| Q3 | 期間の形式 | `yyyy-MM-dd`。`to` はその日の終わりまで含める。両方とも省略可 |
| Q4 | `status` 省略時 | DRAFT を除く全ステータス |
| Q5 | `status` の指定 | 複数指定可（`?status=A&status=B`） |
| Q6 | 承認状態と日時 | 日本語ラベル、日時は `yyyy-MM-dd HH:mm` |
| Q7 | 並び順 | 開始日時の昇順、同じ場合は予約 ID の昇順 |
| Q8 | 返し方 | `StreamingResponseBody` で逐次書き出す |
| Q9 | 生成方法 | 手書き。ライブラリは追加しない |
| Q10 | CSV インジェクション | 先頭が `=` `+` `-` `@` のとき `'` を前置する |
| Q11 | ボタンの場所 | 新規 `/admin/reports`。サイドナビの ADMIN メニューに「帳票出力」を追加 |
| Q12 | ダウンロード経路 | Next.js Route Handler（BFF）。ボタンは `<a href>` |
| Q13 | ファイル名 | `reservations_yyyyMMdd.csv`（出力日） |
| Q14 | 不正な期間 | 400（共通エラー形式 `{code, message}`） |
| Q15 | 0 件 | ヘッダ行のみの CSV（200） |
| Q16 | Security Baseline | 無効 |
| Q17 | Resiliency Baseline | 無効 |
| Q18 | Property-Based Testing | Partial（PBT-02・03・07・08・09 のみ必須） |

## 3. 機能要件

### 3.1 バックエンド

- **FR-01（RPT-01）**: `GET /api/reports/reservations/csv` を新設する。`Content-Type: text/csv; charset=UTF-8`、`Content-Disposition: attachment; filename="reservations_yyyyMMdd.csv"`（日付は出力日）。
- **FR-02（RPT-02）**: 列は次の 7 つ。日本語ヘッダ行を持つ。
  `予約ID, リソース名, 申請者名, 開始日時, 終了日時, 目的, 承認状態`
- **FR-03（RPT-03）**: クエリパラメータ `from`・`to`（`yyyy-MM-dd`、任意）、`status`（複数可、任意）で絞り込む。
  - `from` は `startAt >= from の 0:00`、`to` は `startAt < (to の翌日 0:00)`。
  - `status` 省略時は DRAFT を除く。指定時は指定された値のみ（明示した DRAFT は含める。回答 Q4 の A は「省略時」の定めのため、この点は仮定。Workflow Planning の承認前に覆せる）。
- **FR-04（RPT-04）**: ADMIN のみアクセスできる。`@PreAuthorize("hasRole('ADMIN')")` を使い、MEMBER / APPROVER は 403（既存の `RestAccessDeniedHandler` の形式）。
- **FR-05**: 全件を対象とする（ADMIN は全員の予約を見られる。ページネーションはしない）。並び順は開始日時の昇順、同値なら予約 ID の昇順。
- **FR-06**: 出力は UTF-8 の BOM 付き。先頭に BOM（`EF BB BF`）を書く。
- **FR-07**: CSV のエスケープは RFC 4180 に従う。カンマ・二重引用符・改行を含む値は `"` で囲み、`"` は `""` にする。行末は `\r\n`。
- **FR-08**: CSV インジェクション対策。値が `=` `+` `-` `@` で始まるとき、先頭に `'` を付ける（エスケープの前に適用する）。
- **FR-09**: 日時は `yyyy-MM-dd HH:mm`（`LocalDateTime` をそのまま整形し、タイムゾーン変換はしない）。承認状態の日本語ラベルは、フロントの `labels.ts` と同じ表記に揃える。
- **FR-10**: 不正な入力（日付形式の不正、`from` が `to` より後ろ）は 400。コードは既存の `ErrorCode` に合わせる。
- **FR-11**: 0 件のときはヘッダ行のみを 200 で返す。

### 3.2 フロントエンド

- **FR-12（RPT-05）**: 新規ページ `/admin/reports` に、期間（`from`・`to`）とステータス（複数選択）の入力欄、「CSV ダウンロード」ボタンを置く。ADMIN ガードは既存の `admin/layout.tsx` が担う。
- **FR-13**: サイドナビの ADMIN メニューに「帳票出力」（`/admin/reports`）を追加する（`nav-items.ts`、既存テストの更新を含む）。
- **FR-14**: Route Handler（Next.js `app/api/...`）が、セッションの JWT を付けて BE を呼び、CSV 本文と `Content-Disposition` をそのままブラウザに返す。`api-client.ts` は JSON 専用のため使わない。BE が返したエラー（403 など）はブラウザに適切に伝える。
- **FR-15**: ボタンは `<a href>` で、入力した絞り込みをクエリ文字列にして Route Handler を呼ぶ。

### 3.3 仕様書の更新（Spec-first。`/update-spec` で Code Generation より前に行う）

- `api-spec.md`: 「§帳票出力」を新設し `GET /api/reports/reservations/csv` を追記する。エンドポイント一覧にも追加する。`from` / `to` は他のクエリと違い**日付のみ**（`yyyy-MM-dd`）であることを明記する（`api-spec.md` §日時フォーマットの「クエリパラメータは ISO 8601 ローカル日時」の例外になるため）。
- `screen-spec.md`: `/admin/reports` 画面と、ナビの項目を追記する（シートの「`/admin/resources` または管理者向けページ」のうち後者）。
- `requirements.md`: UC-09（CSV 帳票出力）を追加し、一覧の前文を「UC-01〜UC-08 はベース実装、UC-09 以降は学習者拡張課題」に書き換える。「対象外（学習者拡張課題）」の「CSV / PDF 帳票出力」は、CSV が実装済みになるため扱いを見直す。

## 4. 非機能要件

- **NFR-01 性能**: 大量件数でもメモリを使い切らない。`StreamingResponseBody` で逐次書き出す。N+1 を避けるため、リソースと申請者を JOIN FETCH する。
- **NFR-02 トランザクション**: ストリーミングは別スレッドで実行される。LAZY 関連（resource・requester）の読み込みのため、書き出しの間はトランザクションが有効であること（または全関連を JOIN FETCH で取得し、エンティティを DTO に変換してから書き出す）。これは Functional Design / Code Generation で解決する設計上の論点。
- **NFR-03 セキュリティ**: 認可は BE の `@PreAuthorize` が真の防御線。FE の `admin/layout.tsx` は見た目のガードにとどまる。Security Baseline 拡張は無効だが、CSV インジェクション対策（FR-08）は必須。
- **NFR-04 一貫性**: エラー形式、日時の扱い、`ErrorCode` は既存の規約に従う。4 レイヤー（presentation / application / domain / infrastructure）を守る。
- **NFR-05 保守性**: CSV の整形ロジックは、HTTP や DB に依存しない純粋なクラスとして切り出し、単体テストできるようにする。

## 5. テスト要件

- **TR-01**: CSV 生成ロジックのユニットテスト（BOM、ヘッダ、エスケープ、`'` 前置、0 件、改行・カンマ・引用符を含む値、日時整形、ステータスのラベル）。シートの受入条件。
- **TR-02**: Controller テスト（`@WithMockAdmin` で 200・ヘッダ・BOM、`@WithMockMember` / `@WithMockApprover` で 403、不正な期間で 400、絞り込み）。
- **TR-03**: Service / Repository の絞り込みテスト（期間境界、`to` の日の終わり、DRAFT の除外、複数ステータス）。
- **TR-04**: フロントエンド。Route Handler のユニットテスト（Vitest）、`nav-items` のテスト更新、`/admin/reports` の表示。
- **TR-05（PBT Partial）**: PBT-02 / 03 / 07 / 08 / 09 を適用する。
  - PBT-02 round-trip: CSV の出力を RFC 4180 のパーサで読み戻すと、元の値（インジェクション対策の `'` 前置を除く）に戻る。
  - PBT-03 invariant: 行数は「ヘッダ + 件数」に等しい。各行の列数は常に 7。数式の先頭文字で始まるセルは出力に残らない。
  - PBT-07: 予約の値（目的・リソース名・申請者名）は、カンマ・引用符・改行・先頭が `=+-@`・Unicode・空文字を含む生成器で作る。
  - PBT-08: シードを失敗時に出力する。縮小（shrinking）を無効にしない。CI に含める。
  - PBT-09: Java のフレームワークは jqwik（JUnit 5 統合）を選ぶ。`backend/build.gradle.kts` に `testImplementation` を追加する必要がある（新しいテスト依存。Workflow Planning で扱う）。

## 6. 範囲外

- 利用実績の CSV（別課題 usage-statistics）、PDF 出力、非同期ジョブやメール送付、列の選択、文字コードの選択。

## 7. 受入条件（シートの受入条件を具体化）

- [ ] `/admin/reports` の「CSV ダウンロード」で、予約一覧が CSV としてダウンロードされる
- [ ] UTF-8（BOM 付き）、日本語のヘッダ行。Excel で文字化けしない
- [ ] 期間とステータスで絞り込んだ CSV をダウンロードできる
- [ ] MEMBER / APPROVER が API を直接呼ぶと 403
- [ ] CSV 生成ロジックのユニットテストと、PBT（Partial 範囲）がある
- [ ] 仕様書 3 ファイルが実装より先に更新されている

## 8. 前提・リスク

- Q4 の明示 DRAFT の扱い（3.1 FR-03）は仮定。
- ストリーミング中のエラー（DB 例外など）は、すでにレスポンスが始まっているため HTTP ステータスを変えられない。致命的なエラーは稀とみなし、ログに記録する方針とする（Functional Design で確認）。
- `to` の「その日の終わりまで」は半開区間（翌日 0:00 未満）で実装する。
