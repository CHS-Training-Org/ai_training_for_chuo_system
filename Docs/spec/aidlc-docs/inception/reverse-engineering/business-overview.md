# Business Overview

## Business Context Diagram

```mermaid
flowchart LR
    Member["MEMBER"] --> BookFlow["BookFlow 予約システム"]
    Approver["APPROVER"] --> BookFlow
    Admin["ADMIN"] --> BookFlow
    BookFlow --> Cognito["Cognito 認証"]
```

テキスト代替：3 ロール（MEMBER / APPROVER / ADMIN）が BookFlow を利用し、認証は Cognito が担う。

## Business Description

- **概要**：社内の施設・備品・車両を予約するシステム
- **主な業務**：リソースの一覧・空き確認、予約申請、承認・却下、リソース管理、ユーザー参照
- **用語**：リソース（`ROOM` / `EQUIPMENT` / `VEHICLE`）、予約（`DRAFT` / `PENDING` / `APPROVED` / `REJECTED` / `CANCELLED`）

## 今回の対象

UC-02（リソース一覧・空き確認）。キーワード検索は未実装。
