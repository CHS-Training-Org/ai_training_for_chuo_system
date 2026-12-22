# 予約申請フォーム（`/reservations/new`）試験観点一覧

| 項目 | 内容 |
|---|---|
| 対象画面 | 予約申請フォーム（`/reservations/new`） |
| 対象工程 | 結合テスト（E2E） |
| ID 略号 | `RSV-NEW` |
| 参照した仕様書 | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)、[api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec) |
| 作成日 | 2026-12-22 |

この一覧は試験観点のたたき台である。人がレビューして確定させたうえで、試験ケースへ展開する。

## 1. 根拠にした仕様

| # | 仕様の内容 | 記載元 | 区分 |
|---|---|---|---|
| 1 | 予約申請フォームは、一般社員（MEMBER）、承認者（APPROVER）、管理者（ADMIN）のすべてが開ける | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§画面一覧」、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§共通 > 画面アクセス権限」 | 確定 |
| 2 | リソース選択は有効なリソースの一覧から選ぶ。ADMIN 以外には無効なリソースを一覧に出さない | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > UI 要素」、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements#uc-02)「§リソース > UC-02 > RES-02」 | 確定 |
| 3 | リソース詳細から遷移したとき、リソース選択欄にそのリソースが初期値として入る | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > UI 要素」 | 確定 |
| 4 | リソース、開始日時、終了日時、利用目的は必須。参加人数は任意。終了日時は開始日時より後 | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > UI 要素、バリデーション」、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements#uc-03)「§予約 > UC-03 > 入力項目」 | 確定 |
| 5 | 繰り返しは「繰り返さない」（デフォルト）、「毎週」、「毎月」から選ぶ。終了日の入力欄は「毎週」「毎月」のときだけ表示し、必須 | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > UI 要素、バリデーション」 | 確定 |
| 6 | 繰り返しの終了日は、開始日時の日付以降であること | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > バリデーション」、[api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > `POST /api/reservations`（予約申請）> リクエスト」 | 確定 |
| 7 | 毎週は 7 日ごと、毎月は 1 か月ごとに、同じ時刻の予約を作る。毎月は、その月に同じ日がなければ末日に寄せ、2 か月目以降は最初の開始日を基準に計算する。終了日の当日を含め、2 件目以降の所要時間は元の予約と同じ | [api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > `POST /api/reservations`（予約申請）> 繰り返し予約」 | 確定 |
| 8 | 一括で作れるのは最大 20 件。20 件ちょうどは作れる。20 件を超えるときは、1 件も作らず、上限を知らせるメッセージを表示する | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > バリデーション」、[api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > `POST /api/reservations`（予約申請）> 繰り返し予約」 | 確定 |
| 9 | 同じリソースで、承認待ちか承認済みの予約と時間帯が重なると、申請できない。重なりの条件は「既存の開始 < 申請の終了、かつ既存の終了 > 申請の開始」で、端が接するだけでは重ならない。「指定した時間帯は既に予約が入っています」を表示する | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」、[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > バリデーション」 | 確定 |
| 10 | 繰り返しで、1 件でも重複（既存の予約との重複、または生成した予約どうしの重複）があれば、予約は 1 件も作られない | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > バリデーション」、[api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > `POST /api/reservations`（予約申請）> 繰り返し予約」 | 確定 |
| 11 | 承認が不要なリソースの予約は承認済み、承認が必要なリソースの予約は承認待ちになる。繰り返しでも、予約 1 件ごとに同じ扱いになる | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements#uc-03)「§予約 > UC-03 > ステータス初期値」、[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > 申請後フロー」、[api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > `POST /api/reservations`（予約申請）> 繰り返し予約」 | 確定 |
| 12 | 申請に成功すると、マイ予約一覧（`/reservations`）へ移る。繰り返しの申請が成功したときは「N 件の予約を作成しました」を表示する（N は作成した件数） | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > 申請後フロー」 | 確定 |
| 13 | 繰り返しの種類が「繰り返さない」のときは、繰り返しの終了日は無視され、1 件の予約になる | [api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > `POST /api/reservations`（予約申請）> リクエスト」、[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > UI 要素」 | 確定 |
| 14 | 管理者（ADMIN）のリソース選択に、無効なリソースを含めるか。画面仕様書は「有効リソース一覧」と書く一方、要件定義書と API 仕様書は ADMIN には無効なリソースも含むと書く | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > UI 要素」、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements#uc-02)「§リソース > UC-02 > RES-02」、[api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§リソース > `GET /api/resources`（リソース一覧）」 | 矛盾 |

「記載なし」の項目はこの表に入れず、4.2 にだけ書く。

## 2. 試験観点

### 2.1 画面アクセス・認可

| ID | 試験観点 | 仕様根拠 | 備考 |
|---|---|---|---|
| RSV-NEW-VP-001 | 一般社員（MEMBER）でサインインして開くと、予約申請フォームが表示されること | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§共通 > 画面アクセス権限」 | |
| RSV-NEW-VP-002 | 承認者（APPROVER）でサインインして開くと、予約申請フォームが表示されること | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§共通 > 画面アクセス権限」 | |
| RSV-NEW-VP-003 | 管理者（ADMIN）でサインインして開くと、予約申請フォームが表示されること | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§共通 > 画面アクセス権限」 | |

### 2.2 初期表示

| ID | 試験観点 | 仕様根拠 | 備考 |
|---|---|---|---|
| RSV-NEW-VP-004 | 開いた直後は、繰り返しに「繰り返さない」が選ばれていて、繰り返しの終了日の入力欄が表示されていないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > UI 要素」 | |
| RSV-NEW-VP-005 | 一般社員（MEMBER）で開くと、リソース選択の選択肢に有効なリソースが含まれ、無効なリソースが含まれないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > UI 要素」、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements#uc-02)「§リソース > UC-02 > RES-02」 | 前提：無効なリソースを 1 件用意する |
| RSV-NEW-VP-006 | リソース詳細の「このリソースを予約する」から開くと、リソース選択欄に、そのリソースが初期値として選ばれていること | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > UI 要素」 | 前提：有効なリソースの詳細画面から遷移する |
| RSV-NEW-VP-054 | 管理者（ADMIN）で開くと、リソース選択の選択肢に、無効なリソースが含まれないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > UI 要素」に合わせる（RSV-NEW-Q-001 の回答 A）。矛盾する記載元は、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements#uc-02)「§リソース > UC-02 > RES-02」、[api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§リソース > `GET /api/resources`（リソース一覧）」 | 前提：無効なリソースを 1 件用意する |

### 2.3 リソース選択

| ID | 試験観点 | 仕様根拠 | 備考 |
|---|---|---|---|
| RSV-NEW-VP-007 | リソースを選ばずに申請すると、申請できないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > バリデーション」 | |

### 2.4 開始日時・終了日時

| ID | 試験観点 | 仕様根拠 | 備考 |
|---|---|---|---|
| RSV-NEW-VP-008 | 開始日時を入力せずに申請すると、申請できないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > バリデーション」 | |
| RSV-NEW-VP-009 | 終了日時を入力せずに申請すると、申請できないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > バリデーション」 | |
| RSV-NEW-VP-010 | 終了日時を開始日時より前にして申請すると、申請できないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > バリデーション」 | |
| RSV-NEW-VP-011 | 終了日時を開始日時と同じにして申請すると、申請できないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > バリデーション」 | |
| RSV-NEW-VP-012 | 終了日時を開始日時より後にして申請すると、申請できること | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > バリデーション」 | 他の項目は正しく入力し、重なる予約がないこと |

### 2.5 利用目的

| ID | 試験観点 | 仕様根拠 | 備考 |
|---|---|---|---|
| RSV-NEW-VP-013 | 利用目的を入力せずに申請すると、申請できないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > UI 要素」、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements#uc-03)「§予約 > UC-03 > 入力項目」 | |

### 2.6 参加人数

| ID | 試験観点 | 仕様根拠 | 備考 |
|---|---|---|---|
| RSV-NEW-VP-014 | 参加人数を入力せずに申請しても、申請できること | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > UI 要素」、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements#uc-03)「§予約 > UC-03 > 入力項目」 | |

### 2.7 繰り返しの設定

| ID | 試験観点 | 仕様根拠 | 備考 |
|---|---|---|---|
| RSV-NEW-VP-015 | 繰り返しで「毎週」を選ぶと、繰り返しの終了日の入力欄が表示されること | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > UI 要素」 | |
| RSV-NEW-VP-016 | 繰り返しで「毎月」を選ぶと、繰り返しの終了日の入力欄が表示されること | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > UI 要素」 | |
| RSV-NEW-VP-017 | 「毎週」を選んだあとで「繰り返さない」に戻すと、繰り返しの終了日の入力欄が表示されなくなること | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > UI 要素」 | |
| RSV-NEW-VP-018 | 「毎週」を選び、繰り返しの終了日を入力せずに申請すると、申請できないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > バリデーション」 | |
| RSV-NEW-VP-019 | 「毎月」を選び、繰り返しの終了日を入力せずに申請すると、申請できないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > バリデーション」 | |
| RSV-NEW-VP-020 | 繰り返しの終了日を、開始日時の日付の前日にして申請すると、申請できないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > バリデーション」 | |
| RSV-NEW-VP-021 | 繰り返しの終了日を、開始日時と同じ日にして申請すると、申請できること | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > バリデーション」 | 重なる予約がないこと |
| RSV-NEW-VP-022 | 繰り返しの終了日を、開始日時の日付の翌日にして申請すると、申請できること | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > バリデーション」 | 重なる予約がないこと |

### 2.8 繰り返しで作られる予約

| ID | 試験観点 | 仕様根拠 | 備考 |
|---|---|---|---|
| RSV-NEW-VP-023 | 「毎週」で申請すると、開始日と同じ曜日、同じ時刻の予約が、終了日まで 1 週間ごとに作られ、マイ予約一覧に 1 件ずつ並ぶこと | [api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > `POST /api/reservations`（予約申請）> 繰り返し予約」 | マイ予約一覧で、日時を確かめる |
| RSV-NEW-VP-024 | 「毎月」で申請すると、開始日と同じ日、同じ時刻の予約が、終了日まで 1 か月ごとに作られ、マイ予約一覧に 1 件ずつ並ぶこと | [api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > `POST /api/reservations`（予約申請）> 繰り返し予約」 | マイ予約一覧で、日時を確かめる |
| RSV-NEW-VP-025 | 「毎月」で月末の 31 日から始めると、31 日がない月の予約は、その月の末日に作られること | [api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > `POST /api/reservations`（予約申請）> 繰り返し予約」 | 例：1 月 31 日開始なら、2 月は 28 日になる（うるう年を除く） |
| RSV-NEW-VP-026 | 「毎月」で月末の 31 日から始めると、末日に寄せた月の次の月以降も、最初の開始日を基準にするため、31 日がある月は 31 日に作られること | [api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > `POST /api/reservations`（予約申請）> 繰り返し予約」 | 例：1 月 31 日開始なら、3 月は 31 日になる |
| RSV-NEW-VP-027 | 終了日の当日に開始する回の予約も、作られること | [api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > `POST /api/reservations`（予約申請）> 繰り返し予約」 | 例：毎週で、終了日を開始日のちょうど 1 週間後にする |
| RSV-NEW-VP-028 | 次の回の開始日が終了日より後になるとき、その回の予約は作られないこと | [api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > `POST /api/reservations`（予約申請）> 繰り返し予約」 | 例：毎週で、終了日を開始日の 6 日後にすると、1 件だけ作られる |
| RSV-NEW-VP-029 | 2 件目以降の予約の終了日時が、その開始日時に、元の予約の所要時間を足した時刻になっていること | [api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > `POST /api/reservations`（予約申請）> 繰り返し予約」 | マイ予約一覧で、日時を確かめる |
| RSV-NEW-VP-030 | 「毎週」を選んで終了日を入力したあとで「繰り返さない」に戻して申請すると、予約が 1 件だけ作られること | [api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > `POST /api/reservations`（予約申請）> リクエスト」、[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > UI 要素」 | マイ予約一覧で、件数を確かめる |
| RSV-NEW-VP-031 | ちょうど 20 件になる設定で申請すると、20 件の予約が作られること | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > バリデーション」、[api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > `POST /api/reservations`（予約申請）> 繰り返し予約」 | 例：毎週で、終了日を開始日の 19 週後にする。重なる予約がないこと |
| RSV-NEW-VP-032 | 21 件になる設定で申請すると、20 件までしか一括で登録できない旨が表示され、申請できないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > バリデーション」 | 例：毎週で、終了日を開始日の 20 週後にする。表示される文言は、画面仕様書に記載がある |
| RSV-NEW-VP-033 | 21 件になる設定で申請して失敗したとき、予約が 1 件も作られないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > バリデーション」 | マイ予約一覧で、件数が増えていないことを確かめる |

### 2.9 既存の予約との重複

| ID | 試験観点 | 仕様根拠 | 備考 |
|---|---|---|---|
| RSV-NEW-VP-034 | 同じリソースの承認済みの予約と、同じ時間帯で申請すると、「指定した時間帯は既に予約が入っています」が表示され、申請できないこと | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」、[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > バリデーション」 | 前提：承認不要のリソースに、承認済みの予約を 1 件作る |
| RSV-NEW-VP-035 | 同じリソースの承認待ちの予約と、同じ時間帯で申請すると、「指定した時間帯は既に予約が入っています」が表示され、申請できないこと | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」、[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > バリデーション」 | 前提：承認が必要なリソースに、承認待ちの予約を 1 件作る |
| RSV-NEW-VP-036 | 既存の予約の時間帯の内側に収まる時間帯で申請すると、申請できないこと | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」 | |
| RSV-NEW-VP-037 | 既存の予約の時間帯を含む、より長い時間帯で申請すると、申請できないこと | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」 | |
| RSV-NEW-VP-038 | 既存の予約の開始側に一部だけ重なる時間帯で申請すると、申請できないこと | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」 | 申請の終了が、既存の開始より後で、既存の終了より前 |
| RSV-NEW-VP-039 | 既存の予約の終了側に一部だけ重なる時間帯で申請すると、申請できないこと | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」 | 申請の開始が、既存の開始より後で、既存の終了より前 |
| RSV-NEW-VP-040 | 申請の終了日時が既存の予約の開始日時と同じ（端が接するだけ）とき、申請できること | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」 | 重なりの条件が不等号で書かれているため、接するだけでは重ならない |
| RSV-NEW-VP-041 | 申請の開始日時が既存の予約の終了日時と同じ（端が接するだけ）とき、申請できること | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」 | 重なりの条件が不等号で書かれているため、接するだけでは重ならない |
| RSV-NEW-VP-042 | 既存の予約より前の、離れた時間帯で申請すると、申請できること | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」 | |
| RSV-NEW-VP-043 | 既存の予約より後の、離れた時間帯で申請すると、申請できること | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」 | |
| RSV-NEW-VP-044 | 却下された予約と同じ時間帯で申請すると、申請できること | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」 | 前提：同じリソースに、却下された予約を 1 件作る。重なりの対象は、承認待ちと承認済みだけ |
| RSV-NEW-VP-045 | キャンセル済みの予約と同じ時間帯で申請すると、申請できること | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」 | 前提：同じリソースに、キャンセル済みの予約を 1 件作る |
| RSV-NEW-VP-046 | 別のリソースの予約と同じ時間帯で申請すると、申請できること | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」 | 重なりの判定は、同じリソースの中で行う |

### 2.10 繰り返しでの重複

| ID | 試験観点 | 仕様根拠 | 備考 |
|---|---|---|---|
| RSV-NEW-VP-047 | 繰り返しで作る予約のうち、2 件目以降の 1 件が既存の予約と重なるとき、「指定した時間帯は既に予約が入っています」が表示され、申請できないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > バリデーション」、[api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > `POST /api/reservations`（予約申請）> 繰り返し予約」 | 1 件目は重ならず、途中の回だけが重なるようにする |
| RSV-NEW-VP-048 | 同じ申請で、繰り返しの 1 件が既存の予約と重なって失敗したとき、重ならない回の予約も含めて、予約が 1 件も作られないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > バリデーション」、[api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > `POST /api/reservations`（予約申請）> 繰り返し予約」 | マイ予約一覧で、件数が増えていないことを確かめる |
| RSV-NEW-VP-049 | 「毎週」で、所要時間が 1 週間より長いために、繰り返しで作る予約どうしが重なるとき、申請できないこと | [api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > `POST /api/reservations`（予約申請）> 繰り返し予約」 | マイ予約一覧で、予約が作られていないことを確かめる |

### 2.11 申請後の結果と画面遷移

| ID | 試験観点 | 仕様根拠 | 備考 |
|---|---|---|---|
| RSV-NEW-VP-050 | 承認が不要なリソースで、繰り返さずに申請すると、マイ予約一覧へ移り、その予約が承認済みと表示されること | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > 申請後フロー」、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements#uc-04)「§予約 > UC-04」 | |
| RSV-NEW-VP-051 | 承認が必要なリソースで、繰り返さずに申請すると、マイ予約一覧へ移り、その予約が承認待ちと表示されること | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > 申請後フロー」、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements#uc-03)「§予約 > UC-03 > ステータス初期値」 | |
| RSV-NEW-VP-052 | 繰り返しの申請に成功すると、マイ予約一覧へ移り、「N 件の予約を作成しました」が、作成した件数で表示されること | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > 申請後フロー」 | 例：3 件作る設定なら、「3 件の予約を作成しました」 |
| RSV-NEW-VP-053 | 承認が必要なリソースで繰り返して申請すると、作られたすべての予約が、マイ予約一覧で承認待ちと表示されること | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements#uc-03)「§予約 > UC-03 > ステータス初期値」、[api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > `POST /api/reservations`（予約申請）> 繰り返し予約」 | |

## 3. 確認しない観点

| ID | 観点 | 理由 | 補足 |
|---|---|---|---|
| RSV-NEW-EX-001 | 未認証で開くと、サインイン画面へ移ること | 共通の観点で担保 | 画面仕様書に、この画面に固有の記述がない |
| RSV-NEW-EX-002 | 共通のヘッダーとサイドナビが表示されること | 共通の観点で担保 | 全画面で共通のレイアウト |
| RSV-NEW-EX-003 | 各入力欄が表示されること | 確認の必要性が低い | 入力や申請の観点を実行すれば、必ず触れる |
| RSV-NEW-EX-004 | 繰り返しで作った予約を、1 件ずつ変更・キャンセルできること | この画面の対象範囲外 | 操作は、予約詳細と予約編集の画面で行う |
| RSV-NEW-EX-005 | 承認が必要なリソースの繰り返しで、承認者の承認待ち一覧に件数分の予約が並ぶこと | この画面の対象範囲外 | 確認する場所は、承認待ち一覧の画面 |
| RSV-NEW-EX-006 | 無効なリソースの詳細画面で、「このリソースを予約する」が表示されないこと | この画面の対象範囲外 | 表示を決めるのは、リソース詳細の画面 |
| RSV-NEW-EX-007 | 「毎月」で、うるう年の 2 月末の日付が正しく計算されること | 上流のテストで担保済み | 日付の細かな組み合わせは、画面を通さずに単体テストで確かめる方が適切 |
| RSV-NEW-EX-008 | 申請の応答の形が、1 件のときは単一、繰り返しのときは配列になること | 上流のテストで担保済み | 応答の形は画面に現れず、API のテストで確かめる方が適切 |

## 4. 仕様確認事項

### 4.1 仕様の矛盾（要回答）

| ID | 質問 | 回答の選択肢（案） | 影響する観点 | 見た箇所 | 回答 |
|---|---|---|---|---|---|
| RSV-NEW-Q-001 | 管理者（ADMIN）でフォームを開いたとき、リソース選択の選択肢に無効なリソースを含めるか | A. 含めない（画面仕様書の記述に合わせる）／B. 含める（要件定義書と API 仕様書の記述に合わせる） | A なら「ADMIN で開くと、リソース選択の選択肢に、無効なリソースが含まれないこと」／B なら「ADMIN で開くと、リソース選択の選択肢に、無効なリソースも含まれること」 | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > UI 要素」と、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements#uc-02)「§リソース > UC-02 > RES-02」、[api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§リソース > `GET /api/resources`（リソース一覧）」 | A. 含めない（画面仕様書の記述に合わせる） |

### 4.2 仕様に書かれていない点（回答不要）

ここに挙げた点は、期待結果を仕様から決められないため、観点にしない。

- 過去の日時や、営業時間外の日時で申請できるか（[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > バリデーション」に記載なし）
- 1 回の予約の最長時間、最短時間（[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements#uc-03)の入力項目に記載なし）
- 利用目的の文字数の上限を超えたときの画面の扱い（[api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)に 255 文字以内とあるが、[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)の「バリデーション」に記載なし）
- 参加人数に 0 や負の数を入れたときの画面の扱い、定員との関係（[api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)に 1 以上とあるが、[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)の「バリデーション」に記載なし）
- 繰り返さない申請が成功したときに、メッセージを表示するか（[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > 申請後フロー」は繰り返しの場合だけ記載）
- 申請が失敗したあとで、入力した内容がフォームに残るか（[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new`」に記載なし）
- 「申請する」を続けて押したときの扱い（二重送信の防止）（[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)に記載なし）
- 通信に失敗したときの画面の動き（[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)に記載なし）
- `resourceId` が存在しない、または無効なリソースのものだったときの初期値の扱い（[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > UI 要素」の注記に記載なし）
- 有効なリソースが一覧の 1 ページ分（既定は 20 件）を超えるとき、選択肢にすべて出るか（[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)、[api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§リソース > `GET /api/resources`（リソース一覧）」に、選択肢での扱いの記載なし）
- 承認が必要なリソースで、承認者がいないときに、画面に何が表示されるか（[api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > `POST /api/reservations`（予約申請）> レスポンス」にエラーの定めはあるが、[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)に表示の記載なし）
- 繰り返しの予約どうしが、端で接するだけ（所要時間がちょうど 1 週間）のとき、重複とみなすか（[api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > `POST /api/reservations`（予約申請）> 繰り返し予約」に、生成した予約どうしの重なりの条件の記載なし）
- 日時の入力単位とタイムゾーン（[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > `/reservations/new` > UI 要素」に記載なし）

## 5. 集計

| 区分 | 件数 |
|---|---|
| 試験観点 | 54 |
| 確認しない観点 | 8 |
| 仕様の矛盾（要回答） | 1 |
| 仕様に書かれていない点 | 13 |
