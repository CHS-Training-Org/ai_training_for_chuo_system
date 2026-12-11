# Frontend Components（csv-export）

## コンポーネント階層

```mermaid
flowchart TD
    L["admin/layout.tsx ADMIN ガード 既存"] --> P["admin/reports/page.tsx Server Component"]
    P --> F["ネイティブ GET フォーム"]
    F -->|GET| RH["api/reports/reservations/csv/route.ts"]
    RH -->|Bearer JWT| BE["BE GET /api/reports/reservations/csv"]
    N["layout/nav-items.ts"] -->|帳票出力 リンク| P
```

## 1. `src/app/(authenticated)/admin/reports/page.tsx`（Server Component、状態なし）

- 見出し: 「帳票出力」。説明: 予約一覧を CSV でダウンロードする。
- フォーム: `<form method="GET" action="/api/reports/reservations/csv">`。JavaScript・Zustand・React Hook Form は使わない（Q5=A）。
- 入力欄（shadcn/ui の `Input`・`Label`・`Button` を使う）:

| 欄 | `name` | 種類 | 既定値 | 規則 |
|---|---|---|---|---|
| 開始日（から） | `from` | `type="date"` | 空 | 任意 |
| 開始日（まで） | `to` | `type="date"` | 空 | 任意。入力は `yyyy-MM-dd` |
| ステータス | `status`（複数） | `type="checkbox"` ×4 | 4 つともチェック | 値は `PENDING` `APPROVED` `REJECTED` `CANCELLED`。ラベルは `RESERVATION_STATUS_LABELS` を使う。DRAFT は出さない（Q4=A） |

- ボタン: 「CSV ダウンロード」（`type="submit"`）。
- 補足文: 「期間は予約の開始日で絞り込みます。ステータスを選ばない場合は、ドラフトを除くすべてが対象です。」
- 空の `from`・`to`（空文字）は、フォーム送信でクエリに `from=&to=` として付く。Route Handler で空文字を「未指定」として捨てる（BR-8.1）。
- ラベルは `src/lib/labels.ts` から取り込む。重複定義しない。
- 画面検証: ブラウザの `type="date"` による形式の保証のみ。`from > to` は BE が 400 を返す（Q5=A のトレードオフ。エラー JSON はダウンロード先のタブに出る）。

## 2. `src/app/api/reports/reservations/csv/route.ts`（Route Handler、GET）

1. `getAccessToken()`（`src/lib/session.ts`）で JWT を取得。なければ 401 `{code:"UNAUTHORIZED", message}`。
2. `request.nextUrl.searchParams` から `from`・`to`（空文字は除く）と `status`（複数）を取り出し、BE の URL を組み立てる。`BACKEND_URL`（既定 `http://localhost:8080`）+ `/api/reports/reservations/csv`。
3. `fetch(url, { headers: { Authorization: "Bearer <token>" }, cache: "no-store" })`。
4. `new Response(res.body, { status: res.status, headers })`。`headers` は `Content-Type`、`Content-Disposition`、`Cache-Control: no-store` のみを引き継ぐ。
5. `fetch` が例外なら 502 `{code:"BAD_GATEWAY", message}`。

`api-client.ts` は JSON 専用のため使わない。BE URL の組み立てだけ、`api-client.ts` の `BACKEND_URL` の規約（サーバー側は `process.env.BACKEND_URL`）に合わせる。

## 3. `src/components/layout/nav-items.ts`

- `ADMIN_ITEMS` に `{ label: "帳票出力", href: "/admin/reports" }` を追加する（「ユーザー管理」の後）。
- `tests/unit/layout/` の既存テスト（ADMIN のナビ項目の期待値）を更新する。MEMBER / APPROVER には表示されないことも確認する。

## 4. API 統合点

| コンポーネント | 使う API |
|---|---|
| フォーム | Route Handler `GET /api/reports/reservations/csv`（同一オリジン） |
| Route Handler | BE `GET /api/reports/reservations/csv` |

## 5. テスト（Vitest）

- Route Handler: トークンなし → 401。`from`・`to`・`status` が転送される。空文字と許可外のクエリは転送されない。BE の 200 のとき `Content-Disposition` が引き継がれる。BE の 403 のとき 403 と本文がそのまま返る。`fetch` の例外で 502。
- `nav-items`: ADMIN のみ「帳票出力」がある。
- ページ: 4 つのチェックボックスが初期状態でチェックされ、DRAFT がない（`@testing-library/react` を使っていればレンダリングテスト、なければ省略して E2E の手動確認に回す）。
