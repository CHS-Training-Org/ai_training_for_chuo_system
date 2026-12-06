# Business Overview

## Business Context Diagram

```text
+----------+   予約申請/承認   +------------------+   JPA   +------------+
| 利用者   | ---------------> | BookFlow         | ------> | PostgreSQL |
| 承認者   |                  | (Next.js + BFF   |         | (Flyway)   |
| 管理者   | <--------------- |  / Spring Boot)  |         +------------+
+----------+   一覧・空き確認  +------------------+
                                     |
                                     v
                              Cognito (認証)
```

## Business Description

- **Business Description**: 社内の施設・備品（会議室・備品・車両）を予約・承認するシステム BookFlow。
- **Business Transactions**:
  - リソース一覧・空き確認（UC-02、カテゴリ・期間フィルタ。本課題の拡張対象）
  - リソース詳細・空き状況照会
  - 予約の申請・編集・取消
  - 承認フロー（承認者による承認・却下）
  - 管理（リソース登録・更新・有効/無効、ユーザー・部署）
- **Business Dictionary**: リソース＝予約対象の施設・備品。カテゴリ＝ROOM / EQUIPMENT / VEHICLE。占有＝PENDING / APPROVED の予約が時間帯を埋めている状態。

## Component Level Business Descriptions

### frontend
- **Purpose**: 画面表示と BFF（Server Actions）。
- **Responsibilities**: 一覧・詳細・予約・承認・管理画面、バックエンド API の呼び出し。

### backend
- **Purpose**: 業務ルールと永続化。
- **Responsibilities**: REST API、認可（ADMIN / APPROVER / MEMBER）、重複予約チェック。
