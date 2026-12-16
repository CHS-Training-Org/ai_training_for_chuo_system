# Reverse Engineering Metadata

**Analysis Date**: 2026-12-16T04:45:00Z
**Analyzer**: AI-DLC
**Workspace**: /workspace
**Total Files Analyzed**: backend 58 + frontend 55（主要ファイルは実コードで裏取り、残りは構成の棚卸しに基づく）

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
- Entity の全フィールド、全 DTO の中身、`api-client.ts` の全行は精読していない。本件（リソース一覧）に関わる範囲を優先して裏取りした。
- テスト件数は `@Test` の数（126）で、パラメータ化テストの展開は含まない。
