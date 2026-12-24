# Code Structure

## Build System

- backend：Gradle（Kotlin DSL）、Java 25
- frontend：pnpm

## リソース一覧の経路（変更候補）

| ファイル | 役割 |
|---|---|
| `backend/src/main/java/com/example/bookflow/presentation/ResourceController.java` | `list` がクエリパラメータを受ける |
| `backend/src/main/java/com/example/bookflow/application/ResourceService.java` | 一覧の分岐と空き判定 |
| `backend/src/main/java/com/example/bookflow/domain/ResourceRepository.java` | 派生クエリ |
| `backend/src/test/java/com/example/bookflow/application/ResourceServiceTest.java` | Mockito 単体テスト |
| `backend/src/test/java/com/example/bookflow/presentation/ResourceControllerTest.java` | H2 を使う結合テスト |
| `frontend/src/app/(authenticated)/resources/page.tsx` | 一覧画面（Server Component） |
| `frontend/src/app/(authenticated)/resources/ResourceFilterForm.tsx` | フィルタフォーム（Client Component） |
| `frontend/src/components/ui/pagination-nav.tsx` | ページ送り（変更不要の見込み） |
| `frontend/src/server/actions/resources.ts` | `listResourcesAction` |
| `frontend/tests/unit/server/actions/resources.test.ts` | Server Actions のテスト |

## 現状の分岐構造

`ResourceService.list` は `from`/`to` の有無で 2 経路に分かれる。

| 経路 | 条件 | 取得方法 | ページング |
|---|---|---|---|
| `listPaginated` | `from`/`to` なし | ADMIN かどうか × category の有無で 4 通り | DB |
| `listWithAvailabilityFilter` | `from`/`to` あり | 同じ 4 通りで全件取得し、占有分を Java で除外 | Java で手動 |

キーワード条件は **両方の経路** に必要になる。派生クエリのまま追加すると組み合わせが倍に増える。

## 画面側の補足

- ページ送り：`buildHref` は `page` 以外のクエリをすべて引き継ぎ、`page.tsx` は `params` をそのまま渡す。URL に `keyword` があれば保持される
- フォーム送信：`ResourceFilterForm` は `URLSearchParams` を新規に組み立てるため、`keyword` を明示的に追加する必要がある
- 0 件表示：`page.tsx` の文言は `hasTimeFilter` だけで分岐する。キーワードで 0 件のときは「リソースがありません。」と表示される

## Design Patterns

- 4 レイヤーアーキテクチャ（backend 全体）
- Server Components 優先、フィルタ状態は URL の searchParams で保持（frontend）
