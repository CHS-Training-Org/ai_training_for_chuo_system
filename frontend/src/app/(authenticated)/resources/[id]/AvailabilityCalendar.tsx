import Link from "next/link";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";
import type { AvailabilitySlot } from "@/lib/types/api";
import {
  addDays,
  addHours,
  buildReservationHref,
  countSlotsOnDay,
  formatDate,
  formatLocalDateTime,
  getMonthGrid,
  getVisibleRange,
  getWeekDays,
  isSlotOccupied,
  isSlotSelectable,
  shiftDate,
  type CalendarView,
} from "@/lib/calendar";

const WEEKDAY_LABELS = ["日", "月", "火", "水", "木", "金", "土"];
const HOURS = Array.from({ length: 24 }, (_, hour) => hour);

/**
 * リソース詳細の空き状況カレンダー（screen-spec.md §リソース /resources/{id} 準拠）。
 *
 * 表示モード（週・月）、期間移動、空き枠のクリックは、すべて `Link`（URL のクエリ）で表す。
 * クライアント状態を持たない Server Component で、`now` は呼び出し側から受け取る。
 */
export function AvailabilityCalendar({
  resourceId,
  isActive,
  view,
  date,
  slots,
  now,
}: {
  resourceId: string;
  isActive: boolean;
  view: CalendarView;
  date: Date;
  slots: AvailabilitySlot[];
  now: Date;
}) {
  const basePath = `/resources/${resourceId}`;
  const hrefFor = (nextView: CalendarView, nextDate: Date) =>
    `${basePath}?view=${nextView}&date=${formatDate(nextDate)}`;

  const { from, to } = getVisibleRange(view, date);
  const heading =
    view === "week"
      ? `${formatDate(from)} 〜 ${formatDate(addDays(to, -1))}`
      : `${date.getFullYear()}年${date.getMonth() + 1}月`;
  const today = formatDate(now);

  return (
    <section className="space-y-3" data-testid="availability-calendar">
      <h2 className="text-lg font-semibold">空き状況カレンダー</h2>

      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-2">
          <Button asChild variant="outline" size="sm">
            <Link
              href={hrefFor(view, shiftDate(view, date, -1))}
              data-testid="availability-calendar-prev-button"
            >
              前へ
            </Link>
          </Button>
          <Button asChild variant="outline" size="sm">
            <Link href={hrefFor(view, now)} data-testid="availability-calendar-today-button">
              今日
            </Link>
          </Button>
          <Button asChild variant="outline" size="sm">
            <Link
              href={hrefFor(view, shiftDate(view, date, 1))}
              data-testid="availability-calendar-next-button"
            >
              次へ
            </Link>
          </Button>
          <span className="text-sm font-medium" data-testid="availability-calendar-heading">
            {heading}
          </span>
        </div>

        <div className="flex items-center gap-1">
          <Button asChild variant={view === "week" ? "default" : "outline"} size="sm">
            <Link
              href={hrefFor("week", date)}
              aria-current={view === "week" ? "true" : undefined}
              data-testid="availability-calendar-view-week-button"
            >
              週
            </Link>
          </Button>
          <Button asChild variant={view === "month" ? "default" : "outline"} size="sm">
            <Link
              href={hrefFor("month", date)}
              aria-current={view === "month" ? "true" : undefined}
              data-testid="availability-calendar-view-month-button"
            >
              月
            </Link>
          </Button>
        </div>
      </div>

      {view === "week" ? (
        <WeekView
          resourceId={resourceId}
          isActive={isActive}
          date={date}
          slots={slots}
          now={now}
          today={today}
        />
      ) : (
        <MonthView
          date={date}
          slots={slots}
          today={today}
          weekHref={(day) => hrefFor("week", day)}
        />
      )}

      <p className="text-xs text-muted-foreground">
        {view === "week"
          ? "空いている枠をクリックすると、予約申請に進めます。灰色の枠は予約済みで、選べません。"
          : "日付をクリックすると、その日の週表示に切り替わります。数字はその日の予約済みの件数です。"}
      </p>
    </section>
  );
}

