/**
 * Server Actions: reservations.ts のユニットテスト
 * MSW で /api/backend/reservations/* をスタブし、Next.js サーバーモジュールはモック。
 */
import { describe, it, expect, vi } from "vitest";
import { http, HttpResponse, type JsonBodyType } from "msw";
import { server } from "../../msw/server";
import { MOCK_RESERVATION_RESPONSE } from "../../msw/handlers";
import type { ReservationResponse } from "@/lib/types/api";

// Next.js サーバー専用モジュールをモック
vi.mock("next/navigation", () => ({
  redirect: vi.fn(),
}));
vi.mock("next/headers", () => ({
  headers: vi.fn().mockResolvedValue(new Headers()),
}));

// セッション・トークン取得をモック
vi.mock("@/lib/session", () => ({
  getSession: vi.fn().mockResolvedValue({ session: { accessToken: "test-token" } }),
  getAccessToken: vi.fn().mockResolvedValue("test-token"),
}));

// モック後にインポート（vi.mock はホイストされる）
const {
  listReservationsAction,
  getReservationAction,
  createReservationAction,
  updateReservationAction,
  cancelReservationAction,
} = await import("@/server/actions/reservations");

// ---------------------------------------------------------------------------
// listReservationsAction
// ---------------------------------------------------------------------------

describe("listReservationsAction", () => {
  it("正常時: 予約一覧をページネーション形式で返す", async () => {
    const result = await listReservationsAction();

    expect(result.content).toHaveLength(1);
    expect(result.content[0].id).toBe(MOCK_RESERVATION_RESPONSE.id);
    expect(result.content[0].status).toBe("APPROVED");
    expect(result.totalElements).toBe(1);
  });

  it("正常時: status フィルタパラメータを渡せる（複数指定）", async () => {
    const result = await listReservationsAction({ status: ["PENDING", "APPROVED"] });
    expect(result.content).toHaveLength(1);
  });

  it("401 時: ApiClientError をスローする", async () => {
    server.use(
      http.get("/api/backend/reservations", () => {
        return HttpResponse.json(
          { code: "UNAUTHORIZED", message: "認証が必要です" },
          { status: 401 },
        );
      }),
    );

    await expect(listReservationsAction()).rejects.toThrow();
  });
});

// ---------------------------------------------------------------------------
// getReservationAction
// ---------------------------------------------------------------------------

describe("getReservationAction", () => {
  it("正常時: 予約詳細を返す", async () => {
    const result = await getReservationAction(MOCK_RESERVATION_RESPONSE.id);

    expect(result.id).toBe(MOCK_RESERVATION_RESPONSE.id);
    expect(result.resourceName).toBe("第1会議室");
    expect(result.status).toBe("APPROVED");
  });

  it("存在しない ID: 404 エラーをスローする", async () => {
    await expect(getReservationAction("nonexistent-id")).rejects.toThrow();
  });

  it("403 時（他人の予約）: ApiClientError をスローする", async () => {
    server.use(
      http.get("/api/backend/reservations/:id", () => {
        return HttpResponse.json(
          { code: "FORBIDDEN", message: "権限がありません" },
          { status: 403 },
        );
      }),
    );

    await expect(getReservationAction(MOCK_RESERVATION_RESPONSE.id)).rejects.toThrow();
  });
});

// ---------------------------------------------------------------------------
// createReservationAction
// ---------------------------------------------------------------------------

