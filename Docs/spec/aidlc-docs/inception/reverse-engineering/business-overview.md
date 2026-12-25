# Business Overview

## Business Context Diagram
```mermaid
flowchart LR
    M[MEMBER] --> S[BookFlow]
    A[APPROVER] --> S
    D[ADMIN] --> S
```
Text: MEMBER / APPROVER / ADMIN の 3 ロールが BookFlow（施設・備品予約システム）を利用する。

## Business Description
- **Business Description**: 会議室・備品・車両を予約し、必要に応じて承認を経て利用する社内システム
- **Business Transactions**: リソース一覧・空き確認（UC-02、本課題の対象）、予約の申請・変更・取消、承認・却下、リソース管理、ユーザー一覧
- **Business Dictionary**: リソース（予約対象）、カテゴリ（ROOM / EQUIPMENT / VEHICLE）、占有（PENDING または APPROVED の予約がある状態）

## Component Level Business Descriptions
### frontend
- **Purpose**: 利用者向け画面と BFF（Server Actions）
### backend
- **Purpose**: 業務ルール、認可、永続化を担う REST API
