# Business Overview

## Business Context

BookFlow は社内の施設・備品（会議室、備品、社用車）を予約するシステムである。利用者は空きを確認して予約を申請し、承認が必要なリソースは承認者が承認または却下する。管理者はリソースとユーザーを管理する。

```
[MEMBER] --予約申請--> [BookFlow] --承認依頼--> [APPROVER]
[ADMIN]  --リソース/ユーザー管理--> [BookFlow]
```

## Business Description

- **Business Description**: 施設・備品の予約と承認を扱う社内向け Web システム。フロントエンド（Next.js、BFF を兼ねる）とバックエンド（Spring Boot の REST API）で構成する。
- **Business Transactions**:
  - リソース一覧と空き確認（UC-02）。カテゴリと期間（`from`/`to`）で絞り込む。**本課題の対象**
  - リソース詳細と占有スロット照会
  - リソースの登録、更新、有効/無効切替（ADMIN のみ）
  - 予約の申請、編集、キャンセル
  - 予約の承認、却下（APPROVER / ADMIN）
  - ユーザーと部署の参照（ADMIN はユーザー管理画面）
- **Business Dictionary**:
  - **リソース**：予約対象の施設・備品。カテゴリは `ROOM` / `EQUIPMENT` / `VEHICLE`
  - **占有**：`PENDING` または `APPROVED` の予約が時間帯を埋めている状態
  - **ロール**：`MEMBER` / `APPROVER` / `ADMIN`

## Component Level Business Descriptions

### backend（Spring Boot）
- **Purpose**: 業務ルールとデータの永続化を担う REST API
- **Responsibilities**: 認可（ロール別）、リソース・予約・承認のユースケース、重複予約の判定

### frontend（Next.js App Router）
- **Purpose**: 画面表示と、バックエンド API を呼ぶ Server Actions（BFF 層）
- **Responsibilities**: 一覧・詳細・申請フォームの表示、URL の searchParams によるフィルタ状態の保持
