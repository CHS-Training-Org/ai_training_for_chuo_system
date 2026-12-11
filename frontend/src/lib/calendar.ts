/**
 * カレンダービューの日付計算（screen-spec.md §リソース /resources/{id} 準拠）。
 *
 * すべて副作用のない純粋関数で、`now` は引数で受け取る。
 *
 * 日付はタイムゾーンなしの壁時計（ローカル日時）として扱う。API の `LocalDateTime` と
 * `datetime-local` 入力が同じ扱いで、運用上は日本時間の壁時計である。そのため日付の演算は
 * `new Date(年, 月, 日, 時, 分)` のローカル部品で行い、`toISOString()`（UTC）には依存しない。
 * サーバーのタイムゾーンは UTC のことがあるので、「今」は {@link nowInTokyo} で取る。
 */

export type CalendarView = "week" | "month";

/** カレンダーの判定に使う占有スロット（`AvailabilitySlot` のうち日時だけ） */
export interface SlotRange {
  startAt: string;
  endAt: string;
}

const DATE_PATTERN = /^(\d{4})-(\d{2})-(\d{2})$/;
const DATETIME_LOCAL_PATTERN = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})$/;

function pad(value: number): string {
  return String(value).padStart(2, "0");
}

/** Asia/Tokyo の現在の壁時計を、ローカル部品で組み立てた Date として返す。 */
export function nowInTokyo(now: Date = new Date()): Date {
  const parts = new Intl.DateTimeFormat("en-CA", {
    timeZone: "Asia/Tokyo",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
    second: "2-digit",
    hourCycle: "h23",
  }).formatToParts(now);
  const get = (type: string) => Number(parts.find((part) => part.type === type)?.value);
  return new Date(
    get("year"),
    get("month") - 1,
    get("day"),
    get("hour"),
    get("minute"),
    get("second"),
  );
}

export function startOfDay(date: Date): Date {
  return new Date(date.getFullYear(), date.getMonth(), date.getDate());
}

export function addDays(date: Date, days: number): Date {
  return new Date(
    date.getFullYear(),
    date.getMonth(),
    date.getDate() + days,
    date.getHours(),
    date.getMinutes(),
    date.getSeconds(),
  );
}

export function addHours(date: Date, hours: number): Date {
  return new Date(
    date.getFullYear(),
    date.getMonth(),
    date.getDate(),
    date.getHours() + hours,
    date.getMinutes(),
    date.getSeconds(),
  );
}

/** 月を進める。移動先に同じ日がなければ、その月の末日に切り詰める（1/31 の翌月は 2/28）。 */
export function addMonths(date: Date, months: number): Date {
  const lastDay = new Date(date.getFullYear(), date.getMonth() + months + 1, 0).getDate();
  return new Date(
    date.getFullYear(),
    date.getMonth() + months,
    Math.min(date.getDate(), lastDay),
    date.getHours(),
    date.getMinutes(),
    date.getSeconds(),
  );
}

/** 週の開始（日曜日の 0:00）を返す。 */
export function startOfWeek(date: Date): Date {
  return addDays(startOfDay(date), -date.getDay());
}

/** `YYYY-MM-DD` を日付として解釈する。存在しない日付（2026-02-30 等）は `undefined`。 */
export function parseDate(value: string | undefined): Date | undefined {
  const match = value ? DATE_PATTERN.exec(value) : null;
  if (!match) return undefined;
  const [year, month, day] = [Number(match[1]), Number(match[2]), Number(match[3])];
  const date = new Date(year, month - 1, day);
  if (date.getFullYear() !== year || date.getMonth() !== month - 1 || date.getDate() !== day) {
    return undefined;
  }
  return date;
}

/**
 * 予約申請フォームの `datetime-local` 入力に渡せる値（`YYYY-MM-DDTHH:mm`）か検証する。
 * 妥当ならその文字列を、そうでなければ `undefined` を返す。
 */
export function parseDateTimeLocal(value: string | undefined): string | undefined {
  const match = value ? DATETIME_LOCAL_PATTERN.exec(value) : null;
  if (!match) return undefined;
  const [year, month, day, hour, minute] = match.slice(1).map(Number);
  const date = new Date(year, month - 1, day, hour, minute);
  const valid =
    date.getFullYear() === year &&
    date.getMonth() === month - 1 &&
    date.getDate() === day &&
    date.getHours() === hour &&
    date.getMinutes() === minute;
  return valid ? value : undefined;
}

