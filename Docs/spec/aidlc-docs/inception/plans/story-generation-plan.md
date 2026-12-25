# Story Generation Plan - usage-statistics

## 方針（確認質問の回答、2026-12-21）
| 論点 | 決定 |
|---|---|
| 分け方 | 利用者の操作の流れ（User Journey-Based）。ADMIN の操作順にストーリーを並べる |
| 受入条件の形式 | Given / When / Then。境界の例は具体的な日時で書き、そのままテストに移せるようにする |
| ペルソナ | ADMIN（主な利用者）と、MEMBER / APPROVER（アクセスを拒否される利用者） |

ほかの分け方（機能ごと・ペルソナごと・ドメインごと・エピック）は、機能が 1 つでペルソナも少ないため採らない。

## 予定するストーリー（案）
| ID | ストーリー | 主な要件 |
|---|---|---|
| US-01 | ADMIN として、統計画面を開くと当月（日本時間）の利用実績を見たい | FR-01, FR-06, FR-08, FR-09 |
| US-02 | ADMIN として、期間を変えて利用実績を見直したい | FR-02, FR-08 |
| US-03 | ADMIN として、リソースごとの予約件数と合計時間を、グラフと表で正しく読み取りたい | FR-04, FR-05, FR-07 |
| US-04 | MEMBER / APPROVER は、統計画面と統計 API を利用できない | FR-03, FR-09 |

ストーリーにしない要件：FR-10（OpenAPI への反映）と FR-11（UC-10 の追加）は利用者の操作ではないため、要件書の受入条件と Code Generation の手順で扱う。

## 実行手順
- [x] Step 1: `Docs/spec/aidlc-docs/inception/user-stories/personas.md` を作成する（ADMIN、MEMBER / APPROVER）
- [x] Step 2: `Docs/spec/aidlc-docs/inception/user-stories/stories.md` に US-01〜US-04 を作成する（INVEST を満たす大きさ、Given/When/Then の受入条件）
- [x] Step 3: 各ストーリーに要件（FR）とペルソナを対応づける
- [x] Step 4: 受入条件が要件書の「受入条件」（境界・APPROVED 以外の除外・0 件・並び順・400/403・当月の Asia/Tokyo）を漏れなく含むことを確認する
