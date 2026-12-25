/**
 * 利用実績画面（/admin/statistics）のサーバー側ロジック。
 *
 * api-client を使うため、クライアントコンポーネントからは import しない
 * （バンドルに入るのを避けるため statistics.ts と分けている）。
 */

import { ApiClientError } from "@/lib/api-client";
import type { ResourceUsageResponse } from "@/lib/types/api";

export const INVALID_PERIOD_MESSAGE =
  "期間が正しくありません。開始日時と終了日時を入力し直してください。";

export type UsageLoadResult =
  | { usage: ResourceUsageResponse[]; errorMessage: null }
  | { usage: null; errorMessage: string };

/**
 * 利用実績を取得する。API が 400 を返したときはメッセージを返し、
 * 400 以外のエラーは握りつぶさずそのまま投げ直す。
 */
export async function loadUsage(
  fetchUsage: (from: string, to: string) => Promise<ResourceUsageResponse[]>,
  period: { from: string; to: string },
): Promise<UsageLoadResult> {
  try {
    return { usage: await fetchUsage(period.from, period.to), errorMessage: null };
  } catch (e) {
    if (e instanceof ApiClientError && e.status === 400) {
      return { usage: null, errorMessage: INVALID_PERIOD_MESSAGE };
    }
    throw e;
  }
}
