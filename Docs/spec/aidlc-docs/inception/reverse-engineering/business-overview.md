# Business Overview

## Business Context Diagram

```mermaid
flowchart LR
    Member["一般社員 MEMBER"]
    Approver["承認者 APPROVER"]
    Admin["管理者 ADMIN"]
    BookFlow["BookFlow 施設・備品予約システム"]
    Member -->|"リソース検索 予約申請 変更 キャンセル"| BookFlow
    Approver -->|"承認 却下 自分の予約"| BookFlow
    Admin -->|"リソース管理 全予約の閲覧とキャンセル"| BookFlow
```

テキスト代替:
- 一般社員は、リソースを探して予約を申請し、自分の予約を変更・キャンセルする。
- 承認者は、承認が必要な予約を承認・却下する。
- 管理者は、リソースを管理し、全員の予約を閲覧・キャンセルする。

## Business Description

- **Business Description**: 社内の施設（会議室）・備品・社用車を予約する Web システム。AI 駆動開発チュートリアルの題材であり、仕様の真実の源は `docs-next/docs/spec/`。
- **Business Transactions**:
  - リソース一覧・詳細・空き状況の確認（キーワード検索を含む）
  - 予約の申請（UC-03）、一覧・変更・キャンセル（UC-07）
  - 承認が必要なリソースの承認フロー（承認・却下）
  - リソース管理とユーザー参照（ADMIN）
- **Business Dictionary**:
  - **リソース**: 予約対象（`ROOM` / `EQUIPMENT` / `VEHICLE`）。`requires_approval` で承認要否、`is_active` で有効・無効を持つ。
  - **占有**: `PENDING` または `APPROVED` の予約が時間帯を占めている状態。時間帯は半開区間 `[start, end)` で、隣接は重複としない。
  - **予約のステータス**: `DRAFT` / `PENDING` / `APPROVED` / `REJECTED` / `CANCELLED`。申請時のステータスは、`requires_approval = false` のリソースなら `APPROVED`、`true` なら `PENDING`。`DRAFT` は定義だけがあり、現状の申請では生成されない。
  - **繰り返し予約**: 本課題で追加する概念。現状のシステムには存在しない。

## 予約のライフサイクル（現状）

- 申請（`POST /api/reservations`）で 1 件の予約が作られる。`requires_approval = true` のときは、承認ステップが 1 件作られる。
- `PENDING` の予約は、申請者本人が編集できる。`PENDING` と `APPROVED` の予約は、本人または ADMIN がキャンセルできる。
- 承認者が承認すると `APPROVED`、却下すると `REJECTED`（コメント必須）になる。

## Component Level Business Descriptions

### backend
- **Purpose**: 予約の業務ルールと REST API を提供する。
- **Responsibilities**: ロール別の一覧、空き判定、重複予約の排他（リソース行の悲観ロック）、承認フロー、認可。

### frontend
- **Purpose**: 画面表示と BFF（Server Action）。
- **Responsibilities**: 認証セッションの管理、API 呼び出し、入力フォーム（予約申請フォームを含む）、ロール別表示。

### docs-next
- **Purpose**: 仕様と学習ドキュメント（Docusaurus）。Spec-first 運用の真実の源。
