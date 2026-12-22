# 要件定義書: 繰り返し予約

## Intent Analysis

- **User Request**: 予約申請フォームに繰り返しパターン（毎週・毎月）の入力 UI を追加し、1 回の操作で複数の予約を一括作成できるようにしたい（課題シート `docs-next/docs/spec/enhancements/intermediate/recurring-reservation.md`、Issue #31）
- **Request Type**: Enhancement（UC-03 予約申請の拡張）
- **Scope Estimate**: Multiple Components（DB スキーマ、backend、frontend、spec）
- **Complexity Estimate**: Moderate から Complex（スキーマ拡張、一括作成と全件ロールバック、API の応答の形の変更、UI の追加）
- **Requirements Depth**: Standard
- **Input**: 課題シートの要件 RSV-01〜05 と受入条件、Reverse Engineering の成果物、`requirement-verification-questions.md` と `requirement-clarification-questions.md` への回答
- **注記（推定工数）**: 課題シートは 1〜2 日、Issue は 1 週間以上と記載があり、食い違っている。進め方への影響は、実行計画で扱う。

## 確認した決定事項（質問への回答）

| # | 論点 | 決定 |
|---|---|---|
| Q1 | 要件定義書（`requirements.md`）への反映 | 更新しない（課題シートの影響範囲どおり）。この文書では、番号の重複を避けて FR-xx を使い、課題シートの RSV との対応を併記する |
| Q2 | 終了日の扱い | 終了日の当日を含める |
| Q3 | 毎月で、日付が存在しない月 | その月の末日に寄せる。2 か月目以降は、毎回、最初の開始日を基準に計算する（追加確認で確定。1 月 31 日なら、2 月 28 日、3 月 31 日、4 月 30 日） |
| Q4 | 一括で作れる件数の上限 | 20 件まで（それを超えたら 422 `VALIDATION_ERROR`） |
| Q5 | 承認が必要なリソース | 既存のとおり、予約 1 件ごとに承認ステップを作る（承認は 1 件ずつ） |
| Q6 | `POST /api/reservations` の応答の形 | 「繰り返さない」のときは従来どおり単一のオブジェクト、繰り返しのときだけ配列で返す |
| Q7 | 一括で扱う操作 | 含めない（一括変更、一括キャンセル、一括承認、シリーズ単位の表示は対象外） |
| Q8〜Q10 | 拡張ルール | Security Baseline、Resiliency Baseline、Property-Based Testing は、いずれも適用しない |

## Functional Requirements

課題シートの要件 ID（RSV-01〜05）は、要件定義書の既存の RSV-01〜07（予約一覧・編集・キャンセルの要件）と番号が重なるため、ここでは FR-xx を使う。

| ID | 要件 | 出典 |
|---|---|---|
| FR-01 | `reservations` テーブルに、繰り返しの種類（`recurrence_type`。`NONE` / `WEEKLY` / `MONTHLY`）と、繰り返しの終了日（`recurrence_until`）のカラムを、Flyway の新しいマイグレーション（`V002`）で追加する。既存のデータは、`recurrence_type = NONE`、`recurrence_until` は null になり、影響を受けない | RSV-01 |
| FR-02 | `POST /api/reservations` は、任意のパラメータ `recurrenceType`（`NONE` / `WEEKLY` / `MONTHLY`。未指定は `NONE`）と `recurrenceUntil`（日付）を受け付ける | RSV-02 |
| FR-03 | `WEEKLY` のとき、開始日時から 7 日ごとに、同じ曜日・同じ時間帯の予約を、終了日の当日を含めて、一括で作る | RSV-02、受入条件 |
| FR-04 | `MONTHLY` のとき、開始日時から 1 か月ごとに、同じ日・同じ時間帯の予約を、終了日の当日を含めて、一括で作る。その月に同じ日がない場合は、その月の末日に寄せる。2 か月目以降の日付は、毎回、最初の開始日を基準に計算する（1 月 31 日なら、2 月 28 日、3 月 31 日、4 月 30 日） | RSV-02、Q3 |
| FR-05 | 一括で作る予約は、最大 20 件とする。生成件数が 20 件を超える場合は、予約を作らず、422 `VALIDATION_ERROR` を返す | Q4 |
| FR-06 | 一括で作った予約は、それぞれ独立した予約として管理される。予約一覧に個別に表示され、それぞれ、詳細の確認、変更、キャンセルができる | RSV-03、受入条件 |
| FR-07 | 一括作成のとき、生成した予約のうち 1 件でも重複（既存の `checkConflict` の判定）が検出された場合は、全件を作らずにロールバックし、409 `RESERVATION_CONFLICT` を返す。生成した予約どうしが重複する場合も、同様に扱う | RSV-04、受入条件 |
| FR-08 | 承認が必要なリソース（`requires_approval = true`）では、生成した予約の 1 件ごとに、承認ステップを作る（既存の仕組みのまま。承認・却下は 1 件ずつ行う） | Q5 |
| FR-09 | 応答は、「繰り返さない」のときは、従来どおり、単一の予約のオブジェクトを `201 Created` で返す。繰り返しのときは、作成した予約の配列を、開始日時の昇順で、`201 Created` で返す。配列の各要素は、従来の予約のオブジェクトと同じ形である | Q6、受入条件 |
| FR-10 | 「繰り返さない」（デフォルト）を選んだ場合は、従来どおり、1 件の予約として登録される。従来の処理（日時の検証、重複チェック、ステータス決定、承認ステップの作成）は変わらない | 受入条件 |
| FR-11 | 予約申請フォーム（`/reservations/new`）に、繰り返しパターンの入力欄（「繰り返さない」「毎週」「毎月」）と、繰り返し終了日の入力欄を追加する。「繰り返さない」が選ばれているときは、終了日の入力欄を表示しない | RSV-05 |
| FR-12 | 繰り返しを選んだときは、終了日を必須とし、終了日は、開始日時の日付以降でなければならない（満たさない場合は、フォームで入力エラーを表示し、API は 422 `VALIDATION_ERROR` を返す） | 導出 |
| FR-13 | 重複で全件ロールバックされたときは、フォームに、重複のエラーメッセージを表示する（既存の重複のメッセージと同じ扱い）。件数の上限を超えたときも、エラーメッセージを表示する | 受入条件、Q4 |
| FR-14 | 実装より先に、`er-diagram.md`（`reservations` の新しいカラム）、`api-spec.md`（`POST /api/reservations` の繰り返しパラメータと、応答の形）、`screen-spec.md`（`/reservations/new` の繰り返し入力欄）を更新する | 課題シートの影響範囲、Spec-first |
| FR-15 | 繰り返し生成のロジックに対応する単体テストを、backend に追加する。既存のテスト（`ReservationServiceTest`、`ReservationControllerTest` など）は、引き続き pass する | 受入条件 |

