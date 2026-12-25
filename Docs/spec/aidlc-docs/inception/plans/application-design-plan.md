# Application Design Plan - usage-statistics

- **作成日時**: 2026-12-21T07:19:54Z
- **入力**: `requirements/requirements.md`（FR-01〜FR-11）、`user-stories/stories.md`（US-01〜US-04）、`reverse-engineering/`
- **深さ**: Minimal〜Standard（新しいコンポーネントは BE 3 つ、FE 4 つ程度。既存パターンに乗せる）

## 手順

- [x] 1. 既存パターンの確認（Service が presentation の DTO を返す形、URL クエリでの絞り込み、`createApiClient` と Zod、`AdminLayout` のロールガード、`nav-items.ts`）
- [x] 2. 設計上の判断を確認する（下記の質問。BookFlow では `AskUserQuestion` で行い、回答をここに記録する）
- [x] 3. 回答を分析する（曖昧さや矛盾があれば追加の質問をする）
- [x] 4. `application-design/components.md` を作る（コンポーネントの定義と責務）
- [x] 5. `application-design/component-methods.md` を作る（メソッドのシグネチャと入出力）
- [x] 6. `application-design/services.md` を作る（Service の定義と処理の流れ）
- [x] 7. `application-design/component-dependency.md` を作る（依存関係の表とデータの流れ）
- [x] 8. `application-design/application-design.md` を作る（上の 4 つをまとめたもの）
- [x] 9. 完全性と一貫性を確認する（FR・US との対応、4 層の依存の向き）

## 質問

### Q1. 予約の取得方法（Component Methods）
期間と重なる APPROVED の予約を、Repository からどう取るか。
- A. 重なりの条件（`start_at < :to AND end_at > :from`）と `status = APPROVED` を WHERE に書いた JPQL を新しく追加する（推奨）
- B. 既存の `findByResource_IdInAndStatusIn` で APPROVED を全部取り、重なりの判定も Java で行う

[Answer]: A. 条件付き JPQL を追加（2026-12-21、AskUserQuestion）

### Q2. 期間を変えたときの再取得（Component Dependencies）
- A. 期間を URL のクエリ（`?from=&to=`）に載せ、Server Component が読み直す。STEP-04 の `/resources` と同じ形（推奨）
- B. Client Component が状態を持ち、Server Action を直接呼んで再描画する

[Answer]: A. URL のクエリで受け渡す（2026-12-21、AskUserQuestion）

### Q3. グラフの形（Component Identification）
件数（件）と合計時間（時間）は単位が違う。
- A. 棒グラフを 2 つ並べる（件数のグラフと合計時間のグラフ）（推奨）
- B. 1 つのグラフに 2 本の棒を並べ、左右に別々の Y 軸を付ける
- C. 合計時間の棒グラフ 1 つにし、件数はツールチップと下の一覧表で示す

[Answer]: A. グラフを 2 つ並べる（2026-12-21、AskUserQuestion）

### Q4. Service の戻り値の型（Design Patterns）
- A. 既存の `ResourceService` に合わせ、Service が presentation の DTO（record）を直接返す（推奨）
- B. application 層に結果用の record を作り、Controller で DTO に詰め替える

[Answer]: A. 既存に合わせて DTO を返す（2026-12-21、AskUserQuestion）

## 回答の分析

4 問とも推奨案の 1 つを選んだ回答で、曖昧さ・矛盾はない。追加の質問は不要。
