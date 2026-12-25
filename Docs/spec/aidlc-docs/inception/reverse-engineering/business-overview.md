# Business Overview

> 解析範囲：リソース一覧（`GET /api/resources` と `/resources` 画面）を中心に、周辺は構成の把握にとどめた。

## Business Context Diagram

```mermaid
flowchart LR
  U[社員 MEMBER / APPROVER / ADMIN] --> FE[BookFlow フロントエンド]
  FE --> BE[BookFlow バックエンド API]
  BE --> DB[(PostgreSQL)]
  FE --> IDP[Cognito 認証]
```

## Business Description

- **Business Description**: 施設・備品（会議室・備品・社用車）の予約システム。社員がリソースの空きを確認して予約を申請し、承認が必要なリソースは承認者が承認する。管理者はリソースとユーザーを管理する。
- **Business Transactions**（今回の課題に関係するもの）:
  - リソース一覧の参照（UC-02）：カテゴリと空き確認期間（`from` / `to`）で絞り込める。キーワード検索はない。
  - リソース詳細の参照、空き状況の照会。
  - リソースの登録・更新・有効無効の切替（ADMIN、UC-08）。
- **Business Dictionary**:
  - リソース：予約対象の施設・備品。カテゴリは `ROOM` / `EQUIPMENT` / `VEHICLE`。
  - 有効（`is_active = true`）：MEMBER / APPROVER には有効なリソースだけが見える。ADMIN は無効も見える。
  - 占有：`PENDING` または `APPROVED` の予約が当該時間帯に重なっている状態。

## Component Level Business Descriptions

### backend
- **Purpose**: 業務ルールと永続化、認可を担う API。
- **Responsibilities**: ロール別のリソース一覧、空き判定、予約の重複判定、CRUD。

### frontend
- **Purpose**: 画面と BFF（Server Actions 経由で API を呼ぶ）。
- **Responsibilities**: `/resources` のフィルタフォームと一覧表示、URL の `searchParams` を状態の源とする。
