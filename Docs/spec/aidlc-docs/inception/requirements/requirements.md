# Requirements: CSV 帳票出力（UC-09）

## Intent Analysis
- **User Request**: 管理者が予約一覧を CSV でダウンロードできる機能を追加する（STEP-05、Issue #29）
- **根拠**: `docs-next/docs/spec/enhancements/intermediate/csv-export.md`（RPT-01〜05・受入条件）
- **Request Type**: New Feature（Enhancement）
- **Scope Estimate**: Multiple Components（backend と frontend、spec 3 ファイル）
- **Complexity Estimate**: Moderate
- **Requirements Depth**: Standard

## 確認済みの判断（AskUserQuestion の回答）
| # | 論点 | 決定 |
|---|------|------|
| 1 | 期間の基準 | `start_at` が `from` 以上 `to` 以下。未指定は全期間 |
| 2 | 出力範囲 | 予約一覧のみ。利用実績の CSV は扱わない（別課題と重なるため） |
| 3 | ボタンの場所 | 新規画面 `/admin/reservations`（ADMIN のみ）。絞り込みフォームとボタンを置く |
| 4 | 拡張ルール | Security Baseline / Resiliency Baseline / Property-Based Testing はいずれも適用しない |

## Functional Requirements
| ID | 要件 |
|----|------|
| FR-01（RPT-01） | `GET /api/reports/reservations/csv` を新設し、`Content-Type: text/csv` で予約一覧を返す。ダウンロード用に `Content-Disposition: attachment` を付ける |
| FR-02（RPT-02） | 列は 予約 ID・リソース名・申請者名・開始日時・終了日時・目的・承認状態。ヘッダ行は日本語 |
| FR-03（RPT-03） | クエリ `from`・`to`（`start_at` 基準）と `status`（予約ステータス）で絞り込める。すべて任意 |
| FR-04（RPT-04） | ADMIN のみアクセス可。MEMBER / APPROVER は 403、未認証は 401 |
| FR-05（RPT-05） | `/admin/reservations` に絞り込みフォームと「CSV ダウンロード」ボタンを追加し、クリックでブラウザがファイルをダウンロードする |
| FR-06 | 文字コードは UTF-8（BOM 付き）。Excel で文字化けしない |
| FR-07 | 並び順は開始日時の昇順（同一なら予約 ID）。ページネーションなしで条件に合う全件を出す |

## Non-Functional Requirements
- **NFR-01 セキュリティ**: ロール制御は backend で行う（画面の非表示だけに頼らない）。CSV インジェクション対策として、`=` `+` `-` `@` で始まるセルの先頭に `'` を付ける（目的・名称など利用者入力の列）
- **NFR-02 正確性**: カンマ・改行・ダブルクォートを含む値は RFC 4180 に従いエスケープする
- **NFR-03 性能**: N+1 を避ける（JOIN FETCH）。大量データでもメモリを使い切らない方式を設計で選ぶ
- **NFR-04 テスト**: CSV 生成ロジックの単体テスト、Controller の認可テスト（ADMIN 200 / MEMBER・APPROVER 403）、フロントエンドのテストを追加する
- **NFR-05 規約**: 4 レイヤー厳守、Spotless / Checkstyle / oxlint を通す

## Spec 更新（Spec-first、`/update-spec` で Code Generation より前に反映）
- `api-spec.md`: §帳票出力（新設）
- `screen-spec.md`: `/admin/reservations` を追加（画面一覧、ロール別表示、画面詳細）
- `requirements.md`: UC-09（CSV 帳票出力）を追加。主要ユースケース一覧の前文を「UC-01〜UC-08 はベース実装、UC-09 以降は学習者拡張課題で追加したユースケース」に書き換える

## 設計フェーズで決めること
- 出力方式: `StreamingResponseBody` か `ResponseEntity<byte[]>` か
- CSV 生成: `opencsv` を追加するか手書きか（依存追加の要否）
- フロントエンドの取得方式: Route Handler で BFF 経由に中継するか、`<a href>` で直接か（`api-client.ts` は JSON 前提）
- 「承認状態」列の表記: 予約ステータス（PENDING 等）を日本語ラベルにするか
- `/admin/reservations` に予約一覧の表示を含めるか（最小はフォーム + ボタンのみ）

## 対象外
- 利用実績の CSV、PDF 帳票、ページ単位のエクスポート、非同期ジョブ
