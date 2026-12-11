# Business Overview

## Business Description

- **Business Description**: BookFlow は社内の施設・備品（会議室、機材、車両）を予約する Web システム。予約には承認が必要なリソースと不要なリソースがある。
- **Business Transactions**: リソース一覧・空き確認（UC-02）、リソース詳細、予約申請、予約の承認/却下、リソース管理（ADMIN）、ユーザー管理（ADMIN）
- **Business Dictionary**:
  - リソース: 予約対象の施設・備品。カテゴリは ROOM / EQUIPMENT / VEHICLE
  - 占有: `PENDING` または `APPROVED` の予約が時間帯を埋めている状態
  - 空き確認: `from` / `to` で時間帯を指定し、占有されていないリソースだけに絞ること

## Component Level Business Descriptions

### backend（Spring Boot）

- **Purpose**: 予約・承認・リソース・ユーザーの業務ルールと永続化を担う REST API
- **Responsibilities**: ロール別の参照範囲制御、予約の重複判定、承認フロー

### frontend（Next.js、BFF + UI）

- **Purpose**: 画面表示と、Server Actions 経由のバックエンド呼び出し
- **Responsibilities**: リソース一覧のフィルタ入力（`ResourceFilterForm`）、検索条件の URL パラメータ化、結果のカード表示

## 本課題に関係するトランザクション

UC-02「リソース一覧・空き確認」。ユーザーがカテゴリと空き確認期間でリソースを絞り込む。本課題はここにキーワード検索を足す。
