import { ApiClientError } from "@/lib/api-client";
import { currentMonthRangeTokyo } from "@/lib/statistics";
import type { ResourceUsageResponse } from "@/lib/types/api";
import { getResourceUsageAction } from "@/server/actions/statistics";
import { StatisticsPeriodForm } from "./StatisticsPeriodForm";
import { UsageCharts } from "./UsageCharts";
import { UsageTable } from "./UsageTable";

interface SearchParams {
  from?: string;
  to?: string;
}

/**
 * 利用実績画面（screen-spec.md §統計 /admin/statistics 準拠）。
 *
 * ADMIN 専用（親 admin/layout.tsx でロールガード済み）。
 * URL の from・to がそろっていればその期間、なければ当月（Asia/Tokyo 基準）で集計を取得し、
 * 期間フォーム・棒グラフ 2 つ・一覧表を表示する。
 */
export default async function AdminStatisticsPage({
  searchParams,
}: {
  searchParams: Promise<SearchParams>;
}) {
  const params = await searchParams;
  const period =
    params.from && params.to
      ? { from: params.from, to: params.to }
      : currentMonthRangeTokyo(new Date());

  let usage: ResourceUsageResponse[] | null = null;
  let errorMessage: string | null = null;
  try {
    usage = await getResourceUsageAction(period.from, period.to);
  } catch (e) {
    if (e instanceof ApiClientError && e.status === 400) {
      errorMessage = "期間が正しくありません。開始日時と終了日時を入力し直してください。";
    } else {
      throw e;
    }
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold">利用実績</h1>
        <p className="text-sm text-muted-foreground">
          期間内の承認済み予約の件数と合計時間をリソース別に表示します。
        </p>
      </div>

      <StatisticsPeriodForm
        key={`${period.from}_${period.to}`}
        defaultFrom={period.from}
        defaultTo={period.to}
      />

      {errorMessage && (
        <p role="alert" className="text-sm text-destructive" data-testid="statistics-load-error">
          {errorMessage}
        </p>
      )}

      {usage && (
        <>
          <UsageCharts data={usage} />
          <UsageTable data={usage} />
        </>
      )}
    </div>
  );
}
