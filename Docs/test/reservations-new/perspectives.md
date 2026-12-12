# 予約申請フォーム（`/reservations/new`）試験観点一覧

| 項目 | 内容 |
|---|---|
| 対象画面 | 予約申請フォーム（`/reservations/new`） |
| 対象工程 | 結合テスト（E2E） |
| ID 略号 | `RSV-NEW` |
| 参照した仕様書 | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)、[api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)、[er-diagram.md](http://localhost:8000/ai_training_for_chuo_system/spec/er-diagram) |
| 作成日 | 2026-12-12 |

この一覧は試験観点のたたき台である。人がレビューして確定させたうえで、試験ケースへ展開する。

## 1. 根拠にした仕様

| # | 仕様の内容 | 記載元 | 区分 |
|---|---|---|---|
| 1 | 予約申請フォームは MEMBER、APPROVER、ADMIN のすべてのロールが開ける | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§共通 > 画面アクセス権限」、[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§画面一覧 > #4」 | 確定 |
| 2 | リソース詳細から `?resourceId={id}` 付きで遷移すると、リソース選択欄にそのリソースが初期値として設定される | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new」 | 確定 |
| 3 | リソース選択欄の選択肢は有効なリソースの一覧である。リソース一覧は有効なリソースだけを表示する（ADMIN を除く） | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > UI 要素」、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§リソース > RES-02」 | 確定 |
| 4 | ADMIN で開いたとき、リソース選択欄の選択肢に無効なリソースが含まれるかどうか | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > UI 要素」と、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§リソース > RES-02」、[api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§リソース > GET /api/resources」 | 矛盾 |
| 5 | リソース、開始日時、終了日時、利用目的は必須で、参加人数は任意である | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > UI 要素、バリデーション」、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements#uc-03)「§予約 > UC-03 > 入力項目」 | 確定 |
| 6 | 終了日時は開始日時より後でなければならない | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > バリデーション」、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements#uc-03)「§予約 > UC-03 > 入力項目」 | 確定 |
| 7 | 利用目的は 255 文字以内である | [api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > POST /api/reservations > リクエストフィールド」、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements#uc-03)「§予約 > UC-03 > 入力項目」、[er-diagram.md](http://localhost:8000/ai_training_for_chuo_system/spec/er-diagram)「§reservations」 | 確定 |
| 8 | 参加人数は 1 以上である | [api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > POST /api/reservations > リクエストフィールド」 | 確定 |
| 9 | 同じリソースで、承認待ちまたは承認済みの予約と時間帯が重なる申請は拒否される。重なりは「既存の開始 < 新規の終了」かつ「既存の終了 > 新規の開始」で判定し、端が接するだけでは重ならない | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」、[er-diagram.md](http://localhost:8000/ai_training_for_chuo_system/spec/er-diagram)「§reservations」 | 確定 |
| 10 | 時間帯が重なったとき、「指定した時間帯は既に予約が入っています」と表示される | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > バリデーション」 | 確定 |
| 11 | 申請に成功するとマイ予約一覧へ遷移する。承認不要のリソースは承認済み、承認が必要なリソースは承認待ちになる | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > 申請後フロー」、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements#uc-03)「§予約 > UC-03 > ステータス初期値」 | 確定 |

「記載なし」の項目はこの表に入れず、4.2 にだけ書く。

## 2. 試験観点

### 2.1 画面アクセス・認可

| ID | 試験観点 | 仕様根拠 | 備考 |
|---|---|---|---|
| RSV-NEW-VP-001 | MEMBER でサインインして予約申請フォームを開くと、フォームが表示されること | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§共通 > 画面アクセス権限」 | |
| RSV-NEW-VP-002 | APPROVER でサインインして予約申請フォームを開くと、フォームが表示されること | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§共通 > 画面アクセス権限」 | |
| RSV-NEW-VP-003 | ADMIN でサインインして予約申請フォームを開くと、フォームが表示されること | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§共通 > 画面アクセス権限」 | |

### 2.2 初期表示

| ID | 試験観点 | 仕様根拠 | 備考 |
|---|---|---|---|
| RSV-NEW-VP-004 | リソース詳細の「このリソースを予約する」から開くと、そのリソースがリソース選択欄で選ばれていること | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > UI 要素」 | 遷移元の画面を操作して開く。URL に `?resourceId=` を直接付けても同じ |
| RSV-NEW-VP-005 | MEMBER で開くと、リソース選択欄の選択肢に有効なリソースが含まれ、無効なリソースは含まれないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > UI 要素」、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§リソース > RES-02」 | 有効なリソースと無効なリソースを1件ずつ用意する |

### 2.3 リソース選択

| ID | 試験観点 | 仕様根拠 | 備考 |
|---|---|---|---|
| RSV-NEW-VP-006 | リソースを選ばずに申請すると、申請できないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > バリデーション」 | ほかの項目は正しく入力する |

### 2.4 開始日時・終了日時

| ID | 試験観点 | 仕様根拠 | 備考 |
|---|---|---|---|
| RSV-NEW-VP-007 | 開始日時を入力せずに申請すると、申請できないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > バリデーション」 | |
| RSV-NEW-VP-008 | 終了日時を入力せずに申請すると、申請できないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > バリデーション」 | |

### 2.5 利用目的

| ID | 試験観点 | 仕様根拠 | 備考 |
|---|---|---|---|
| RSV-NEW-VP-009 | 利用目的を入力せずに申請すると、申請できないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > UI 要素」、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements#uc-03)「§予約 > UC-03 > 入力項目」 | |
| RSV-NEW-VP-010 | 利用目的を 255 文字入力して申請すると、申請できること | [api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > POST /api/reservations > リクエストフィールド」、[er-diagram.md](http://localhost:8000/ai_training_for_chuo_system/spec/er-diagram)「§reservations」 | 境界の一致点 |
| RSV-NEW-VP-011 | 利用目的を 256 文字入力して申請すると、申請できないこと | [api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > POST /api/reservations > リクエストフィールド」 | 境界の外側。画面上の表示は仕様に書かれていないため、申請が成立しないことだけを確かめる |

### 2.6 参加人数

| ID | 試験観点 | 仕様根拠 | 備考 |
|---|---|---|---|
| RSV-NEW-VP-012 | 参加人数を空欄のまま申請すると、申請できること | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > UI 要素」、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements#uc-03)「§予約 > UC-03 > 入力項目」 | |
| RSV-NEW-VP-013 | 参加人数に 1 を入力して申請すると、申請できること | [api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > POST /api/reservations > リクエストフィールド」 | 境界の一致点 |
| RSV-NEW-VP-014 | 参加人数に 0 を入力して申請すると、申請できないこと | [api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > POST /api/reservations > リクエストフィールド」 | 境界の外側。画面上の表示は仕様に書かれていないため、申請が成立しないことだけを確かめる |

### 2.7 項目間の相関（開始日時と終了日時）

| ID | 試験観点 | 仕様根拠 | 備考 |
|---|---|---|---|
| RSV-NEW-VP-015 | 終了日時に開始日時より前の日時を入れて申請すると、申請できないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > バリデーション」 | 境界の外側 |
| RSV-NEW-VP-016 | 終了日時に開始日時と同じ日時を入れて申請すると、申請できないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > バリデーション」 | 境界の一致点 |
| RSV-NEW-VP-017 | 終了日時に開始日時の直後の日時を入れて申請すると、申請できること | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > バリデーション」 | 境界の内側。「直後」の刻みは試験ケースで決める |

### 2.8 重複予約

| ID | 試験観点 | 仕様根拠 | 備考 |
|---|---|---|---|
| RSV-NEW-VP-018 | 同じリソースの承認待ちの予約より完全に前の時間帯で申請すると、申請できること | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」 | 既存の予約は承認待ちで用意する |
| RSV-NEW-VP-019 | 同じリソースの承認待ちの予約の開始日時と、新しい予約の終了日時が同じ（端が接する）とき、申請できること | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」 | 不等号が「<」のため、接するだけでは重ならない |
| RSV-NEW-VP-020 | 同じリソースの承認待ちの予約の終了日時と、新しい予約の開始日時が同じ（端が接する）とき、申請できること | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」 | 不等号が「>」のため、接するだけでは重ならない |
| RSV-NEW-VP-021 | 同じリソースの承認待ちの予約より完全に後の時間帯で申請すると、申請できること | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」 | |
| RSV-NEW-VP-022 | 同じリソースの承認待ちの予約の前半と一部重なる時間帯で申請すると、「指定した時間帯は既に予約が入っています」と表示され、申請できないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > バリデーション」、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」 | 新しい予約の終了が、既存の予約の途中にある |
| RSV-NEW-VP-023 | 同じリソースの承認待ちの予約の後半と一部重なる時間帯で申請すると、「指定した時間帯は既に予約が入っています」と表示され、申請できないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > バリデーション」、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」 | 新しい予約の開始が、既存の予約の途中にある |
| RSV-NEW-VP-024 | 同じリソースの承認待ちの予約をすべて含む、より長い時間帯で申請すると、「指定した時間帯は既に予約が入っています」と表示され、申請できないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > バリデーション」、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」 | 新しい予約が既存の予約を内包する |
| RSV-NEW-VP-025 | 同じリソースの承認待ちの予約の内側に収まる時間帯で申請すると、「指定した時間帯は既に予約が入っています」と表示され、申請できないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > バリデーション」、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」 | 新しい予約が既存の予約に内包される |
| RSV-NEW-VP-026 | 同じリソースの承認済みの予約と同じ時間帯で申請すると、「指定した時間帯は既に予約が入っています」と表示され、申請できないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > バリデーション」、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」 | 既存の予約を承認済みで用意する（承認待ちとの違いを確かめる） |
| RSV-NEW-VP-027 | 同じリソースの却下された予約と同じ時間帯で申請すると、申請できること | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」 | 占有の対象は承認待ちと承認済みだけ |
| RSV-NEW-VP-028 | 同じリソースのキャンセル済みの予約と同じ時間帯で申請すると、申請できること | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」 | 占有の対象は承認待ちと承認済みだけ |
| RSV-NEW-VP-029 | 別のリソースの承認待ちの予約と同じ時間帯で申請すると、申請できること | [requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§予約 > 重複予約チェック仕様」 | 重なりの判定は同じリソースの中だけ |

### 2.9 操作後の結果と画面遷移

| ID | 試験観点 | 仕様根拠 | 備考 |
|---|---|---|---|
| RSV-NEW-VP-030 | 承認が不要なリソースで申請すると、マイ予約一覧へ遷移すること | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > 申請後フロー」 | |
| RSV-NEW-VP-031 | 承認が不要なリソースで申請すると、マイ予約一覧でその予約が承認済みと表示されること | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > 申請後フロー」、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements#uc-03)「§予約 > UC-03 > ステータス初期値」 | 観察する場所はマイ予約一覧 |
| RSV-NEW-VP-032 | 承認が必要なリソースで申請すると、マイ予約一覧でその予約が承認待ちと表示されること | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > 申請後フロー」、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements#uc-03)「§予約 > UC-03 > ステータス初期値」 | 観察する場所はマイ予約一覧。承認者（APPROVER）のユーザーが存在する前提 |

### 2.10 ロールによる違い

| ID | 試験観点 | 仕様根拠 | 備考 |
|---|---|---|---|
| RSV-NEW-VP-033 | ADMIN で開くと、リソース選択欄の選択肢に無効なリソースが含まれないこと | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > UI 要素」（有効リソース一覧）。仕様の矛盾 RSV-NEW-Q-001 に A（含めない）と回答し、画面仕様書の記述に合わせた。要件定義書「§リソース > RES-02」と API 仕様書「§リソース > GET /api/resources」の「ADMIN は無効なリソースも含む」とは異なる | 有効なリソースと無効なリソースを1件ずつ用意する。RSV-NEW-VP-005（MEMBER）と対になる |

## 3. 確認しない観点

| ID | 観点 | 理由 | 補足 |
|---|---|---|---|
| RSV-NEW-EX-001 | 未認証でこの画面を開くと、サインイン画面へ遷移すること | 共通の観点で担保 | 全画面で共通の扱いで、この画面に固有の記述がない |
| RSV-NEW-EX-002 | ヘッダーとサイドナビが表示されること | 共通の観点で担保 | 全認証済み画面で共有する共通レイアウトである |
| RSV-NEW-EX-003 | 無効なリソースのリソース詳細に「このリソースを予約する」が表示されないこと | この画面の対象範囲外 | リソース詳細画面が主役の振る舞いである |
| RSV-NEW-EX-004 | リソース選択、開始日時、終了日時、利用目的、参加人数の各入力欄と「申請する」ボタンが表示されること | 確認の必要性が低い | ほかの観点を実行すれば必ず触れる |
| RSV-NEW-EX-005 | 存在しないリソースを指定して申請すると、リソースが見つからないと扱われること | 上流のテストで担保済み | 画面の選択肢からは存在しないリソースを選べず、API のテストで確かめる方が適切である |
| RSV-NEW-EX-006 | 承認時に重複予約を再確認し、競合したら承認できないこと | この画面の対象範囲外 | 承認待ち一覧が主役の振る舞いである |
| RSV-NEW-EX-007 | 終了日時が開始日時より後であることのデータベース上の制約 | 上流のテストで担保済み | 画面の検証と API の検証で、利用者に見える結果を確かめる（RSV-NEW-VP-015、RSV-NEW-VP-016） |

## 4. 仕様確認事項

### 4.1 仕様の矛盾（要回答）

| ID | 質問 | 回答の選択肢（案） | 影響する観点 | 見た箇所 | 回答 |
|---|---|---|---|---|---|
| RSV-NEW-Q-001 | ADMIN で予約申請フォームを開いたとき、リソース選択欄の選択肢に無効なリソースを含めるか | A. 含めない（画面仕様書の「有効リソース一覧」に合わせる）／B. 含める（要件定義書と API 仕様書の「ADMIN は無効なリソースも含む」に合わせる） | 保留した観点：A なら『ADMIN で開くと、リソース選択欄の選択肢に無効なリソースが含まれないこと』／B なら『ADMIN で開くと、リソース選択欄の選択肢に無効なリソースも含まれること』 | [screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > UI 要素」（有効リソース一覧）と、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements)「§リソース > RES-02」（ADMIN は全件表示）、[api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§リソース > GET /api/resources」（ADMIN は無効なリソースも含む） | A. 含めない（RSV-NEW-VP-033 に反映） |

「回答」列は空欄で出力する。学習者がダッシュボードで選んだ回答を、案内スキルが反映するときに書く。

### 4.2 仕様に書かれていない点（回答不要）

ここに挙げた点は、期待結果を仕様から決められないため、観点にしない。

- 過去の日時を開始日時に入れて申請したときの扱い（[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > バリデーション」、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements#uc-03)「§予約 > UC-03」に日時の制約がない）
- 利用時間の最長と最短、営業時間による制約（同上）
- 利用目的が空白だけのときの扱い（[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > バリデーション」に空白の扱いがない）
- 参加人数がリソースの定員を超えるときの扱い（[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)、[requirements.md](http://localhost:8000/ai_training_for_chuo_system/spec/requirements#uc-03)に定員との関係がない）
- 参加人数の上限と、小数を入れたときの扱い（[api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > POST /api/reservations」は「1 以上」までしか書いていない）
- 入力に不備があるときの、エラーメッセージの文言と表示位置（時間帯が重なったときの文言を除く。[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > バリデーション」）
- 申請に成功したときの完了メッセージの有無（[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > 申請後フロー」はマイ予約一覧への遷移しか書いていない）
- 申請ボタンを続けて押したときの二重送信の防止と、通信に失敗したときの画面の動き（[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)に記載なし）
- `?resourceId=` に存在しない ID や無効なリソースの ID を付けて開いたときの扱い（[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new」の注記は、有効な ID を受け取る場合だけを書いている）
- 無効なリソースを直接指定して申請したときの扱い（[api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)「§予約 > POST /api/reservations」に記載なし）
- 承認が必要なリソースで、承認者（APPROVER）が一人もいないときの画面上の扱い（[api-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/api-spec)に API のエラーはあるが、[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)に画面の扱いがない）
- 日時の入力単位（分刻みか）とタイムゾーン（[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)「§予約 > /reservations/new > UI 要素」に記載なし）
- リソース選択欄の選択肢の並び順と、有効なリソースが 0 件のときの表示（[screen-spec.md](http://localhost:8000/ai_training_for_chuo_system/spec/screen-spec)に記載なし）

## 5. 集計

| 区分 | 件数 |
|---|---|
| 試験観点 | 33 |
| 確認しない観点 | 7 |
| 仕様の矛盾（要回答） | 1 |
| 仕様に書かれていない点 | 13 |
