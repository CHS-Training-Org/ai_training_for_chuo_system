# Business Overview

## Business Description
- **Business Description**: BookFlow は社内の施設・備品を予約するシステム。利用者が予約を申請し、承認が必要なリソースは承認者が承認し、ADMIN がリソースとユーザーを管理する。
- **Business Transactions**: リソース一覧・空き確認、予約申請・更新・キャンセル、承認・却下、リソース管理（ADMIN）、ユーザー管理（ADMIN）
- **Business Dictionary**: 予約ステータス = DRAFT / PENDING / APPROVED / REJECTED / CANCELLED。ロール = MEMBER / APPROVER / ADMIN。

## Component Level Business Descriptions
### backend
- **Purpose**: 予約・承認・リソースの業務ロジックと REST API
- **Responsibilities**: 認可、重複チェック、永続化
### frontend
- **Purpose**: 画面表示と BFF（Server Actions 経由で backend を呼ぶ）
- **Responsibilities**: ロール別画面、フォーム検証、API 呼び出しの中継
