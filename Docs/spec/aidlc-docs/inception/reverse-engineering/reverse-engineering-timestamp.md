# Reverse Engineering Metadata

**Analysis Date**: 2026-12-22T01:50:00Z
**Analyzer**: AI-DLC
**Workspace**: /workspace
**Total Files Analyzed**: backend 約 60 + frontend 約 55（予約まわりは実コードで裏取り、残りは構成の棚卸しに基づく）

## Artifacts Generated
- [x] business-overview.md
- [x] architecture.md
- [x] code-structure.md
- [x] api-documentation.md
- [x] component-inventory.md
- [x] technology-stack.md
- [x] dependencies.md
- [x] code-quality-assessment.md

## 注記
- 調査エージェントの報告の行番号は、実コードとずれていた（`ReservationService.create` は L147、`checkConflict` は L306）。実コードで確認した値を使った。
- 実コードで確認した点: `create` の処理順序、`checkConflict` の実装、`Reservation.create` の呼び出し箇所（`ReservationService` の 1 か所のみ）、V001 の `reservations` 定義、例外のステータス、`@Test` の件数。
- 報告に基づく点（実コードは未確認）: フロントエンドの予約フォームの内部構成、`requirements.md` の RSV 番号の用途（確認済み: RSV-01〜07 は UC-07 の要件）、E2E の内容。
- Entity の全フィールドと、全 DTO の中身は、精読していない。
