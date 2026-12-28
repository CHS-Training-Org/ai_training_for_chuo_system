# Unit Test Execution

```bash
cd backend && ./gradlew test
cd frontend && pnpm test
```

- 期待値：バックエンド 150 件（下記の結合テストを含む）、フロントエンド 83 件がすべて成功する
- レポート：`backend/build/reports/tests/test/index.html`

## PBT（PBT-08）

`./gradlew test` に含まれ、CI（`CI Backend`）でも実行される。`*PropertyTest` の標準出力に `seed = <値>` が出る。
失敗したときは、そのシードを `@Property(seed = "<値>")` として一時的に付けて再現する。
手元の `backend/.jqwik-database` は前回の失敗を先に試すので、シードだけの再現を確かめるときは削除する。
