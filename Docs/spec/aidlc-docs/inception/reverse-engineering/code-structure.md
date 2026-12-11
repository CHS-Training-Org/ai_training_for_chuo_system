# Code Structure

## Build System

- **Type**: frontend は pnpm（Next.js）、backend は Gradle（Kotlin DSL）
- **Configuration**: `frontend/package.json`、`frontend/vitest.config.ts`、`backend/build.gradle.kts`

## Key Classes/Modules

```mermaid
flowchart TD
    Page["resources/[id]/page.tsx (Server Component)"]
    Action["server/actions/resources.ts"]
    Client["lib/api-client.ts"]
    Types["lib/types/api.ts (Zod スキーマ)"]
    Form["reservations/new/ReservationForm.tsx"]
    NewPage["reservations/new/page.tsx"]
    Page --> Action
    Action --> Client
    Action --> Types
    NewPage --> Form
```

### Existing Files Inventory（本課題に関係するもの）

- `frontend/src/app/(authenticated)/resources/[id]/page.tsx` - リソース詳細。空き照会は今日から 7 日後までをサーバーで取得し、リスト表示する
- `frontend/src/server/actions/resources.ts` - `getAvailabilityAction(id, from, to)` を含む Server Actions
- `frontend/src/lib/types/api.ts` - `AvailabilitySlotSchema`（`reservationId` / `startAt` / `endAt`）
- `frontend/src/app/(authenticated)/reservations/new/page.tsx` - 予約申請ページ。クエリは `resourceId` のみ読む
- `frontend/src/app/(authenticated)/reservations/new/ReservationForm.tsx` - 申請フォーム。`startAt` / `endAt` は `datetime-local` 入力で、初期値は空文字
- `frontend/src/components/ui/` - shadcn/ui のコンポーネント（`button`、`card`、`badge`、`dialog`、`select` 等。カレンダー系はない）
- `frontend/tests/unit/` - Vitest のテスト。MSW のハンドラは `tests/unit/msw/handlers.ts`
- `backend/.../application/ResourceService.java` - `availability()`（占有予約を取得し期間で絞る）
- `backend/.../presentation/ResourceController.java` - `GET /api/resources/{id}/availability`

## Design Patterns

### Server Actions による BFF
- **Location**: `frontend/src/server/actions/`
- **Purpose**: ブラウザからバックエンドを直接呼ばず、トークン付与をサーバー側で行う
- **Implementation**: `createApiClient(getAccessToken)` で Zod スキーマ検証付きのクライアントを作る

### 入力スキーマの分離
- **Location**: `frontend/src/lib/schemas/`
- **Purpose**: `'use server'` ファイルから Zod スキーマを export できない制約への対処

## Critical Dependencies

- **Next.js** 15、**React** 19、**Zod** 3、**React Hook Form** 7、**Zustand** 5（依存に含まれるが `src` での使用はない）
- カレンダー用ライブラリは未導入
