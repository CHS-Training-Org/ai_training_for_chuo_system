"use client";

import { useRouter } from "next/navigation";
import { useCallback, useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";

interface StatisticsPeriodFormProps {
  /** 開始日時の初期値（"YYYY-MM-DDTHH:mm"） */
  defaultFrom: string;
  /** 終了日時の初期値（"YYYY-MM-DDTHH:mm"） */
  defaultTo: string;
}

/**
 * 利用実績の期間入力フォーム（screen-spec.md §統計 /admin/statistics）。
 *
 * 開始が終了より前でなければメッセージを表示して遷移しない。
 * 正しければ期間を URL のクエリ（?from=&to=）に反映し、Server Component が取得し直す。
 */
export function StatisticsPeriodForm({ defaultFrom, defaultTo }: StatisticsPeriodFormProps) {
  const router = useRouter();
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = useCallback(
    (e: React.FormEvent<HTMLFormElement>) => {
      e.preventDefault();
      const data = new FormData(e.currentTarget);
      const from = (data.get("from") as string | null) ?? "";
      const to = (data.get("to") as string | null) ?? "";

      if (!from || !to) {
        setError("開始日時と終了日時を入力してください。");
        return;
      }
      // "YYYY-MM-DDTHH:mm" 同士は文字列の大小が日時の前後と一致する
      if (from >= to) {
        setError("開始日時は終了日時より前にしてください。");
        return;
      }

      setError(null);
      const params = new URLSearchParams({ from, to });
      router.push(`/admin/statistics?${params.toString()}`);
    },
    [router],
  );

  return (
    <form
      onSubmit={handleSubmit}
      noValidate
      className="space-y-2"
      data-testid="statistics-period-form"
    >
      <div className="flex flex-wrap items-end gap-4">
        <div className="space-y-1">
          <Label htmlFor="statistics-from">開始日時</Label>
          <Input
            id="statistics-from"
            name="from"
            type="datetime-local"
            defaultValue={defaultFrom}
            data-testid="statistics-period-from-input"
          />
        </div>
        <div className="space-y-1">
          <Label htmlFor="statistics-to">終了日時</Label>
          <Input
            id="statistics-to"
            name="to"
            type="datetime-local"
            defaultValue={defaultTo}
            data-testid="statistics-period-to-input"
          />
        </div>
        <Button type="submit" data-testid="statistics-period-submit-button">
          集計する
        </Button>
      </div>
      {error && (
        <p role="alert" className="text-sm text-destructive" data-testid="statistics-period-error">
          {error}
        </p>
      )}
    </form>
  );
}
