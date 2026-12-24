# Business Overview

## Business Description
- **Business Description**: BookFlow は社内の施設（会議室）・備品・車両を予約する社内システム。申請者が空きを確認して予約し、承認が必要なリソースは承認者が承認する。
- **Business Transactions**: リソース一覧・空き確認（UC-02）、リソース詳細・空き状況、予約申請、予約承認、リソース管理（ADMIN）。
- **Business Dictionary**: リソース（予約対象の施設・備品・車両）、カテゴリ（ROOM / EQUIPMENT / VEHICLE）、占有（PENDING または APPROVED の予約がある状態）、ADMIN（inactive なリソースも見えるロール）。

## Component Level Business Descriptions
### backend（Spring Boot）
- **Purpose**: リソース・予約・承認の業務ルールと永続化。
- **Responsibilities**: ロール別一覧、空きの重複判定、予約の競合チェック、認可。

### frontend（Next.js）
- **Purpose**: 画面と BFF（Server Actions）。
- **Responsibilities**: `/resources` の絞り込みフォームと一覧表示。絞り込み条件は URL の searchParams に持つ。

## 今回の課題に関わる範囲
UC-02（リソース一覧・空き確認）の拡張。名称・説明文のキーワード検索を既存のカテゴリ・期間フィルタに AND で足す。
