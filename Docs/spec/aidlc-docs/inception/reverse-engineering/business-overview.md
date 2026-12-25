# Business Overview

> 解析範囲：課題 `usage-statistics`（利用実績の集計・グラフ表示、Issue #28）に関わる部分に限定。

## Business Context Diagram

```mermaid
flowchart LR
    Member["MEMBER / APPROVER"] --> Reserve["予約申請"]
    Reserve --> Approve["承認 or 即時確定"]
    Approve --> Data[("reservations - APPROVED の実績")]
    Admin["ADMIN"] --> Stats["利用実績の集計・グラフ - 本課題で新設"]
    Data --> Stats
```

## Business Description
- **Business Description**: BookFlow は施設・備品の予約システム。予約は申請 → 承認（または即時確定）を経て `APPROVED` になり、`reservations` テーブルに蓄積される。
- **Business Transactions**: UC-01〜UC-08（ベース実装）。利用実績の集計は要件定義書の「対象外（学習者拡張課題）」にあり、本課題で UC-10（利用統計）として追加する。
- **Business Dictionary**:
  - 承認済み予約：`status = APPROVED` の予約
  - 稼働時間：予約の `start_at`〜`end_at` の長さ
  - 利用率：シートの背景・DASH-04 に出てくるが、計算式は定義されていない（要件分析で確認する）

## Component Level Business Descriptions
### 管理者向け画面（`/admin/*`）
- **Purpose**: ADMIN がリソース・ユーザーを管理する
- **Responsibilities**: ADMIN 以外は 403 画面（`admin/layout.tsx`）
### ダッシュボード（`/`）
- **Purpose**: 全ロールの概要表示（マイ予約の件数、APPROVER/ADMIN は承認待ち件数）
