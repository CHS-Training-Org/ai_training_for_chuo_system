# Component Methods: 繰り返し予約

メソッドの形（シグネチャ）と、目的、入出力の型だけを定義する。日付の生成規則、20 件の上限の判定、重複判定の順序などの詳細な業務ルールは、Functional Design で決める。

## backend

### RecurrenceScheduleGenerator（application、静的メソッドだけの final クラス）
| メソッド | 目的 | 入力 | 出力 |
|---|---|---|---|
| `static List<ReservationPeriod> generate(RecurrenceType type, LocalDateTime startAt, LocalDateTime endAt, LocalDate until)` | 繰り返しの種類と、最初の予約の時間帯、終了日から、生成する予約の時間帯の一覧を、開始日時の昇順で返す | 種類（`WEEKLY` / `MONTHLY`）、最初の予約の開始日時と終了日時、繰り返しの終了日 | 時間帯の一覧（最初の予約を含む） |

- `ReservationPeriod` は、`startAt` と `endAt` を持つ record（`RecurrenceScheduleGenerator` の入れ子、または同じパッケージ）。
- 状態を持たず、例外の種類や、上限の判定の置き場所は、Functional Design で決める。

### RecurrenceType（domain、列挙）
- 値: `NONE`、`WEEKLY`、`MONTHLY`

### Reservation（domain）
| メソッド | 目的 | 変更 |
|---|---|---|
| `static Reservation create(Resource, User, LocalDateTime startAt, LocalDateTime endAt, String purpose, Integer attendeesCount, ReservationStatus)` | 予約を 1 件作る | 変更なし（既存。繰り返さない予約は、`recurrenceType = NONE` になる） |
| `Reservation withRecurrence(RecurrenceType, LocalDate recurrenceUntil)` | 作成直後に、繰り返しの設定を付ける（`create(...).withRecurrence(...)` の形で使う） | 新規（Application Design の Q4 は、オーバーロードだったが、引数が 9 個になり、Checkstyle の警告が出るため、実装の段階で変更した。2026-12-22） |
| `RecurrenceType getRecurrenceType()`、`LocalDate getRecurrenceUntil()` | 繰り返しの設定の参照 | 新規 |

### ReservationService（application）
| メソッド | 目的 | 入力 | 出力 | 変更 |
|---|---|---|---|---|
| `ReservationResponse create(CreateReservationRequest req, User requester)` | 予約を 1 件作る（繰り返さない） | 申請の入力、申請者 | 作った予約 1 件 | 変更なし |
| `List<ReservationResponse> createRecurring(CreateReservationRequest req, User requester)` | 繰り返しの予約を一括で作る。1 件でも重複があれば、全件をロールバックする | 申請の入力（`recurrenceType` が `WEEKLY` / `MONTHLY`）、申請者 | 作った予約の一覧（開始日時の昇順） | 新規 |

### ReservationController（presentation）
| メソッド | 目的 | 変更 |
|---|---|---|
| `POST /api/reservations`（Java のメソッドは、既存の `create`） | `recurrenceType` が未指定または `NONE` なら `create`、`WEEKLY` / `MONTHLY` なら `createRecurring` を呼ぶ。応答は、前者は単一、後者は配列。どちらも `201 Created` | 変更（振り分けの追加。戻り値の型は、単一と配列の両方を返せるものにする。具体的な型は、Functional Design で決める） |

### CreateReservationRequest（presentation の DTO、record）
- 追加するフィールド: `RecurrenceType recurrenceType`（任意）、`LocalDate recurrenceUntil`（任意）
- 検証（繰り返しのときは終了日が必須、終了日は開始日以降）の置き場所は、Functional Design で決める。

## frontend

### RecurrenceFields（Client Component）
- **Props（概念）**: フォームの制御オブジェクト（`react-hook-form` の `control` など）
- **出力**: 繰り返しの種類の選択欄と、終了日の入力欄（種類が「繰り返さない」以外のときだけ表示）

### createReservationAction（Server Action）
- **シグネチャ（概念）**: `createReservationAction(input: CreateReservationInput): Promise<CreateReservationOutcome>`（`{ ok: true, data: 単一または配列 }` または `{ ok: false, code, message }`）
- 入力に、`recurrenceType` と `recurrenceUntil` を追加する。成功の `data` は、単一または配列のまま返す（Q5）。
- **変更（動作確認の指摘による。2026-12-22）**: 想定内の業務エラー（重複 409、20 件の上限超過・設定の不正 422）は、例外ではなく `{ ok: false, code, message }` で返す。Server Action で投げた例外は、ブラウザ側で元の型（`ApiClientError`）のまま受け取れず、エラー画面になるため。

### 応答のスキーマ（`lib/types/api.ts`）
- 追加: 単一または配列を検証する union のスキーマ（名前は Functional Design で決める）
- 既存の `ReservationResponseSchema`: 変更なし
