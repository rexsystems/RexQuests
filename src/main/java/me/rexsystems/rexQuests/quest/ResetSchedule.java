package me.rexsystems.rexQuests.quest;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;

/**
 * Works out when daily and weekly quests start over. Each period is named by the date it started on, so a player
 * whose stored name differs from the current one gets new quests.
 */
public record ResetSchedule(ZoneId zone, LocalTime dailyTime, DayOfWeek weeklyDay, LocalTime weeklyTime) {

    public ResetSchedule {
        zone = zone == null ? ZoneId.systemDefault() : zone;
        dailyTime = dailyTime == null ? LocalTime.MIDNIGHT : dailyTime;
        weeklyDay = weeklyDay == null ? DayOfWeek.MONDAY : weeklyDay;
        weeklyTime = weeklyTime == null ? LocalTime.MIDNIGHT : weeklyTime;
    }

    public ZonedDateTime periodStart(QuestPeriod period, Instant now) {
        ZonedDateTime local = now.atZone(zone);
        if (period == QuestPeriod.DAILY) {
            ZonedDateTime today = ZonedDateTime.of(local.toLocalDate(), dailyTime, zone);
            return today.isAfter(local) ? ZonedDateTime.of(local.toLocalDate().minusDays(1), dailyTime, zone) : today;
        }
        LocalDate day = local.toLocalDate().with(TemporalAdjusters.previousOrSame(weeklyDay));
        ZonedDateTime start = ZonedDateTime.of(day, weeklyTime, zone);
        return start.isAfter(local) ? ZonedDateTime.of(day.minusWeeks(1), weeklyTime, zone) : start;
    }

    public ZonedDateTime nextReset(QuestPeriod period, Instant now) {
        ZonedDateTime start = periodStart(period, now);
        LocalDate next = period == QuestPeriod.DAILY ? start.toLocalDate().plusDays(1) : start.toLocalDate().plusWeeks(1);
        return ZonedDateTime.of(next, period == QuestPeriod.DAILY ? dailyTime : weeklyTime, zone);
    }

    /**
     * @return the date the current period started on, for example {@code 2026-12-11}.
     */
    public String periodKey(QuestPeriod period, Instant now) {
        return periodStart(period, now).toLocalDate().toString();
    }
}
