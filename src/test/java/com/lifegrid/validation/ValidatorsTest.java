package com.lifegrid.validation;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ValidatorsTest {

    private final StrongPasswordValidator password = new StrongPasswordValidator();
    private final WeekdaysValidator weekdays = new WeekdaysValidator();

    @Test
    void passwordNeedsLengthLetterAndDigit() {
        assertThat(password.isValid("abc12345", null)).isTrue();
        assertThat(password.isValid("short1", null)).isFalse();
        assertThat(password.isValid("onlyletters", null)).isFalse();
        assertThat(password.isValid("123456789", null)).isFalse();
        assertThat(password.isValid("a1".repeat(40), null)).isFalse(); // longer than BCrypt's 72 byte limit
    }

    @Test
    void weekdaysAcceptDailyOrNamedDays() {
        assertThat(weekdays.isValid("DAILY", null)).isTrue();
        assertThat(weekdays.isValid("MON,WED,FRI", null)).isTrue();
        assertThat(weekdays.isValid("FUNDAY", null)).isFalse();
    }
}
