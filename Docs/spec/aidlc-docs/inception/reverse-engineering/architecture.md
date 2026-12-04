# System Architecture

## System Overview

2 層の Web アプリケーション。ブラウザは Next.js（Server Components と Server Actions）にアクセスし、Next.js が Spring Boot の REST API を呼ぶ。Spring Boot は PostgreSQL にアクセスする。バックエンドは 4 レイヤー（domain / application / presentation / infrastructure）で構成する。

## Architecture Diagram

```
+---------+     +-----------------------------+     +--------------------+     +------------+
| Browser | --> | frontend (Next.js 15)       | --> | backend            | --> | PostgreSQL |
|         |     |  page.tsx (Server Comp.)    |     |  (Spring Boot 4.0) |     | (Flyway)   |
|         |     |  server/actions (BFF)       |     |  presentation      |     +------------+
+---------+     +-----------------------------+     |  application       |
                                                    |  domain            |
                                                    |  infrastructure    |
                                                    +--------------------+
```

## Component Descriptions

### frontend
- **Purpose**: UI と BFF。`/resources` は `page.tsx`（Server Component）が `listResourcesAction` を呼び、`ResourceFilterForm.tsx`（Client Component）が URL の searchParams を更新する
- **Dependencies**: backend の `/api/resources`
- **Type**: Application

### backend
- **Purpose**: REST API。`ResourceController` が入力を受け、`ResourceService` がロール別一覧・空き判定を行い、`ResourceRepository`（Spring Data JPA）が永続化する
- **Dependencies**: PostgreSQL、Cognito 発行の JWT（OAuth2 Resource Server）
- **Type**: Application

## Data Flow（対象機能：リソース一覧）

1. ユーザーが `/resources?category=...&from=...&to=...&page=...` を開く（フォーム送信は `router.push` で URL を更新する）
2. `page.tsx` が searchParams を読み、`listResourcesAction` を呼ぶ
3. Server Action が `GET /api/resources` を呼び、`ResourceResponseSchema`（zod）で検証したページを返す
4. `ResourceController.list` が `from`/`to` の片方だけの指定を `ValidationException`（400）で弾き、`ResourceService.list` を呼ぶ
5. `from`/`to` なしは、`ResourceRepository` のページング付きメソッドを呼ぶ。ロールとカテゴリの有無で 4 通りに分かれる（ADMIN かどうか × カテゴリ指定の有無）
6. `from`/`to` ありは、全候補を取得して占有予約を Java 側で除外し、手動でページ分割する（`PageImpl`）

## Integration Points

- **External APIs**: なし（Cognito は認証のみ）
- **Databases**: PostgreSQL（`resources` ほか。マイグレーションは `V001__create_initial_schema.sql` のみ）
- **Third-party Services**: Cognito（本番）、cognito-local（ローカル）

## Infrastructure Components

- **Deployment Model**: 本調査では確認していない（`.devcontainer/` の Docker Compose でローカルサービスを起動する）
- **CI**: `.github/workflows/ci-backend.yml`、`ci-frontend.yml`

## 対象課題への含意

- 一覧の取得経路が 2 つある（ページング付き、全件取得後に Java で除外）。`keyword` はどちらの経路でも効かせる必要がある
- ロール（ADMIN かどうか）とカテゴリの有無の組み合わせ 4 通りごとに、Repository のメソッドが個別にある（ページング付きと全件で各 4 本。うち `findAll` は標準）。`keyword` を足すと組み合わせが増えるため、条件を動的に組み立てる方式の検討が要る
