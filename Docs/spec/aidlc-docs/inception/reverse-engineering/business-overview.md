# Business Overview

## Business Context Diagram

```mermaid
flowchart LR
    Member["一般社員 MEMBER"]
    Approver["承認者 APPROVER"]
    Admin["管理者 ADMIN"]
    BookFlow["BookFlow 施設・備品予約システム"]
    Member -->|"リソース検索 予約申請"| BookFlow
    Approver -->|"承認 却下"| BookFlow
    Admin -->|"リソース管理 ユーザー参照"| BookFlow
```

テキスト代替:
- 一般社員はリソースを探して予約を申請する。
- 承認者は承認が必要な予約を承認・却下する。
- 管理者はリソースを管理し、ユーザーを参照する。

## Business Description

- **Business Description**: 社内の施設（会議室）・備品・社用車を予約する Web システム。AI 駆動開発チュートリアルの題材であり、仕様の真実の源は `docs-next/docs/spec/`。
- **Business Transactions**:
  - リソース一覧・詳細・空き状況の確認（UC-02、本件の拡張対象）
  - 予約の申請・変更・キャンセル
  - 承認が必要なリソースの承認フロー（承認・却下）
  - リソース管理とユーザー参照（ADMIN）
- **Business Dictionary**:
  - **リソース**: 予約対象（`ROOM` / `EQUIPMENT` / `VEHICLE`）。`requires_approval` で承認要否、`is_active` で有効・無効を持つ。
  - **占有**: `PENDING` または `APPROVED` の予約が時間帯を占めている状態。時間帯は半開区間 `[start, end)` で、隣接は重複としない。
  - **ロール**: `MEMBER` / `APPROVER` / `ADMIN`。

## Component Level Business Descriptions

### backend
- **Purpose**: 予約の業務ルールと REST API を提供する。
- **Responsibilities**: ロール別の一覧、空き判定、重複予約の排他、承認フロー、認可。

### frontend
- **Purpose**: 画面表示と BFF（Server Action）。
- **Responsibilities**: 認証セッションの管理、API 呼び出し、入力フォーム、ロール別表示。

### docs-next
- **Purpose**: 仕様と学習ドキュメント（Docusaurus）。Spec-first 運用の真実の源。
