package com.lifegrid.service.calc;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class HabitStatsCalculatorTest {

    // 2026-11-30 is a Monday
    private static final LocalDate MON = LocalDate.of(2026, 11, 30);
    private static final Set<DayOfWeek> MON_WED_FRI = EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY);

    @Test
    void parsesAndNormalisesWeekdays() {
        assertThat(HabitStatsCalculator.normaliseWeekdays("daily")).isEqualTo("MON,TUE,WED,THU,FRI,SAT,SUN");
        assertThat(HabitStatsCalculator.normaliseWeekdays("fri, mon")).isEqualTo("MON,FRI");
        assertThat(HabitStatsCalculator.parseWeekdays("nonsense")).isEmpty();
    }

    @Test
    void restDaysAreNotCountedAsMissed() {
        // Mon/Wed/Fri habit, all three completed in the week, evaluated on Sunday
        Set<LocalDate> done = Set.of(MON, MON.plusDays(2), MON.plusDays(4));
        HabitStatsCalculator.Stats stats = HabitStatsCalculator.compute(MON, MON_WED_FRI, done, MON.plusDays(6));

        assertThat(stats.scheduledDays()).isEqualTo(3);
        assertThat(stats.completedDays()).isEqualTo(3);
        assertThat(stats.completionPercent()).isEqualTo(100);
        assertThat(stats.currentStreak()).isEqualTo(3);
        assertThat(stats.longestStreak()).isEqualTo(3);
    }

    @Test
    void missedScheduledDayBreaksTheCurrentStreakButKeepsTheLongest() {
        Set<LocalDate> done = new HashSet<>(Set.of(MON, MON.plusDays(2)));       // Mon, Wed done; Fri missed
        done.add(MON.plusDays(7));                                                  // next Mon done
        HabitStatsCalculator.Stats stats = HabitStatsCalculator.compute(MON, MON_WED_FRI, done, MON.plusDays(8));

        assertThat(stats.longestStreak()).isEqualTo(2);
        assertThat(stats.currentStreak()).isEqualTo(1);
        assertThat(stats.scheduledDays()).isEqualTo(4);
        assertThat(stats.completedDays()).isEqualTo(3);
        assertThat(stats.completionPercent()).isEqualTo(75);
    }

    @Test
    void pendingTodayDoesNotBreakTheStreakOrLowerThePercentage() {
        Set<LocalDate> done = Set.of(MON, MON.plusDays(2));
        LocalDate friday = MON.plusDays(4); // scheduled, not yet done
        HabitStatsCalculator.Stats stats = HabitStatsCalculator.compute(MON, MON_WED_FRI, done, friday);

        assertThat(stats.currentStreak()).isEqualTo(2);
        assertThat(stats.completionPercent()).isEqualTo(100);
    }

    @Test
    void daysBeforeTheStartDateAreNeverScheduled() {
        assertThat(HabitStatsCalculator.isScheduled(MON, MON_WED_FRI, MON.minusDays(7))).isFalse();
        assertThat(HabitStatsCalculator.isScheduled(MON, MON_WED_FRI, MON)).isTrue();
        assertThat(HabitStatsCalculator.isScheduled(MON, MON_WED_FRI, MON.plusDays(1))).isFalse();
    }

    @Test
    void habitStartingInTheFutureHasNoStats() {
        HabitStatsCalculator.Stats stats = HabitStatsCalculator.compute(MON.plusDays(10), MON_WED_FRI, Set.of(), MON);
        assertThat(stats.scheduledDays()).isZero();
        assertThat(stats.completionPercent()).isZero();
        assertThat(stats.currentStreak()).isZero();
    }

    @Test
    void rangeCountIgnoresDaysAfterToday() {
        HabitStatsCalculator.RangeCount count = HabitStatsCalculator.count(
                MON, EnumSet.allOf(DayOfWeek.class), Set.of(MON), MON, MON.plusDays(30), MON.plusDays(2));
        // Mon done, Tue missed, Wed is today and pending (not counted)
        assertThat(count.scheduled()).isEqualTo(2);
        assertThat(count.completed()).isEqualTo(1);
        assertThat(count.percent()).isEqualTo(50);
    }
}
