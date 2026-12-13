# Code Structure

## Build System

- **Type**: Gradle Kotlin DSL（backend）、pnpm（frontend）
- **Configuration**: `backend/build.gradle.kts`、`frontend/package.json`

## Key Classes/Modules（本課題に関わる範囲）

```mermaid
classDiagram
    class ResourceController {
        +list(category, from, to, pageable, currentUser)
    }
    class ResourceService {
        +list(category, from, to, isAdmin, pageable)
        -listPaginated(category, isAdmin, pageable)
        -listWithAvailabilityFilter(category, from, to, isAdmin, pageable)
        -fetchAllCandidates(category, isAdmin)
    }
    class ResourceRepository {
        +findByIsActiveTrue()
        +findByCategoryAndIsActiveTrue()
        +findByCategory()
        +findAll()
    }
    ResourceController --> ResourceService
    ResourceService --> ResourceRepository
```

### Existing Files Inventory（変更候補）

- `backend/src/main/java/com/example/bookflow/domain/ResourceRepository.java` - 派生クエリでロール別・カテゴリ別の一覧（ページング有り / 全件の 2 形式）を返す
- `backend/src/main/java/com/example/bookflow/application/ResourceService.java` - `list` が from/to の有無で `listPaginated` と `listWithAvailabilityFilter` に分岐する
- `backend/src/main/java/com/example/bookflow/presentation/ResourceController.java` - `GET /api/resources` のパラメータ受け取りと from/to 同時指定の検証
- `backend/src/test/java/com/example/bookflow/application/ResourceServiceTest.java` - Mockito 単体テスト（`list_*` 4 件など）
- `backend/src/test/java/com/example/bookflow/presentation/ResourceControllerTest.java` - MockMvc + H2 の結合テスト（シードデータを jdbcTemplate で投入）
- `frontend/src/app/(authenticated)/resources/page.tsx` - searchParams から一覧を取得し、フォームに初期値を渡す
- `frontend/src/app/(authenticated)/resources/ResourceFilterForm.tsx` - クライアントコンポーネント。送信時に URL クエリを組み立てて `router.push`（**作業ツリーに keyword 入力欄の未コミット変更あり**）
- `frontend/src/server/actions/resources.ts` - `listResourcesAction` がクエリパラメータを組み立てる
- `frontend/tests/unit/server/actions/resources.test.ts` - MSW による Server Action のテスト
- `frontend/tests/unit/msw/handlers.ts` - `GET /api/backend/resources` のモック。現状はクエリを無視して固定レスポンスを返すため、keyword が送られたかを確かめるにはテスト側で `server.use` による上書きが要る

### 仕様書（Spec-first で実装より先に更新）

- `docs-next/docs/spec/api-spec.md` §`GET /api/resources` - クエリパラメータ表とリクエスト例、挙動の注記
- `docs-next/docs/spec/screen-spec.md` §`/resources` - UI 要素の表にキーワード入力欄を追加。「空き確認フォーム」の行も、キーワードとの組み合わせに合わせて見直す
- `docs-next/docs/spec/requirements.md` §UC-02 - 機能要件にキーワード検索を足すかを Requirements Analysis で判断する（課題シートは api-spec と screen-spec のみを挙げている）

### 変更しないもの（確認済み）

- `Resource` エンティティ、`ResourceResponse` DTO、Flyway マイグレーション - 列の追加は無い
- `PaginationNav` - `page.tsx` が searchParams をそのまま `query` に渡しているため、keyword は `page.tsx` の `SearchParams` 型に足すだけでページ送り後も保たれる

## Design Patterns

### Spring Data 派生クエリ

- **Location**: `ResourceRepository`
- **Purpose**: 条件の組み合わせごとにメソッドを持つ（カテゴリ有無 × ADMIN か否か × ページング有無）
- **Implementation**: 条件が 1 つ増えるとメソッド数が倍になる構造。キーワード追加時の設計判断のポイント

### 静的ファクトリ DTO

- **Location**: `ResourceResponse.from`
- **Purpose**: エンティティから API レスポンスへの変換

## Critical Dependencies

### Spring Data JPA 4.0.5（Spring Boot 4.0.6 BOM）

- **Usage**: リポジトリ、ページング。`JpaSpecificationExecutor` は未使用
- **注意**: 4.0 の `JpaSpecificationExecutor.findAll` は `Specification` 版と `PredicateSpecification` 版の多重定義がある。Mockito で `any()` を使うと曖昧になるため、`any(Specification.class)` のように型を指定する
- **テストの制約**: `@DataJpaTest` などのテストスライス用モジュールは依存に無い。DB を使う検証は既存の `BaseControllerTest`（`@SpringBootTest` + H2）に乗せるのが追加依存なしの道
