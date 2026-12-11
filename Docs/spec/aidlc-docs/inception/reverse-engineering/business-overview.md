# Business Overview

> 解析範囲：課題 `resource-list-filter`（リソース一覧のキーワード検索）に関わる部分に限定。

## Business Context Diagram

```mermaid
flowchart LR
    User["利用者 MEMBER / APPROVER / ADMIN"] --> List["リソース一覧 /resources"]
    List --> Detail["リソース詳細"]
    Detail --> Reserve["予約作成"]
    Admin["ADMIN"] --> Manage["リソース管理 /admin/resources"]
```

## Business Description
- **Business Description**: BookFlow は施設・備品の予約システム。利用者はリソースを探し、空きを確認して予約する。
- **Business Transactions**: UC-02 リソース一覧・空き確認（本課題の拡張対象）。現状はカテゴリと空き確認期間（from/to）で絞り込める。名称・説明のキーワード検索は無い。
- **Business Dictionary**: リソース＝予約対象の施設・備品・車両（ROOM / EQUIPMENT / VEHICLE）。

## Component Level Business Descriptions
### resources 一覧（BE + FE）
- **Purpose**: 利用者が目当てのリソースを見つける。
- **Responsibilities**: ロール別表示（ADMIN は inactive 含む）、カテゴリ・期間での絞り込み、ページネーション。
