package com.lifegrid.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/** A habit frequency: "DAILY" or a comma separated list of weekdays such as "MON,WED,FRI". */
@Documented
@Constraint(validatedBy = WeekdaysValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidWeekdays {
    String message() default "Choose daily or at least one weekday";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
