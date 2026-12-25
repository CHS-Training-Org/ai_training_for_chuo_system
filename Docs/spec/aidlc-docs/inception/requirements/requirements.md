# Requirements - usage-statistics（利用実績の集計・グラフ表示）

## Intent Analysis
- **User Request**: 課題シート `docs-next/docs/spec/enhancements/intermediate/usage-statistics.md`（Issue #28）を AI-DLC で実装する
- **Request Type**: New Feature（新 API・新画面・新ユースケース UC-10）
- **Scope**: 複数コンポーネント（BE：Controller・Service・Repository・DTO／FE：画面・Server Action・グラフ・ナビ／仕様書 3 ファイル＋index）
- **Complexity**: Moderate
- **Depth**: Standard（要件は明確だが、集計の定義と境界の扱いに決めるべき点が多い）

## Functional Requirements
| # | 要件 | 出典 |
|---|------|------|
| FR-01 | `GET /api/statistics/resources` を新設し、リソースごとに承認済み予約の件数と合計稼働時間を返す | DASH-01 |
| FR-02 | 集計期間を `from`・`to`（ISO LocalDateTime）で指定する。**両方必須**。欠けている、または `from >= to` の場合は `400 VALIDATION_ERROR` | DASH-02、Q6 |
| FR-03 | ADMIN のみアクセスできる。MEMBER / APPROVER は `403 FORBIDDEN` | DASH-03 |
| FR-04 | 集計対象は `status = APPROVED` の予約のうち、期間 `[from, to)` と**重なるもの**。件数は重なる予約を 1 件と数え、稼働時間は期間内に**切り詰めた**長さを合計する | DASH-01、Q2 |
| FR-05 | 結果には**全リソース**（無効なリソース・予約 0 件のリソースを含む）を含める。各行にリソースの有効／無効を含める | Q7 |
| FR-06 | 新規画面 `/admin/statistics`（ADMIN 専用）に、リソース別の棒グラフを表示する。グラフ描画には `recharts` を使う | DASH-04、Q4、Q5 |
| FR-07 | グラフ（と一覧表）にリソース名・予約件数・合計時間数を表示する | DASH-05 |
| FR-08 | 画面に期間の入力欄を置き、期間を変えるとデータを再取得してグラフを再描画する。画面を開いたときの初期値は**当月**（当月 1 日 00:00〜翌月 1 日 00:00）。**当月は Asia/Tokyo 基準で計算する**（実行環境のタイムゾーンが UTC などでも、日本時間の月で区切る） | 受入条件、Q6、承認時の追記 |
| FR-09 | サイドナビの ADMIN メニューに「利用実績」（`/admin/statistics`）を追加する | Q5 |
| FR-10 | `GET /api/statistics/resources` が Springdoc の OpenAPI ドキュメントに反映される | 受入条件 |
| FR-11 | 要件定義書に UC-10（利用統計）を追加する。一覧の前文は件数を書かない形に書き換え、既存の UC-08 は書き換えない | シートの影響範囲 |

## 確認質問と回答（AskUserQuestion、2026-12-21）
| # | 論点 | 回答 |
|---|---|---|
| Q1 | 「利用率」の扱い | 件数と合計時間のみ（利用率・稼働率は計算しない） |
| Q2 | 期間をまたぐ予約 | 重なる部分だけ数える（件数は 1 件、時間は期間内に切り詰め） |
| Q3 | 集計の実装方式 | JPQL で期間と重なる APPROVED 予約を取得し、Java で集計（DB 方言に依存しない） |
| Q4 | グラフ描画 | recharts |
| Q5 | 画面の置き場所 | 新規 `/admin/statistics` |
| Q6 | from / to 未指定時 | API では必須。画面の初期値は当月 |
| Q7 | 対象リソース | 全リソース（無効・0 件も含む） |
| Q8 | 拡張機能 | Security / Resiliency / PBT すべて無効 |

## AI が置いた既定の判断（承認時に変更可）
| 項目 | 既定の判断 | 理由 |
|---|---|---|
| 期間の境界 | 半開区間 `[from, to)`。予約 `[start_at, end_at)` と重なる条件は `start_at < to AND end_at > from` | 既存の重複判定（`ResourceService.overlaps`、隣接は非重複）と揃える |
| 時間の単位 | API は `totalMinutes`（整数・分）で返し、画面で時間（小数 1 桁）に換算して表示 | 分単位なら丸め誤差が出ない |
| レスポンスの形 | ページングなしの配列。各要素は `resourceId`・`resourceName`・`category`・`isActive`・`reservationCount`・`totalMinutes` | リソース数は少なく、グラフは全件を一度に描くため |
| 並び順 | 合計時間の降順、同じならリソース名の昇順 | グラフで多い順に見える |
| 期間の上限 | 設けない | 学習用でデータ量が少ない。Java 集計のため、件数が非常に多いと遅くなる点は既知のリスクとして記録 |
| タイムゾーン | API の `from`・`to` と予約の日時は、既存どおり `LocalDateTime`（タイムゾーンなし）で扱う。画面の初期値（当月）の算出だけは Asia/Tokyo 基準で行う（FR-08） | 既存の予約 API と揃える。初期値は承認時の追記による |
| 画面の総数表記 | `screen-spec.md` の frontmatter と `spec/index.md` の「全 10 画面」を、追加後の実数（12 画面）に直す | 既存の表記は一覧表（11 行）と食い違っている。本課題で画面を足すため、あわせて実数に揃える |
| 画面の表示 | グラフの下に同じデータの一覧表（リソース名・件数・合計時間・状態）も置く。予約 0 件の全期間では「承認済みの予約はありません」と表示 | グラフだけでは数値が読み取りにくく、DASH-05 の表示を確実に満たすため |

## Non-Functional Requirements
- 4 層アーキテクチャを守る（集計ロジックは application 層の Service に置く）
- 新規 API は `@PreAuthorize("hasRole('ADMIN')")` で保護する（FE の `AdminLayout` とあわせて二重チェック）
- DB スキーマの変更はしない（マイグレーション不要）
- グラフは Client Component、データ取得は Server Component + Server Action（既存パターン）

## 受入条件
課題シートの 5 項目に従う。加えて、次をテストで確認する。
- 期間をまたぐ予約の切り詰め（開始前・終了後・両側にはみ出す・期間内に収まる・隣接して重ならない）
- `APPROVED` 以外（PENDING・REJECTED・CANCELLED・DRAFT）が集計に入らない
- 無効なリソース・予約 0 件のリソースが 0 として含まれる
- 並び順
- `from`・`to` の欠落、`from >= to` で 400。MEMBER / APPROVER で 403
- 画面：初期値が当月、期間の変更で再取得されること
- 当月の初期値が Asia/Tokyo 基準になること（例：UTC で 2026-11-30T16:00Z、つまり日本時間 12/1 01:00 のとき、初期値は 2026-12-01T00:00〜2027-01-01T00:00）

## スコープ外
- 利用率・稼働率（%）の算出
- カテゴリ別・日別などの別軸の集計、CSV 出力（CSV は別課題 `csv-export`）
- ダッシュボード（`/`）への表示

## 影響する spec
- `docs-next/docs/spec/api-spec.md`：§統計（新セクション）に `GET /api/statistics/resources`
- `docs-next/docs/spec/screen-spec.md`：画面一覧・遷移・§`/admin/statistics`、総数表記
- `docs-next/docs/spec/requirements.md`：UC-10 の一覧と本文、一覧の前文、学習者拡張の表、API 権限マトリクス、画面アクセス権限
- `docs-next/docs/spec/index.md`：総数表記