describe("createReservationAction", () => {
  it("正常時: 作成後の予約を返す（201）", async () => {
    const result = await createReservationAction({
      resourceId: MOCK_RESERVATION_RESPONSE.resourceId,
      startAt: "2025-07-01T10:00:00",
      endAt: "2025-07-01T12:00:00",
      purpose: "週次ミーティング",
      attendeesCount: 5,
    });

    // 繰り返さないときは、従来どおり単一の予約（配列ではない）
    expect(result.ok).toBe(true);
    if (!result.ok) return;
    expect(Array.isArray(result.data)).toBe(false);
    const single = result.data as ReservationResponse;
    expect(single.id).toBeDefined();
    expect(single.purpose).toBe("週次ミーティング");
  });

  it("datetime-local 形式（16文字）でも送信できる", async () => {
    const result = await createReservationAction({
      resourceId: MOCK_RESERVATION_RESPONSE.resourceId,
      startAt: "2025-07-01T10:00", // 秒なし
      endAt: "2025-07-01T12:00", // 秒なし
      purpose: "テスト",
    });

    expect(result.ok).toBe(true);
    if (!result.ok) return;
    expect((result.data as ReservationResponse).id).toBeDefined();
  });

  describe("繰り返し予約", () => {
    /** POST /api/backend/reservations のリクエスト本文を捕まえ、指定の応答を返す。 */
    function captureRequestBody(responseBody: JsonBodyType): { body?: Record<string, unknown> } {
      const captured: { body?: Record<string, unknown> } = {};
      server.use(
        http.post("/api/backend/reservations", async ({ request }) => {
          captured.body = (await request.json()) as Record<string, unknown>;
          return HttpResponse.json(responseBody, { status: 201 });
        }),
      );
      return captured;
    }

    const base = {
      resourceId: MOCK_RESERVATION_RESPONSE.resourceId,
      startAt: "2025-07-01T10:00",
      endAt: "2025-07-01T12:00",
      purpose: "定例会議",
    };

    it("毎週: recurrenceType と recurrenceUntil を送り、予約の配列を受け取る", async () => {
      const captured = captureRequestBody([
        MOCK_RESERVATION_RESPONSE,
        { ...MOCK_RESERVATION_RESPONSE, id: "40000000-0000-0000-0000-000000000098" },
      ]);

      const result = await createReservationAction({
        ...base,
        recurrenceType: "WEEKLY",
        recurrenceUntil: "2025-07-08",
      });

      expect(captured.body?.recurrenceType).toBe("WEEKLY");
      expect(captured.body?.recurrenceUntil).toBe("2025-07-08");
      expect(result.ok).toBe(true);
      if (!result.ok) return;
      expect(Array.isArray(result.data)).toBe(true);
      expect(result.data).toHaveLength(2);
    });

    it("毎月: recurrenceType と recurrenceUntil を送る", async () => {
      const captured = captureRequestBody([MOCK_RESERVATION_RESPONSE]);

      await createReservationAction({
        ...base,
        recurrenceType: "MONTHLY",
        recurrenceUntil: "2025-10-01",
      });

      expect(captured.body?.recurrenceType).toBe("MONTHLY");
      expect(captured.body?.recurrenceUntil).toBe("2025-10-01");
    });

    it("繰り返さない（NONE）: recurrenceType も recurrenceUntil も送らない", async () => {
      const captured = captureRequestBody(MOCK_RESERVATION_RESPONSE);

      const result = await createReservationAction({
        ...base,
        recurrenceType: "NONE",
        recurrenceUntil: "2025-07-08", // フォームに残っていても、送らない
      });

      expect(captured.body).toBeDefined();
      expect("recurrenceType" in (captured.body ?? {})).toBe(false);
      expect("recurrenceUntil" in (captured.body ?? {})).toBe(false);
      expect(result.ok).toBe(true);
      if (!result.ok) return;
      expect(Array.isArray(result.data)).toBe(false);
    });

    it("繰り返しの設定が未指定: 従来と同じ内容（繰り返しの項目なし）を送る", async () => {
      const captured = captureRequestBody(MOCK_RESERVATION_RESPONSE);

      await createReservationAction(base);

      expect("recurrenceType" in (captured.body ?? {})).toBe(false);
      expect("recurrenceUntil" in (captured.body ?? {})).toBe(false);
    });

    it("終了日が空文字: recurrenceUntil を送らない", async () => {
      const captured = captureRequestBody([MOCK_RESERVATION_RESPONSE]);

      await createReservationAction({ ...base, recurrenceType: "WEEKLY", recurrenceUntil: "" });

      expect(captured.body?.recurrenceType).toBe("WEEKLY");
      expect("recurrenceUntil" in (captured.body ?? {})).toBe(false);
    });

    it("422 時（20 件の上限超過）: 例外ではなく、{ ok: false, code, message } で返す", async () => {
      server.use(
        http.post("/api/backend/reservations", () => {
          return HttpResponse.json(
            { code: "VALIDATION_ERROR", message: "一括で登録できるのは 20 件までです。" },
            { status: 422 },
          );
        }),
      );

      // 例外を投げると、ブラウザ側で元の型（ApiClientError）のまま受け取れず、エラー画面になるため、値で返す
      const result = await createReservationAction({
        ...base,
        recurrenceType: "WEEKLY",
        recurrenceUntil: "2026-12-31",
      });

      expect(result).toEqual({
        ok: false,
        code: "VALIDATION_ERROR",
        message: "一括で登録できるのは 20 件までです。",
      });
    });

    it("409 時（繰り返しの重複）: 例外ではなく、{ ok: false, code, message } で返す", async () => {
      server.use(
        http.post("/api/backend/reservations", () => {
          return HttpResponse.json(
            { code: "RESERVATION_CONFLICT", message: "重複予約があります" },
            { status: 409 },
          );
        }),
      );

      const result = await createReservationAction({
        ...base,
        recurrenceType: "WEEKLY",
        recurrenceUntil: "2025-07-22",
      });

      expect(result).toEqual({
        ok: false,
        code: "RESERVATION_CONFLICT",
        message: "重複予約があります",
      });
    });

    it("想定外のエラー（500）: 従来どおり、例外として投げる", async () => {
      server.use(
        http.post("/api/backend/reservations", () => {
          return HttpResponse.json(
            { code: "INTERNAL_SERVER_ERROR", message: "サーバーエラー" },
            { status: 500 },
          );
        }),
      );

      await expect(
        createReservationAction({
          ...base,
          recurrenceType: "WEEKLY",
          recurrenceUntil: "2025-07-22",
        }),
      ).rejects.toThrow();
    });

    it("想定外のエラー（401）: 従来どおり、例外として投げる", async () => {
      server.use(
        http.post("/api/backend/reservations", () => {
          return HttpResponse.json(
            { code: "UNAUTHORIZED", message: "認証が必要です" },
            { status: 401 },
          );
        }),
      );

      await expect(createReservationAction(base)).rejects.toThrow();
    });
  });

  it("409 時（重複予約）: 例外ではなく、{ ok: false, code: RESERVATION_CONFLICT } で返す", async () => {
    server.use(
      http.post("/api/backend/reservations", () => {
        return HttpResponse.json(
          { code: "RESERVATION_CONFLICT", message: "重複予約があります" },
          { status: 409 },
        );
      }),
    );

    const result = await createReservationAction({
      resourceId: MOCK_RESERVATION_RESPONSE.resourceId,
      startAt: "2025-07-01T10:00:00",
      endAt: "2025-07-01T12:00:00",
      purpose: "テスト",
    });

    expect(result).toEqual({
      ok: false,
      code: "RESERVATION_CONFLICT",
      message: "重複予約があります",
    });
  });
});

