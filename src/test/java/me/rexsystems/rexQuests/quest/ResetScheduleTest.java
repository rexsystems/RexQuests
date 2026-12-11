package me.rexsystems.rexQuests.quest;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ResetScheduleTest {

    private static final ZoneId ZONE = ZoneId.of("Europe/Bucharest");
    private final ResetSchedule schedule = new ResetSchedule(ZONE, LocalTime.of(6, 0), DayOfWeek.MONDAY, LocalTime.of(6, 0));

    private static Instant at(int year, int month, int day, int hour, int minute) {
        return ZonedDateTime.of(year, month, day, hour, minute, 0, 0, ZONE).toInstant();
    }

    @Test
    void dailyKeyBeforeResetTimeBelongsToYesterday() {
        assertEquals("2026-12-10", schedule.periodKey(QuestPeriod.DAILY, at(2026, 12, 11, 5, 59)));
        assertEquals("2026-12-11", schedule.periodKey(QuestPeriod.DAILY, at(2026, 12, 11, 6, 0)));
        assertEquals("2026-12-11", schedule.periodKey(QuestPeriod.DAILY, at(2026, 12, 11, 23, 59)));
    }

    @Test
    void weeklyKeyIsTheMondayItStarted() {
        // 2026-12-11 is a Friday; the week started on Monday 2026-12-07.
        assertEquals("2026-12-07", schedule.periodKey(QuestPeriod.WEEKLY, at(2026, 12, 11, 12, 0)));
        // Monday before 06:00 still belongs to the previous week.
        assertEquals("2026-11-30", schedule.periodKey(QuestPeriod.WEEKLY, at(2026, 12, 7, 5, 0)));
        assertEquals("2026-12-07", schedule.periodKey(QuestPeriod.WEEKLY, at(2026, 12, 7, 6, 0)));
    }

    @Test
    void nextResetIsTheFollowingBoundary() {
        assertEquals(at(2026, 12, 12, 6, 0), schedule.nextReset(QuestPeriod.DAILY, at(2026, 12, 11, 21, 0)).toInstant());
        assertEquals(at(2026, 12, 11, 6, 0), schedule.nextReset(QuestPeriod.DAILY, at(2026, 12, 11, 3, 0)).toInstant());
        assertEquals(at(2026, 12, 14, 6, 0), schedule.nextReset(QuestPeriod.WEEKLY, at(2026, 12, 11, 21, 0)).toInstant());
    }

    @Test
    void keyChangesAcrossTheReset() {
        assertNotEquals(schedule.periodKey(QuestPeriod.DAILY, at(2026, 12, 11, 5, 59)),
                schedule.periodKey(QuestPeriod.DAILY, at(2026, 12, 11, 6, 1)));
    }

    @Test
    void survivesDaylightSavingChange() {
        ResetSchedule night = new ResetSchedule(ZONE, LocalTime.of(3, 30), DayOfWeek.SUNDAY, LocalTime.of(3, 30));
        // Clocks jump from 03:00 to 04:00 on 2026-03-29 in Bucharest, so 03:30 does not exist that day.
        Instant afterJump = at(2026, 3, 29, 12, 0);
        assertEquals("2026-03-29", night.periodKey(QuestPeriod.DAILY, afterJump));
        assertEquals("2026-03-29", night.periodKey(QuestPeriod.WEEKLY, afterJump));
    }
}
