package com.example.bookflow.domain;

/**
 * 予約の繰り返しの種類。
 *
 * <p>{@code reservations.recurrence_type} に文字列で保存される（V002 の CHECK 制約と一致させる）。
 */
public enum RecurrenceType {
  /** 繰り返さない（デフォルト）。 */
  NONE,
  /** 毎週（開始日時から 7 日ごと）。 */
  WEEKLY,
  /** 毎月（開始日時から 1 か月ごと。その月に同じ日がなければ月末に寄せる）。 */
  MONTHLY
}
