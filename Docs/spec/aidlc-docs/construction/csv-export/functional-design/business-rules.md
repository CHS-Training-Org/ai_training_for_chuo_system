# Business Rules: csv-export

| ID | ルール |
|---|---|
| BR-01 | アクセスは ADMIN のみ。MEMBER・APPROVER は 403（`FORBIDDEN`）、未認証は 401 |
| BR-02 | `from` / `to` は `yyyy-MM-dd`。`start_at` が `from` の 00:00 以上、`to` の翌日 00:00 未満の予約が対象 |
| BR-03 | `from > to` は 400 `VALIDATION_ERROR`。片方だけの指定は許可 |
| BR-04 | `status` は複数指定可（`?status=PENDING&status=APPROVED`）。未指定なら全ステータス |
| BR-05 | 並びは `start_at` 昇順、同一なら `id` 昇順 |
| BR-06 | ページネーションなし。条件に合う全件を出す |
| BR-07 | 該当 0 件でもヘッダ行のみの CSV を 200 で返す |
| BR-08 | 文字コードは UTF-8、先頭に BOM。区切りはカンマ、改行は CRLF（行末にも CRLF） |
| BR-09 | エスケープ（RFC 4180）: 値にカンマ・ダブルクォート・改行（CR / LF）を含む場合は全体をダブルクォートで囲み、内部の `"` は `""` にする |
| BR-10 | CSV インジェクション対策: 値が `=` `+` `-` `@` `TAB` `CR` のいずれかで始まる場合、先頭に `'` を付ける（全列に適用。ID・日時は該当しない） |
| BR-11 | null は空文字にする（`purpose` は NOT NULL だが防御的に扱う） |
| BR-12 | ファイル名は `reservations_yyyyMMdd.csv`（実行日） |
