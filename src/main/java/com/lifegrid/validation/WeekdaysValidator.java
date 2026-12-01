package com.lifegrid.validation;

import com.lifegrid.service.calc.HabitStatsCalculator;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class WeekdaysValidator implements ConstraintValidator<ValidWeekdays, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) return true; // @NotBlank handles missing values
        return !HabitStatsCalculator.parseWeekdays(value).isEmpty();
    }
}
