# Code Structure

## Build System
- Gradle（Kotlin DSL）+ Spotless + Checkstyle / pnpm（oxlint・oxfmt）

## Existing Files Inventory（本課題の参照・変更候補）
- `backend/src/main/java/com/example/bookflow/domain/Reservation.java` - `resource`（ManyToOne）、`startAt`・`endAt`（LocalDateTime）、`status`
- `backend/src/main/java/com/example/bookflow/domain/ReservationStatus.java` - DRAFT / PENDING / APPROVED / REJECTED / CANCELLED
- `backend/src/main/java/com/example/bookflow/domain/ReservationRepository.java` - 集計クエリの追加先の候補
- `backend/src/main/java/com/example/bookflow/presentation/UserController.java` - ADMIN 限定 API の既存パターン（`@PreAuthorize`）
- `backend/src/main/java/com/example/bookflow/presentation/ResourceController.java` - `from`/`to` の同時指定検証の既存パターン（`ValidationException` → 400）
- `backend/src/main/java/com/example/bookflow/infrastructure/config/OpenApiConfig.java` - Springdoc 設定
- `backend/src/test/java/com/example/bookflow/support/BaseControllerTest.java` - Controller 結合テストの基底（`@SpringBootTest` + test プロファイル、`@WithMockAdmin` / `@WithMockMember` / `@WithMockApprover`）
- `frontend/src/app/(authenticated)/page.tsx` - ダッシュボード（全ロール）
- `frontend/src/app/(authenticated)/admin/layout.tsx` - ADMIN ガード
- `frontend/src/components/layout/nav-items.ts` - サイドナビ（`tests/unit/layout/nav-items.test.ts` あり）
- `frontend/src/lib/api-client.ts` - `get` / `getPaginated` / `getArray`（Zod でレスポンス検証）
- `frontend/src/lib/types/api.ts` - レスポンスの Zod スキーマ
- `frontend/src/server/actions/users.ts` - ADMIN 限定 Action の既存パターン
- `docs-next/docs/spec/requirements.md` - 主要ユースケース一覧（UC-01〜08）、学習者拡張、API 権限マトリクス、画面アクセス権限
- `docs-next/docs/spec/api-spec.md`、`screen-spec.md`、`spec/index.md`

## Design Patterns
### ADMIN 限定 API
- **Implementation**: Controller のメソッドに `@PreAuthorize("hasRole('ADMIN')")`。FE は `/admin/*` 配下に置けば `AdminLayout` のガードが効く
### Server Component + Server Action
- **Implementation**: ページは Server Component でデータを取得し、操作のあるフォームだけ Client Component にする（例：`resources/page.tsx` + `ResourceFilterForm`）

## Critical Dependencies
- Spring Data JPA / Hibernate（JPQL の集計、`@Query`）
- グラフ描画ライブラリは**未導入**（`frontend/package.json` の dependencies に無い）
