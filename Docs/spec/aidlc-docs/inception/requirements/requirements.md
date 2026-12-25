# 要件定義：リソース一覧の検索・フィルタ追加

## Intent Analysis
- **User Request**: resource-list-filter の課題を AI-DLC で進める
- **Source**: docs-next/docs/spec/enhancements/beginner/resource-list-filter.md（受入条件の正はシート）
- **Request Type**: Enhancement
- **Scope Estimate**: Multiple Components（backend と frontend の縦切り）
- **Complexity Estimate**: Simple
- **Depth**: Standard

## Functional Requirements
| ID | 要件 | 出所 |
|---|---|---|
| RES-01 | `GET /api/resources` に任意の `keyword` を追加し、name または description の部分一致で絞り込む | シート |
| RES-02 | 大文字・小文字を区別しない | シート |
| RES-03 | ResourceFilterForm にキーワード入力欄を追加し、「絞り込む」で `keyword` を URL に付ける | シート |
| RES-04 | カテゴリ・期間の条件と AND で組み合わせる | シート |
| RES-05 | 前後の空白（全角空白を含む）を除いて検索する。空白だけなら未指定と同じ | 確認回答 |
| RES-06 | 空白区切りの入力は分割せず、1つの文字列として扱う | 確認回答 |
| RES-07 | `%` `_` とエスケープ文字はワイルドカードではなく普通の文字として扱う | 質問文で明示した前提 |

## Non-Functional Requirements
- ロール別の可視範囲は変えない（ADMIN 以外は inactive が検索にヒットしない）
- `keyword` 未指定時の結果は現状と同じ
- 件数とページングは、絞り込み後の結果に基づく
- テストの H2 に加え、実 PostgreSQL でも検索の動作を確認する
- 性能目標とインデックス追加は設けない

## Technical Decisions
- バックエンドは JPA の Specification で条件を組み合わせる（学習者が選択）
- DB マイグレーションと依存の追加は想定しない

## Acceptance Criteria
シートの受入条件 6 件に加え、RES-05〜07 をテストで確認する。

## Out of Scope
- 「リセット」後に入力欄の表示が残る可能性への対応（未確認。別の Issue とする。キーワード欄にも同じ事象が起こりうる）
- 一覧の並び順指定（後続課題 resource-list-sort）
- 複数語の AND 検索

## Extension Configuration
Security Baseline / Resiliency Baseline / Property-Based Testing はすべて適用しない。

## User Stories
省略（学習者が選択）。シートに背景と受入条件があり、利用者の行動は検索の 1 つだけのため。
