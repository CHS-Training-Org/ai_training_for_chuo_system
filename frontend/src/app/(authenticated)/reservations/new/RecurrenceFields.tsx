"use client";

import { useFormContext, useWatch } from "react-hook-form";
import { FormControl, FormField, FormItem, FormLabel, FormMessage } from "@/components/ui/form";
import { Input } from "@/components/ui/input";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import type { RecurrenceType } from "@/lib/schemas/reservation";

/** 予約申請フォームのうち、繰り返しに関するフィールドだけを取り出した型。 */
interface RecurrenceFormValues {
  recurrenceType?: RecurrenceType;
  recurrenceUntil?: string;
}

/** 繰り返しの種類の表示名。 */
export const RECURRENCE_TYPE_LABELS: Record<RecurrenceType, string> = {
  NONE: "繰り返さない",
  WEEKLY: "毎週",
  MONTHLY: "毎月",
};

/**
 * 予約申請フォームの繰り返し入力欄（繰り返しの種類と、繰り返しの終了日）。
 *
 * 親の `ReservationForm`（shadcn の `Form` = react-hook-form の FormProvider）の状態を、
 * `useFormContext` で共有する。「繰り返さない」のときは、終了日の入力欄を表示しない。
 */
export function RecurrenceFields() {
  const { control } = useFormContext<RecurrenceFormValues>();
  const recurrenceType = useWatch({ control, name: "recurrenceType" });
  const isRecurring = recurrenceType === "WEEKLY" || recurrenceType === "MONTHLY";

  return (
    <>
      {/* 繰り返しの種類 */}
      <FormField
        control={control}
        name="recurrenceType"
        render={({ field }) => (
          <FormItem>
            <FormLabel>繰り返し</FormLabel>
            <Select onValueChange={field.onChange} value={field.value ?? "NONE"}>
              <FormControl>
                <SelectTrigger data-testid="reservation-recurrence-type-select">
                  <SelectValue placeholder="繰り返さない" />
                </SelectTrigger>
              </FormControl>
              <SelectContent>
                {(Object.keys(RECURRENCE_TYPE_LABELS) as RecurrenceType[]).map((type) => (
                  <SelectItem key={type} value={type}>
                    {RECURRENCE_TYPE_LABELS[type]}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
            <FormMessage />
          </FormItem>
        )}
      />

      {/* 繰り返しの終了日（繰り返し（毎週・毎月）のときだけ表示する） */}
      {isRecurring && (
        <FormField
          control={control}
          name="recurrenceUntil"
          render={({ field }) => (
            <FormItem>
              <FormLabel>繰り返しの終了日 *</FormLabel>
              <FormControl>
                <Input
                  type="date"
                  data-testid="reservation-recurrence-until-input"
                  {...field}
                  value={field.value ?? ""}
                />
              </FormControl>
              <FormMessage />
            </FormItem>
          )}
        />
      )}
    </>
  );
}
