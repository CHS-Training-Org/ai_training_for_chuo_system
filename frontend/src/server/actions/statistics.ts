"use server";

import { createApiClient } from "@/lib/api-client";
import { ResourceUsageResponseSchema } from "@/lib/types/api";
import { getAccessToken } from "@/lib/session";

/**
 * リソース別の利用実績を取得する（ADMIN のみ。api-spec.md §統計）。
 *
 * 期間は半開区間 [from, to)。from・to は datetime-local の値（秒なし）のまま渡してよい。
 * ADMIN 以外は BE が 403、from >= to や欠落は 400 を返し、ApiClientError として投げられる。
 *
 * @param from 集計期間の開始日時（ISO ローカル日時）
 * @param to 集計期間の終了日時（ISO ローカル日時）
 */
export async function getResourceUsageAction(from: string, to: string) {
  const client = createApiClient(getAccessToken);
  return client.getArray("/statistics/resources", ResourceUsageResponseSchema, { from, to });
}
