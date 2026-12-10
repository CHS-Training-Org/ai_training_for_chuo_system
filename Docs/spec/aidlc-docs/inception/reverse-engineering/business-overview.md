# Business Overview

## Business Context Diagram

```mermaid
flowchart LR
    Member["MEMBER"] --> UC02["UC-02 リソース一覧・空き確認"]
    Approver["APPROVER"] --> UC02
    Admin["ADMIN"] --> UC02
    UC02 --> Res[("resources")]
    UC02 --> Rsv[("reservations")]
```

## Business Description
- **Business Description**: BookFlow は施設・備品の予約システム。本作業の対象は UC-02（リソース一覧・空き確認）のみ。
- **Business Transactions**: リソース一覧の取得（カテゴリ・空き期間フィルタ、ページネーション）。ADMIN は inactive リソースも閲覧可。
- **Business Dictionary**: リソース＝予約対象の施設・備品・車両。カテゴリ＝ROOM / EQUIPMENT / VEHICLE。占有ステータス＝PENDING / APPROVED。

## Component Level Business Descriptions
### frontend `/resources`
- **Purpose**: リソースを探して詳細・予約へ進む入口
- **Responsibilities**: フィルタ入力を URL パラメータ化し、サーバーコンポーネントが一覧を描画
### backend `GET /api/resources`
- **Purpose**: フィルタ済みリソースのページを返す
- **Responsibilities**: ロール別の可視範囲制御、カテゴリ絞り込み、期間の空き判定
