# Business Overview

## Business Context Diagram

```mermaid
flowchart LR
    Member["MEMBER 社員"]
    Approver["APPROVER 承認者"]
    Admin["ADMIN 管理者"]
    BookFlow["BookFlow 予約システム"]
    Member -->|予約申請・確認| BookFlow
    Approver -->|承認・却下| BookFlow
    Admin -->|リソース・ユーザー管理| BookFlow
```

## Business Description
- **Business Description**: 社内の施設・備品（会議室・機材など）を予約・承認・管理する予約システム。
- **Business Transactions**: UC-01 サインイン / UC-02 リソース一覧・空き確認 / UC-03 予約申請 / UC-04 承認不要の即時確定 / UC-05 承認回覧 / UC-06 承認・却下 / UC-07 自分の予約の確認・編集・キャンセル / UC-08 リソース登録・編集。
- **Business Dictionary**: 予約（Reservation）、リソース（Resource）、承認ステップ（ApprovalStep）、ステータス（DRAFT / PENDING / APPROVED / REJECTED / CANCELLED）。

## Component Level Business Descriptions
### backend
- **Purpose**: 予約・承認・リソース・ユーザーの業務ロジックと REST API を提供する。
- **Responsibilities**: 認可（JWT・ロール）、予約の重複検証、承認ワークフロー。
### frontend
- **Purpose**: 画面と BFF（Server Actions）を提供する。
- **Responsibilities**: 画面表示、ロール別ナビ、サーバー側での JWT 付与と BE 呼び出し。
### docs-next
- **Purpose**: 仕様（真実の源）・学習ドキュメントを提供する。
