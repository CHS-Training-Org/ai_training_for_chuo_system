# Code Structure

## Build System
- backend: Gradle（Kotlin DSL） / frontend: pnpm 11.5.0

## Module Hierarchy
- backend `com.example.bookflow`: presentation -> application -> domain（+ infrastructure）
- frontend `src`: app / components / server/actions / lib

## Existing Files Inventory（本課題に関係するもの。パスは backend/src/main/java/com/example/bookflow 起点）
- `presentation/ResourceController.java` - 一覧の受付。from/to の同時指定を検証
- `application/ResourceService.java` - `list` が 2 経路に分岐（下記）
- `domain/ResourceRepository.java` - 派生クエリ（カテゴリ × 有効）の Page 版と List 版
- `domain/Resource.java` - `name`（必須、100 文字）、`description`（TEXT、null 可）
- `frontend/src/app/(authenticated)/resources/page.tsx` - 一覧画面
- `frontend/src/app/(authenticated)/resources/ResourceFilterForm.tsx` - フィルタフォーム
- `frontend/src/server/actions/resources.ts` - `listResourcesAction`
- `frontend/src/components/ui/pagination-nav.tsx` - page 以外の searchParams を引き継ぐ

## Design Patterns
- **4 レイヤー**: Controller は薄く、業務ルールは Service
- **2 経路の一覧取得**: from/to なしは DB ページング（`listPaginated`）。from/to ありは全件取得後に Java で占有判定と手動ページング（`listWithAvailabilityFilter`）

## 本課題への示唆
- keyword は両方の経路で、件数計算とページングより前に効かせる必要がある
- 現行の派生クエリは 8 メソッド（有効/全件 × カテゴリ有無 × Page/List）。keyword を派生クエリで足すと倍増する
- `PaginationNav` は searchParams を引き継ぐので、URL に `keyword` があればページ送りでも保持される
- `listResourcesAction` の呼び出し元は一覧、管理画面、予約申請の 3 画面。keyword は任意引数にすれば後者 2 つに影響しない

## Critical Dependencies
- Spring Boot 4.0.6（Spring Data JPA）: 一覧クエリ
- Next.js ^15.5.28: 画面と Server Actions
