# Business Overview

## Business Context Diagram

```mermaid
flowchart LR
    Member["一般社員(MEMBER)"]
    Approver["承認者(APPROVER)"]
    Admin["管理者(ADMIN)"]
    BF["BookFlow"]
    Member -->|"リソース検索・空き確認・予約申請"| BF
    Approver -->|"予約の承認・却下"| BF
    Admin -->|"リソース・ユーザー管理"| BF
```

## Business Description

- **Business Description**: BookFlow は社内の施設（会議室等）・備品の予約システム。利用者がリソースの空きを確認して予約を申請し、承認が必要なリソースでは承認者が承認・却下する。
- **Business Transactions**:
  - リソース一覧・検索・空き確認（UC-02）
  - 予約申請・変更・キャンセル
  - 予約の承認・却下
  - リソース・ユーザー管理（ADMIN）
- **Business Dictionary**:
  - **占有スロット（OccupiedSlot）**: `PENDING` または `APPROVED` の予約が占める時間帯。空きスロットの計算はフロントエンドの責務。
  - **承認フロー**: リソースの `requiresApproval` が true のとき、予約は承認を経て確定する。

## Component Level Business Descriptions

### frontend（Next.js）
- **Purpose**: 画面（UI）と、バックエンド API への BFF（Server Actions）
- **Responsibilities**: 認証済みセッションの管理、画面表示、入力検証、バックエンド API の呼び出し

### backend（Spring Boot）
- **Purpose**: 業務ルールとデータ永続化を担う REST API
- **Responsibilities**: 認可（JWT・ロール）、予約の重複判定、承認フロー、リソース・ユーザー管理
