# Code Quality Assessment

## Test Coverage
- **Overall**: 一覧に関する BE テストあり（`ResourceServiceTest`, `ResourceControllerTest`）。詳細な網羅率は未計測
- **Unit Tests**: BE/FE ともにあり
- **Integration Tests**: BE Controller テスト、FE は Playwright E2E

## Code Quality Indicators
- **Linting**: oxlint / Spotless + Checkstyle
- **Code Style**: 一貫（Javadoc あり）
- **Documentation**: 十分

## Technical Debt
- 一覧の Repository メソッドが category × isAdmin で増殖しており、条件追加ごとに分岐が倍増する

## Patterns and Anti-patterns
- **Good Patterns**: 4 レイヤー分離、Server Components 優先
- **Anti-patterns**: 派生クエリの組み合わせ爆発（上記）
