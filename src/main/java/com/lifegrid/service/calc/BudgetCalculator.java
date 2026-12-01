package com.lifegrid.service.calc;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Pure budget / progress maths shared by the budget, savings and analytics features. */
public final class BudgetCalculator {

    private BudgetCalculator() {}

    public enum Level { OK, WARNING, REACHED, EXCEEDED }

    public record Status(BigDecimal limit, BigDecimal spent, BigDecimal remaining, int percentUsed, Level level) {}

    public static Status evaluate(BigDecimal limit, BigDecimal spent) {
        BigDecimal safeSpent = spent == null ? BigDecimal.ZERO : spent;
        BigDecimal remaining = limit.subtract(safeSpent);
        int cmp = safeSpent.compareTo(limit);
        Level level;
        if (limit.signum() <= 0) {
            level = safeSpent.signum() > 0 ? Level.EXCEEDED : Level.OK;
        } else if (cmp > 0) {
            level = Level.EXCEEDED;
        } else if (cmp == 0) {
            level = Level.REACHED;
        } else if (safeSpent.multiply(BigDecimal.valueOf(100)).compareTo(limit.multiply(BigDecimal.valueOf(75))) >= 0) {
            level = Level.WARNING;
        } else {
            level = Level.OK;
        }
        return new Status(limit, safeSpent, remaining, percent(safeSpent, limit), level);
    }

    /** Whole-number percentage of part/whole, 0 when whole is zero. Not capped. */
    public static int percent(BigDecimal part, BigDecimal whole) {
        if (whole == null || whole.signum() <= 0 || part == null) return 0;
        return part.multiply(BigDecimal.valueOf(100)).divide(whole, 0, RoundingMode.HALF_UP).intValue();
    }
}
