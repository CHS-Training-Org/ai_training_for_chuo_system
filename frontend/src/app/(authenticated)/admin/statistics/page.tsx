import { resolvePeriod } from "@/lib/statistics";
import { loadUsage } from "@/lib/statistics-server";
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
  const period = resolvePeriod(params, new Date());
  const { usage, errorMessage } = await loadUsage(getResourceUsageAction, period);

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
