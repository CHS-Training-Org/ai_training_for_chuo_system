# Business Overview

## Business Context Diagram

```mermaid
flowchart LR
    Member["MEMBER 一般社員"]
    Approver["APPROVER 承認者"]
    Admin["ADMIN 管理者"]
    BookFlow["BookFlow 施設・備品予約システム"]
    Cognito["Cognito 認証基盤"]
    Member --> BookFlow
    Approver --> BookFlow
    Admin --> BookFlow
    BookFlow --> Cognito
```

テキスト表現：MEMBER / APPROVER / ADMIN の 3 ロールが BookFlow を利用し、BookFlow は Cognito で認証する。

## Business Description

- **Business Description**: 社内の会議室・備品・車両（リソース）を予約し、要承認リソースは承認フローを経て確定させる。
- **Business Transactions**:
  - リソース一覧・空き確認（UC-02）：カテゴリと期間（from/to）で絞り込み、空いているリソースを探す。**本課題の対象**
  - リソース詳細・空き状況照会
  - 予約の作成・変更・取消
  - 承認待ち一覧・承認・却下
  - リソース管理（登録・更新・有効/無効切替。ADMIN のみ）
  - ユーザー・部署の参照
- **Business Dictionary**:
  - リソース：予約対象の施設・備品・車両（ROOM / EQUIPMENT / VEHICLE）
  - 占有：`PENDING` または `APPROVED` の予約がある時間帯
  - 無効リソース：`is_active = false`。ADMIN のみ一覧に表示される

## Component Level Business Descriptions

### frontend（Next.js）

- **Purpose**: 利用者向け画面と BFF（Server Actions）
- **Responsibilities**: 画面表示、URL クエリによるフィルタ状態の保持、バックエンド API の呼び出し

### backend（Spring Boot）

- **Purpose**: 業務ルールと永続化
- **Responsibilities**: ロール別の一覧、空き判定、予約の重複検出、承認フロー
