# System Architecture

調査対象は課題「リソース一覧の検索・フィルタ追加」の影響範囲（リソース一覧の BE/FE）を中心とする。

## System Overview

BookFlow は施設・備品予約システム。フロントエンド（Next.js App Router、BFF として Server Actions を持つ）がバックエンド（Spring Boot の REST API）を呼ぶ 2 層構成。DB は PostgreSQL（テストは H2）。

## Architecture Diagram

```
+-----------+     +------------------------+     +------------------+     +------------+
| Browser   | --> | frontend (Next.js)     | --> | backend (Spring) | --> | PostgreSQL |
|           |     | page.tsx / Server      |     | Controller ->    |     | resources  |
|           |     | Actions (BFF)          |     | Service -> Repo  |     | reservations|
+-----------+     +------------------------+     +------------------+     +------------+
```

## Component Descriptions

### frontend（リソース一覧まわり）
- **Purpose**: `/resources` 画面の表示とフィルタ操作
- **Responsibilities**: URL の `searchParams` を真実の源として、Server Component がフィルタ条件を Server Action に渡す。`ResourceFilterForm`（Client Component）が送信時に URL を組み立てる
- **Dependencies**: backend の `GET /api/resources`
- **Type**: Application

### backend（リソース一覧まわり）
- **Purpose**: リソースの CRUD・一覧・空き照会
- **Responsibilities**: 4 レイヤー（presentation / application / domain / infrastructure）。一覧のロール別出し分けと空き判定は `ResourceService` が持つ
- **Dependencies**: PostgreSQL、Spring Security（JWT）
- **Type**: Application

## Data Flow（リソース一覧）

1. ブラウザが `/resources?category=..&from=..&to=..&page=..` を要求する
2. `page.tsx`（Server Component）が `searchParams` を読み、`listResourcesAction` を呼ぶ
3. Server Action が `GET /api/backend/resources` 相当へクエリを組み立てて送る（値のあるものだけ付与）
4. `ResourceController.list` が `from`/`to` の片方指定を `ValidationException`（400）で弾き、`ResourceService.list` を呼ぶ
5. `from`/`to` なし：`ResourceRepository` の派生クエリでページネーション。あり：全候補を取得し、占有予約のあるリソースを Java で除外してから手動でページ分割する
6. `ResourceResponse` のページを返し、`page.tsx` がカードを描画する

## Integration Points

- **External APIs**: なし（認証は Cognito の JWT を検証）
- **Databases**: PostgreSQL（Flyway で `V001__create_initial_schema.sql` のみ）
- **Third-party Services**: Cognito（認証）

## Infrastructure Components

- ローカルは `.devcontainer/docker-compose.yml`。本課題でインフラの変更は発生しない
