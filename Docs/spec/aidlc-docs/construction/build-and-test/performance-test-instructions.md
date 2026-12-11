# Performance Test Instructions（csv-export）

**位置づけ**: 任意の手動確認（NFR-P3）。CI の自動性能テストはない。数値の合否基準も設けていない（要件 Q3=A）。設計上の性質「出力件数によらず、メモリは 1 ページ（500 件）分で頭打ち」を確かめるためのもの。

## 準備（開発 DB に 10 万件を投入）
> 開発 DB のデータを増やす。終了後に必ず削除する。共有の DB では実行しない。

```bash
docker compose -f .devcontainer/docker-compose.yml exec postgres \
  psql -U bookflow -d bookflow -c "
INSERT INTO reservations (id, resource_id, requester_id, start_at, end_at, purpose, status, created_at, updated_at)
SELECT gen_random_uuid(),
       (SELECT id FROM resources ORDER BY id LIMIT 1),
       (SELECT id FROM users ORDER BY id LIMIT 1),
       TIMESTAMP '2030-01-01 00:00:00' + (g * INTERVAL '1 minute'),
       TIMESTAMP '2030-01-01 00:30:00' + (g * INTERVAL '1 minute'),
       'perf-test-' || g, 'APPROVED', now(), now()
FROM generate_series(1, 100000) AS g;"
```
`gen_random_uuid()` は PostgreSQL 13 以降で使える。使えない場合は `uuid_generate_v4()` に置き換える。

## 実行
```bash
# 1) ヒープを小さく絞って BE を起動（メモリが件数に依存しないことの確認）
cd backend && JAVA_TOOL_OPTIONS="-Xmx256m" ./gradlew bootRun --args="--server.port=8081"

# 2) ADMIN のトークンで全件（2030 年の 10 万件）を取得し、時間とサイズを測る
curl -s -o /dev/null -w "time=%{time_total}s size=%{size_download}B http=%{http_code}\n" \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  "http://localhost:8081/api/reports/reservations/csv?from=2030-01-01&to=2030-12-31"
```
`$ADMIN_TOKEN` は cognito-local の `InitiateAuth`（`frontend/src/server/actions/dev-auth.ts` と同じ手順）で取得する。

## 判定
- 期待: `http=200`、`OutOfMemoryError` が出ない、ダウンロードが完了する（行数は 100001 行 = ヘッダ + 10 万件）
- 目安として記録する: 所要時間、ファイルサイズ、BE の最大ヒープ（`jcmd <pid> GC.heap_info` など）
- 取得した件数を確認: `curl ... | wc -l`

## 後片付け（必須）
```bash
docker compose -f .devcontainer/docker-compose.yml exec postgres \
  psql -U bookflow -d bookflow -c "DELETE FROM reservations WHERE purpose LIKE 'perf-test-%';"
```