/** URL のクエリから表示モードと基準日を決める。不正または未指定なら、週表示と今日にする。 */
export function parseCalendarParams(
  params: { view?: string; date?: string },
  today: Date,
): { view: CalendarView; date: Date } {
  return {
    view: params.view === "month" ? "month" : "week",
    date: parseDate(params.date) ?? startOfDay(today),
  };
}

export function getWeekDays(date: Date): Date[] {
  const start = startOfWeek(date);
  return Array.from({ length: 7 }, (_, index) => addDays(start, index));
}

/** 月表示の日付グリッド。その月を含む週を、日曜日始まりで返す。 */
export function getMonthGrid(date: Date): Date[][] {
  const first = new Date(date.getFullYear(), date.getMonth(), 1);
  const last = new Date(date.getFullYear(), date.getMonth() + 1, 0);
  const gridStart = startOfWeek(first);
  const gridEnd = addDays(startOfWeek(last), 7);
  const weeks: Date[][] = [];
  for (let cursor = gridStart; cursor < gridEnd; cursor = addDays(cursor, 7)) {
    weeks.push(getWeekDays(cursor));
  }
  return weeks;
}

/** 空き照会の期間。`to` は含まない（週は翌週の日曜 0:00、月はグリッドの翌日 0:00）。 */
export function getVisibleRange(view: CalendarView, date: Date): { from: Date; to: Date } {
  if (view === "week") {
    const from = startOfWeek(date);
    return { from, to: addDays(from, 7) };
  }
  const weeks = getMonthGrid(date);
  const from = weeks[0][0];
  return { from, to: addDays(weeks[weeks.length - 1][6], 1) };
}

/** 前へ（-1）または次へ（1）の移動先の基準日。週表示は 1 週間、月表示は 1 か月ずつ。 */
export function shiftDate(view: CalendarView, date: Date, direction: -1 | 1): Date {
  return view === "week" ? addDays(date, 7 * direction) : addMonths(date, direction);
}

export function formatDate(date: Date): string {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

/** `datetime-local` 入力の値の形式（`YYYY-MM-DDTHH:mm`）。 */
export function formatLocalDateTime(date: Date): string {
  return `${formatDate(date)}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

/** API の `from` / `to` の形式（`YYYY-MM-DDTHH:mm:ss`、タイムゾーンなし）。 */
export function formatApiDateTime(date: Date): string {
  return `${formatLocalDateTime(date)}:${pad(date.getSeconds())}`;
}

function overlaps(startA: Date, endA: Date, startB: Date, endB: Date): boolean {
  // 半開区間 [開始, 終了)。隣接（一方の終了が他方の開始に等しい）は重複としない。
  return startA < endB && startB < endA;
}

/** 1 時間の枠が、いずれかの占有スロットと重なるか（半開区間）。 */
export function isSlotOccupied(slotStart: Date, slots: SlotRange[]): boolean {
  const slotEnd = addHours(slotStart, 1);
  return slots.some((slot) =>
    overlaps(slotStart, slotEnd, new Date(slot.startAt), new Date(slot.endAt)),
  );
}

/** その日（0:00 から翌日 0:00）に重なる占有スロットの件数。 */
export function countSlotsOnDay(day: Date, slots: SlotRange[]): number {
  const dayStart = startOfDay(day);
  const dayEnd = addDays(dayStart, 1);
  return slots.filter((slot) =>
    overlaps(dayStart, dayEnd, new Date(slot.startAt), new Date(slot.endAt)),
  ).length;
}

/** 空き枠として選べるか。過去、無効なリソース、予約済みのいずれでもないとき true。 */
export function isSlotSelectable(args: {
  slotStart: Date;
  now: Date;
  isActive: boolean;
  slots: SlotRange[];
}): boolean {
  const { slotStart, now, isActive, slots } = args;
  return isActive && slotStart >= now && !isSlotOccupied(slotStart, slots);
}

/** 空き枠から予約申請フォームへ遷移する URL。終了は開始の 1 時間後。 */
export function buildReservationHref(resourceId: string, slotStart: Date): string {
  const query = new URLSearchParams({
    resourceId,
    startAt: formatLocalDateTime(slotStart),
    endAt: formatLocalDateTime(addHours(slotStart, 1)),
  });
  return `/reservations/new?${query.toString()}`;
}
