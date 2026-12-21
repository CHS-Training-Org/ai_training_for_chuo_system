"use client";

import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { minutesToHours } from "@/lib/statistics";
import type { ResourceUsageResponse } from "@/lib/types/api";

interface UsageChartsProps {
  data: ResourceUsageResponse[];
}

/** 1 本の棒あたりの高さ（px）。リソース数に応じてグラフの高さを決める。 */
const ROW_HEIGHT = 36;
const CHART_PADDING = 48;

interface ChartRow {
  name: string;
  value: number;
}

function UsageBarChart({
  title,
  rows,
  unit,
  testId,
}: {
  title: string;
  rows: ChartRow[];
  unit: string;
  testId: string;
}) {
  const height = rows.length * ROW_HEIGHT + CHART_PADDING;
  return (
    <Card data-testid={testId}>
      <CardHeader>
        <CardTitle className="text-base">{title}</CardTitle>
      </CardHeader>
      <CardContent>
        <div style={{ height }}>
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={rows} layout="vertical" margin={{ left: 8, right: 24 }}>
              <CartesianGrid horizontal={false} strokeDasharray="3 3" />
              <XAxis type="number" allowDecimals={unit !== "件"} tickLine={false} />
              <YAxis type="category" dataKey="name" width={140} tickLine={false} />
              <Tooltip formatter={(value) => [`${value} ${unit}`, title]} />
              <Bar dataKey="value" fill="var(--primary)" radius={[0, 4, 4, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </div>
      </CardContent>
    </Card>
  );
}

/**
 * 利用実績の棒グラフ（screen-spec.md §統計 /admin/statistics）。
 *
 * 件数と合計時間は単位が違うため、グラフを 2 つ並べる。並び順は API の順のまま。
 */
export function UsageCharts({ data }: UsageChartsProps) {
  const countRows = data.map((d) => ({ name: d.resourceName, value: d.reservationCount }));
  const hourRows = data.map((d) => ({
    name: d.resourceName,
    value: Number(minutesToHours(d.totalMinutes)),
  }));

  return (
    <div className="grid gap-4 lg:grid-cols-2">
      <UsageBarChart title="予約件数" rows={countRows} unit="件" testId="statistics-count-chart" />
      <UsageBarChart
        title="合計時間（時間）"
        rows={hourRows}
        unit="時間"
        testId="statistics-hours-chart"
      />
    </div>
  );
}
