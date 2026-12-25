# Build and Test Summary

## Build
| 対象 | 結果 |
|---|---|
| spotlessCheck / checkstyleMain | 成功（未変更の ReservationRepository に命名の警告） |
| pnpm lint / format:check / build | 成功 |
| ドキュメントサイト | 未実施。docs コンテナが `npm ci` の EUSAGE（package-lock.json が見つからない）で再起動を繰り返している |

## Test
| 対象 | 結果 |
|---|---|
| backend（`./gradlew test`） | 137 件成功 |
| frontend（Vitest） | 90 件成功（lint と format:check も再実行して成功） |
| 実 PostgreSQL の API（読み取りのみ） | 名称一致、全角空白の除去、空白のみ、`%` `_` `\`、カテゴリ・期間との AND、4k/4K、2 ページ目の指定が期待どおり |
| 画面の描画（HTTP で取得） | keyword の入力欄への反映、絞り込み結果、0 件表示が期待どおり |
| フォームの送信処理 | コンポーネントテスト 3 件で確認（push の URL を検証） |
| 実ブラウザでの操作 | 未実施。Playwright のブラウザが未インストール |
| Playwright E2E | 未実施 |
| Performance | 対象外（性能要件なし） |

## 受入条件
| 受入条件 | 状況 |
|---|---|
| 名称か説明に含むものだけ表示 | API と描画で確認 |
| 空にして「絞り込む」と解除 | コンポーネントテストで確認（実ブラウザは未確認） |
| カテゴリ・期間と AND | テストと API で確認 |
| 未指定なら既存と同じ | テストで確認 |
| 既存テストが pass | 成功（ResourceServiceTest はモック設定と引数を変更） |
| ユニットテストを追加 | 追加済み |
