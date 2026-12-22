# Unit Test Execution

## Run Unit Tests

### 1. Execute All Unit Tests
```bash
# backend（Mockito の単体テストと、H2 を使った Controller の結合テストを含む）
cd backend && ./gradlew cleanTest test

# frontend（Vitest + MSW + Testing Library）
cd frontend && pnpm test
```
`cleanTest` は、前回の結果の再利用（`UP-TO-DATE`）を避けて、テストを実際に実行するために付ける。

### 2. 本件で追加・変更したテスト
| ファイル | 内容 |
|---|---|
| `backend/.../domain/ReservationTest.java`（新規、7 件） | `withRecurrence` の規則（`NONE` のとき終了日を消す、種類が null のとき `NONE`、毎週・毎月は保持、同じインスタンスを返す、ほかのフィールドを変えない） |
| `backend/.../application/RecurrenceScheduleGeneratorTest.java`（新規、20 件） | 毎週、毎月、月末寄せ（うるう年を含む）、終了日の境界、所要時間の維持、20 件ちょうどと 21 件、遠い未来の終了日、不正な引数 |
| `backend/.../application/ReservationServiceTest.java`（変更） | `createRecurring`（16 件）: 件数分の保存、設定の保存、月末寄せ、承認ステップ、既存予約との重複で保存なし、生成した時間帯どうしの重複、終了日の不正、上限、承認者不在 |
| `backend/.../presentation/ReservationControllerTest.java`（変更、34 件） | H2 の結合テスト: `NONE`、毎週の配列、設定の保存、月末寄せ、承認が必要なリソース、重複で 409 かつ 1 件も作られない、上限で 422、終了日の不正、不明な種類、未認証、予約ごとの独立したキャンセル |
| `frontend/tests/unit/server/actions/reservations.test.ts`（変更、22 件） | 繰り返しの送信内容、`NONE` のとき項目を送らない、配列と単一の応答、422 と 409 を値（`{ ok: false }`）で返すこと、想定外のエラー（500、401）は例外として投げること |
| `frontend/tests/unit/reservations/ReservationForm.test.tsx`（新規、15 件） | 入力欄の表示と非表示、検証、送信内容、成功後のメッセージ、エラー表示 |

### 3. 結果の確認
- **Expected**: backend 197 件、frontend 119 件（13 ファイル）が、すべて pass（失敗 0）
- **Test Coverage**: カバレッジの計測は設定されていない
- **Test Report Location**: backend は `backend/build/test-results/test/`（XML）と `backend/build/reports/tests/test/`、frontend は標準出力

### 4. テストが失敗したとき
1. 失敗したテスト名と、アサーションの差分を確認する
2. 日付の生成の失敗は `RecurrenceScheduleGenerator`、一括作成の失敗は `ReservationService.createRecurring`、画面の失敗は `ReservationForm` と `RecurrenceFields` を疑う
3. 修正して、同じコマンドで再実行する

### 5. 「処理を取り消したらテストが失敗するか」の確認（任意）
追加したテストが、実際に処理の欠落を検出できるかを、処理を一時的に壊して確かめる方法。frontend では、次の 6 通りを実施し、すべてで失敗することを確認した（元に戻すと pass）。
- `RecurrenceFields` を組み込まない
- 成功後のメッセージを出さない
- `VALIDATION_ERROR` の分岐を外す
- 終了日の必須の検証を外す
- 終了日が開始日以降の検証を外す
- Server Action が、`NONE` でも繰り返しの項目を送る