function WeekView({
  resourceId,
  isActive,
  date,
  slots,
  now,
  today,
}: {
  resourceId: string;
  isActive: boolean;
  date: Date;
  slots: AvailabilitySlot[];
  now: Date;
  today: string;
}) {
  const days = getWeekDays(date);

  return (
    <div className="max-h-[32rem] overflow-auto rounded-md border" data-testid="availability-week">
      <div className="grid min-w-[40rem] grid-cols-[3rem_repeat(7,minmax(0,1fr))] text-xs">
        <div className="sticky top-0 z-10 border-b bg-background" />
        {days.map((day) => (
          <div
            key={formatDate(day)}
            className={cn(
              "sticky top-0 z-10 border-b border-l bg-background px-1 py-1 text-center font-medium",
              formatDate(day) === today && "text-primary",
            )}
          >
            {day.getMonth() + 1}/{day.getDate()}（{WEEKDAY_LABELS[day.getDay()]}）
          </div>
        ))}

        {HOURS.map((hour) => (
          <WeekRow
            key={hour}
            hour={hour}
            days={days}
            resourceId={resourceId}
            isActive={isActive}
            slots={slots}
            now={now}
          />
        ))}
      </div>
    </div>
  );
}

function WeekRow({
  hour,
  days,
  resourceId,
  isActive,
  slots,
  now,
}: {
  hour: number;
  days: Date[];
  resourceId: string;
  isActive: boolean;
  slots: AvailabilitySlot[];
  now: Date;
}) {
  return (
    <>
      <div className="border-b px-1 pt-1 text-right text-muted-foreground">{hour}:00</div>
      {days.map((day) => {
        const slotStart = addHours(
          new Date(day.getFullYear(), day.getMonth(), day.getDate()),
          hour,
        );
        const key = formatLocalDateTime(slotStart);
        const testId = `availability-calendar-slot-${key.slice(0, 13)}`;
        const label = `${day.getMonth() + 1}月${day.getDate()}日 ${hour}:00`;

        if (isSlotOccupied(slotStart, slots)) {
          return (
            <div
              key={key}
              aria-disabled="true"
              aria-label={`${label} 予約済み`}
              data-testid={testId}
              data-state="occupied"
              className="flex h-8 items-center justify-center border-b border-l bg-muted text-muted-foreground"
            >
              予約済み
            </div>
          );
        }

        if (isSlotSelectable({ slotStart, now, isActive, slots })) {
          return (
            <Link
              key={key}
              href={buildReservationHref(resourceId, slotStart)}
              aria-label={`${label} の空き枠から予約を申請する`}
              data-testid={testId}
              data-state="available"
              className="block h-8 border-b border-l hover:bg-primary/10 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
            />
          );
        }

        return (
          <div
            key={key}
            aria-disabled="true"
            aria-label={`${label} 選択できません`}
            data-testid={testId}
            data-state="unavailable"
            className="h-8 border-b border-l bg-muted/40"
          />
        );
      })}
    </>
  );
}

function MonthView({
  date,
  slots,
  today,
  weekHref,
}: {
  date: Date;
  slots: AvailabilitySlot[];
  today: string;
  weekHref: (day: Date) => string;
}) {
  const weeks = getMonthGrid(date);

  return (
    <div className="overflow-hidden rounded-md border" data-testid="availability-month">
      <div className="grid grid-cols-7 border-b bg-muted/40 text-center text-xs font-medium">
        {WEEKDAY_LABELS.map((label) => (
          <div key={label} className="py-1">
            {label}
          </div>
        ))}
      </div>
      {weeks.map((week) => (
        <div key={formatDate(week[0])} className="grid grid-cols-7">
          {week.map((day) => {
            const key = formatDate(day);
            const count = countSlotsOnDay(day, slots);
            const inMonth = day.getMonth() === date.getMonth();
            return (
              <Link
                key={key}
                href={weekHref(day)}
                aria-label={`${day.getMonth() + 1}月${day.getDate()}日の週表示を開く${count > 0 ? `（予約済み ${count} 件）` : ""}`}
                data-testid={`availability-calendar-day-${key}`}
                className={cn(
                  "flex h-16 flex-col items-start gap-1 border-b border-l p-1 text-xs hover:bg-primary/10 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring",
                  !inMonth && "text-muted-foreground/60",
                  key === today && "font-semibold text-primary",
                )}
              >
                <span>{day.getDate()}</span>
                {count > 0 && (
                  <span className="rounded bg-muted px-1 text-muted-foreground">{count} 件</span>
                )}
              </Link>
            );
          })}
        </div>
      ))}
    </div>
  );
}
