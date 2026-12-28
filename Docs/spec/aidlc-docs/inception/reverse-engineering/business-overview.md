# Business Overview

## Business Context

社内の会議室・備品・社用車（リソース）を、社員が検索して予約申請し、承認者が承認する。管理者（ADMIN）がリソースを登録・更新する。

## Business Description

- **Business Description**: 施設・備品予約システム。ロールは MEMBER / APPROVER / ADMIN
- **Business Transactions**: リソース一覧・空き確認（UC-02）、予約申請（UC-03）、承認、リソース管理（UC-08）ほか
- **Business Dictionary**: リソース（予約対象の施設・備品・社用車）、占有（`PENDING`/`APPROVED` の予約が時間帯を埋めている状態）

## Component Level Business Descriptions

### リソース一覧（`/resources`）
- **Purpose**: 利用者が予約対象を探す入口
- **Responsibilities**: カテゴリと空き期間で絞り込む。本課題で、名称・説明文のキーワード検索を足す
