import { Badge } from "@/components/ui/badge";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { minutesToHours } from "@/lib/statistics";
import type { ResourceUsageResponse } from "@/lib/types/api";

interface UsageTableProps {
  data: ResourceUsageResponse[];
}

/**
 * 利用実績の一覧表（screen-spec.md §統計 /admin/statistics）。
 *
 * リソース名・予約件数・合計時間（小数 1 桁）・状態を API の順に表示する。
 * 全リソースの予約件数が 0 のときは「承認済みの予約はありません」と表示する。
 */
export function UsageTable({ data }: UsageTableProps) {
  const hasReservations = data.some((d) => d.reservationCount > 0);

  return (
    <div className="space-y-2">
      {!hasReservations && (
        <p className="text-sm text-muted-foreground" data-testid="statistics-empty-message">
          承認済みの予約はありません
        </p>
      )}
      <Table data-testid="statistics-usage-table">
        <TableHeader>
          <TableRow>
            <TableHead>リソース名</TableHead>
            <TableHead className="text-right">予約件数</TableHead>
            <TableHead className="text-right">合計時間（時間）</TableHead>
            <TableHead>状態</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {data.map((d) => (
            <TableRow key={d.resourceId} data-testid="statistics-usage-row">
              <TableCell>{d.resourceName}</TableCell>
              <TableCell className="text-right tabular-nums">{d.reservationCount}</TableCell>
              <TableCell className="text-right tabular-nums">
                {minutesToHours(d.totalMinutes)}
              </TableCell>
              <TableCell>
                {d.isActive ? (
                  <Badge variant="secondary">有効</Badge>
                ) : (
                  <Badge variant="outline" className="text-muted-foreground">
                    無効
                  </Badge>
                )}
              </TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </div>
  );
}
