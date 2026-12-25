# NFR Requirements Plan: resource-keyword-search

## 計画

- [x] Step 1: Functional Design の成果物を読み、性能、セキュリティ、信頼性、保守性、テストに関わる点を洗い出す
- [x] Step 2: 技術の選定が必要な点を特定する（`PBT-09`：バックエンドの PBT フレームワーク）
- [x] Step 3: 選定の前提（jqwik と JUnit 6 の互換性）を、実際に動かして検証する
- [x] Step 4: 成果物を作る（`nfr-requirements.md`、`tech-stack-decisions.md`）
- [ ] Step 5: ユーザーの承認を得る

## 確認質問について

このステージで確認が必要な曖昧さは残っていないと判断し、質問をしなかった。性能の数値目標、可用性、スケーラビリティは、課題シートにも要件定義にも要求がなく、検索条件の追加では影響が小さい。リソースの件数の想定は確認していない（`nfr-requirements.md` の前提に明記）。

PBT のシード方針（固定か、ランダムか）と、毎回のシード出力は、次の NFR Design で決める（実行計画のとおり）。
