# Requirements: カレンダービュー（calendar-view）

## Intent Analysis Summary

- **User Request**: `/aidlc` で STEP-05 の中級課題「カレンダービュー」を進める（ビジネス要求シート `docs-next/docs/spec/enhancements/intermediate/calendar-view.md`）
- **Request Type**: Enhancement（既存画面の表示拡張。UC-02 リソース一覧・空き確認）
- **Scope Estimate**: Single Component（frontend のみ。複数ファイルにまたがる）
- **Complexity Estimate**: Moderate（日付計算とカレンダー描画、URL クエリによる状態管理、予約フォームへの引き渡し）
- **Requirements Depth**: Standard
- **Reverse Engineering の入力**: `Docs/spec/aidlc-docs/inception/reverse-engineering/`

## 決定事項（確認質問の回答）

詳細は `requirement-verification-questions.md`。

| 論点 | 決定 |
|---|---|
| 既存の空き状況リスト | カレンダーの下に残す（共存） |
| 実装方法 | shadcn/ui と Tailwind で自作。外部ライブラリは導入しない |
| 表示期間の変更 | URL のクエリで持ち、Server Component が再取得する |
| 月表示の日付セルのクリック | その日の週表示に切り替える |
| 週表示の空き枠 | 1 時間単位、0:00 から 24:00。クリックで開始と終了（開始の 1 時間後）を渡す |
| 拡張機能 | Security、Resiliency、PBT のいずれも適用しない |

## Functional Requirements

| # | 要件 | 元の要件 |
|---|------|---------|
| FR-01 | リソース詳細画面（`/resources/{id}`）に、カレンダー形式の空き状況ビューを追加する。既存の空き状況リストは、カレンダーの下に残す | RSV-01、RSV-05 |
| FR-02 | 週表示と月表示を切り替えられる。表示モードと基準日は URL のクエリ（例：`?view=week&date=2026-12-14`）で表す。クエリが無いときは、今日を含む週の週表示とする | RSV-02、RSV-04 |
| FR-03 | 週表示は、7 日の列と 0:00 から 24:00 の 1 時間単位の行で構成する。月表示は、その月を含む週の日付グリッドで構成する | RSV-02 |
| FR-04 | 週表示では、予約済みの時間帯と重なる枠をグレーアウトし、クリックできない。空き枠はクリックできる | RSV-03 |
| FR-05 | 週表示で空き枠をクリックすると、`/reservations/new?resourceId={id}&startAt={開始}&endAt={開始の1時間後}` へ遷移する。値は `datetime-local` の形式（`YYYY-MM-DDTHH:mm`）とする | RSV-03 |
| FR-06 | 予約申請フォーム（`/reservations/new`）は、クエリの `startAt` と `endAt` を、開始日時と終了日時の初期値として受け取る。形式が不正な値は無視して空にする | RSV-03 |
| FR-07 | 月表示の各日付セルには、その日に予約済みの時間帯があるかを示す（件数などのテキスト）。セルをクリックすると、その日を基準日とした週表示に切り替わる | RSV-02、RSV-03 |
| FR-08 | 前へ、次へ、今日へのボタンで表示期間を移動できる。移動すると URL のクエリが変わり、その期間の空き情報を `GET /api/resources/{id}/availability` から再取得する。週表示は 7 日分、月表示は表示するグリッド全体（前後の週を含む）を `from` と `to` に指定する | RSV-04 |
| FR-09 | 予約済みの枠は、色だけに頼らず、テキストまたはパターンでも区別できるようにする | 受入条件 4 |

## Non-Functional Requirements

| # | 要件 |
|---|------|
| NFR-01 | バックエンドを変更しない。使う API は `GET /api/resources/{id}/availability` のみ |
| NFR-02 | 外部のカレンダーライブラリを導入しない。既存の依存（Next.js、React、Tailwind、shadcn/ui）の範囲で実装する |
| NFR-03 | 日付計算はローカル時刻で行い、`toISOString()`（UTC）に依存しない。API の `from`、`to`、`startAt`、`endAt` はタイムゾーンなしのローカル日時として扱う |
| NFR-04 | 予約の重なり判定は、バックエンドと同じ半開区間 `[start, end)` とする。1 時間枠の終端と隣接する予約は、その枠を占有しない |
| NFR-05 | 空き照会が失敗しても、リソース詳細は表示する（既存の挙動を維持する） |
| NFR-06 | 日付計算（期間の算出、枠の占有判定、クエリの解釈）は、画面から切り離した純粋な関数にして、Vitest のユニットテストで検証する |
| NFR-07 | 既存のコーディング規約に従う。Server Components を優先し、クライアントコンポーネントは操作が必要な部分に限る |
| NFR-08 | 仕様書 `docs-next/docs/spec/screen-spec.md` の `/resources/{id}` と `/reservations/new` の節を、実装より先に更新する（Spec-first） |

## 前提（レビューで確認してほしい点）

確認質問では扱わず、既定として置いた判断。違う場合は Request Changes で伝える。

1. **過去の枠**：現在時刻より前の枠は、予約済みと同様にクリックできない（`startAt` が過去の予約申請を避けるため）。
2. **無効なリソース**：`isActive` が false のリソースでは、空き枠をクリックできない（既存の「予約する」ボタンが非表示になる挙動に合わせる）。
3. **週の開始曜日**：日曜日とする（学習者の指定。週表示の 7 日の列と月表示のグリッドの両方に適用する）。

## 範囲外

- バックエンドの変更、`availability` API の期間検証やクエリの最適化
- 予約済み枠のクリック（予約詳細への遷移など）
- 詳細画面以外のカレンダー表示
