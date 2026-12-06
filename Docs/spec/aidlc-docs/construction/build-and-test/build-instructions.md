# Build Instructions

## Prerequisites
- **Build Tool**: Gradle wrapper（backend、Java 25）、pnpm（frontend、Node 24）
- **Dependencies**: 作業用コンテナ（DevContainer）に導入済み
- **Environment Variables**: `frontend/.env.local`（`cp frontend/.env.local.example frontend/.env.local`）
- **System Requirements**: DevContainer と Docker Compose（PostgreSQL ほか）

## Build Steps

### 1. Backend
```bash
cd backend
./gradlew spotlessApply
./gradlew build
```

### 2. Frontend
```bash
cd frontend
pnpm install
pnpm build
```

### 3. Verify Build Success
- **Expected Output**: Backend は `BUILD SUCCESSFUL`、Frontend は全ルート（`/resources` を含む）が表示される
- **Build Artifacts**: `backend/build/libs/bookflow-0.0.1-SNAPSHOT.jar`、`frontend/.next/`
- **Common Warnings**: `checkstyleMain` の `MethodName` 警告（`ReservationRepository` の `findByResource_Id...`）は既存で、今回の変更とは無関係

## Troubleshooting

### Spotless の整形で失敗する
- **Solution**: `./gradlew spotlessApply` を実行して再ビルドする