// ---------------------------------------------------------------------------
// updateReservationAction
// ---------------------------------------------------------------------------

describe("updateReservationAction", () => {
  it("正常時: 更新後の予約を返す", async () => {
    const result = await updateReservationAction(MOCK_RESERVATION_RESPONSE.id, {
      startAt: "2025-07-01T14:00:00",
      endAt: "2025-07-01T16:00:00",
      purpose: "更新後のミーティング",
    });

    expect(result.purpose).toBe("更新後のミーティング");
  });

  it("409 時（重複）: ApiClientError をスローする", async () => {
    server.use(
      http.put("/api/backend/reservations/:id", () => {
        return HttpResponse.json(
          { code: "RESERVATION_CONFLICT", message: "重複予約があります" },
          { status: 409 },
        );
      }),
    );

    await expect(
      updateReservationAction(MOCK_RESERVATION_RESPONSE.id, {
        startAt: "2025-07-01T10:00:00",
        endAt: "2025-07-01T12:00:00",
        purpose: "テスト",
      }),
    ).rejects.toThrow();
  });
});

// ---------------------------------------------------------------------------
// cancelReservationAction
// ---------------------------------------------------------------------------

describe("cancelReservationAction", () => {
  it("正常時: キャンセル後の予約（status=CANCELLED）を返す", async () => {
    const result = await cancelReservationAction(MOCK_RESERVATION_RESPONSE.id);

    expect(result.status).toBe("CANCELLED");
    expect(result.id).toBe(MOCK_RESERVATION_RESPONSE.id);
  });

  it("403 時（他人の予約）: ApiClientError をスローする", async () => {
    server.use(
      http.post("/api/backend/reservations/:id/cancel", () => {
        return HttpResponse.json(
          { code: "FORBIDDEN", message: "権限がありません" },
          { status: 403 },
        );
      }),
    );

    await expect(cancelReservationAction(MOCK_RESERVATION_RESPONSE.id)).rejects.toThrow();
  });
});
