# Code Generation Summary: resource-keyword-search

## 仕様
- Modified: `docs-next/docs/spec/api-spec.md`、`screen-spec.md`、`requirements.md`（RES-09）

## Backend
- Modified: `ResourceRepository.java`（`JpaSpecificationExecutor` を追加）、`ResourceService.java`（`keyword` の正規化と Specification 経路）、`ResourceController.java`（`keyword` パラメータ）
- Created: `domain/ResourceSpecifications.java`（`escapeLike`・`keywordContains`・`categoryEquals`・`activeOnly`）
- Tests: `ResourceServiceTest`（3 件追加、既存 4 件は引数追加のみ）、`ResourceControllerTest`（H2 で 10 件追加）、`ResourceSpecificationsTest`（新規 3 件）

## Frontend
- Modified: `server/actions/resources.ts`、`resources/page.tsx`、`resources/ResourceFilterForm.tsx`、`tests/unit/server/actions/resources.test.ts`（2 件追加）

## 確認結果
- BE: `./gradlew spotlessApply checkstyleMain test` で 139 件 pass、失敗 0
- FE: `pnpm lint`・`format:check`・`tsc --noEmit` がエラーなし、`pnpm test` で 82 件 pass
- ブラウザでの目視確認は未実施（Build and Test で扱う）