## Non-Functional Requirements

| ID | 要件 |
|---|---|
| NFR-01 | 互換性: 繰り返しのパラメータは任意で、未指定のときの動作は従来と変わらない。ただし、繰り返しのときの応答の形（配列）は新しい。frontend の予約のスキーマと `createReservationAction` は、単一と配列の両方を扱えるようにする |
| NFR-02 | 原子性: 一括作成（予約の保存と承認ステップの作成）は、1 つのトランザクションで行い、途中で例外が出れば、全件をロールバックする |
| NFR-03 | 排他: 同一リソースへの並行申請は、既存のリソース行の悲観ロックで直列化する。一括作成でも、重複チェックの前に、ロックを取得する |
| NFR-04 | 性能: 一括作成は最大 20 件。重複チェックの方式（全件チェックしてから保存するか、1 件ずつか）は、設計のステージで決める |
| NFR-05 | マイグレーションの検証: backend のテストは、H2 で `create-drop` のため、Flyway のマイグレーションの SQL は、テストで実行されない。`V002` は、PostgreSQL で実際に実行して、既存データへの影響がないことを確認する。エンティティのカラムの名前・型・NULL 可否は、`V002` と一致させる（本番は `ddl-auto: validate`） |
| NFR-06 | 保守性: 4 レイヤーの責務分担を守る。日付の生成は `java.time` を使い、他の処理から切り離して、単体で検証できる形にする。テスト命名は `methodName_condition_expectedBehavior`（ADR-018）に従う |
| NFR-07 | 品質: `./gradlew test`、`spotlessCheck`、`checkstyleMain`、`pnpm test`、`pnpm lint`、`pnpm format:check` が通る |
| NFR-08 | 拡張ルール: Security Baseline、Resiliency Baseline、Property-Based Testing は適用しない（Q8〜Q10） |

## 前提（承認時に確認してほしい点）

質問では決まっていないが、要件を成り立たせるために置いた前提。違うものがあれば、承認前に伝えてほしい。

1. **終了日の型**: `recurrenceUntil` は、時刻のない日付（`LocalDate`）とする。
2. **繰り返し 2 件目以降の時間帯**: 開始日時の時刻はそのままで、終了日時は、開始日時に、最初の予約の所要時間（終了日時から開始日時を引いた長さ）を足した時刻とする。
3. **「繰り返さない」で `recurrenceUntil` が指定された場合**: 無視する（保存せず、null のままにする）。エラーにはしない。
4. **終了日が、最初の開始日より前の場合**: 422 `VALIDATION_ERROR`（FR-12）。終了日が開始日と同じ日なら、予約は 1 件だけ作られる。
5. **生成した予約どうしの重複**: 予約の所要時間が、繰り返しの間隔（週なら 7 日、月なら 1 か月）以上のときに起こりうる。この場合も、全件ロールバックして 409 とする（FR-07）。
6. **保存する繰り返しの設定**: 一括で作る予約のすべてに、同じ `recurrence_type` と `recurrence_until` を保存する（課題シートの RSV-01）。同じ繰り返しの予約を、グループとして識別する仕組み（`series_id` や別のテーブル）は、今回の要件に含めない（Q7 の決定）。導入するかは、設計のステージで判断する。

## 対象外

- 一括変更、一括キャンセル、一括承認・却下、シリーズ単位の表示（Q5、Q7）
- 繰り返しの設定を、作成後に変更すること
- 毎日、隔週、祝日・休日のスキップなど、毎週・毎月以外の繰り返し
- 予約の下書き保存（別課題 `reservation-draft.md`。競合する課題のため、並行着手しない）
- `reservation_series` テーブルや `series_id` の導入の判断（設計のステージで扱う）

## 影響を受ける既存コード（Reverse Engineering の成果物より）

- DB: `backend/src/main/resources/db/migration/`（新規 `V002`）
- backend: `Reservation`、`ReservationRepository`、`ReservationService`（`create`）、`ReservationController`、`CreateReservationRequest`、`ReservationResponse`
- frontend: `reservations/new/ReservationForm.tsx`、`lib/schemas/reservation.ts`、`server/actions/reservations.ts`、`lib/types/api.ts`
- テスト: `ReservationServiceTest`、`ReservationControllerTest`、`reservations.test.ts`
- 仕様: `er-diagram.md`、`api-spec.md`、`screen-spec.md`
