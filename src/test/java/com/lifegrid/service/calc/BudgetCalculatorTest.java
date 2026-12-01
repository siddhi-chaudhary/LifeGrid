package com.lifegrid.service.calc;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class BudgetCalculatorTest {

    private static BigDecimal n(String v) { return new BigDecimal(v); }

    @Test
    void belowSeventyFivePercentIsOk() {
        BudgetCalculator.Status s = BudgetCalculator.evaluate(n("10000"), n("7499"));
        assertThat(s.level()).isEqualTo(BudgetCalculator.Level.OK);
        assertThat(s.remaining()).isEqualByComparingTo("2501");
    }

    @Test
    void exactlySeventyFivePercentWarns() {
        BudgetCalculator.Status s = BudgetCalculator.evaluate(n("10000"), n("7500"));
        assertThat(s.level()).isEqualTo(BudgetCalculator.Level.WARNING);
        assertThat(s.percentUsed()).isEqualTo(75);
    }

    @Test
    void exactlyTheLimitIsReachedNotExceeded() {
        BudgetCalculator.Status s = BudgetCalculator.evaluate(n("5000"), n("5000.00"));
        assertThat(s.level()).isEqualTo(BudgetCalculator.Level.REACHED);
        assertThat(s.remaining()).isEqualByComparingTo("0");
    }

    @Test
    void overTheLimitIsExceededWithNegativeRemaining() {
        BudgetCalculator.Status s = BudgetCalculator.evaluate(n("5000"), n("5600"));
        assertThat(s.level()).isEqualTo(BudgetCalculator.Level.EXCEEDED);
        assertThat(s.remaining()).isEqualByComparingTo("-600");
        assertThat(s.percentUsed()).isEqualTo(112);
    }

    @Test
    void percentHandlesZeroWhole() {
        assertThat(BudgetCalculator.percent(n("10"), BigDecimal.ZERO)).isZero();
        assertThat(BudgetCalculator.percent(n("2500"), n("10000"))).isEqualTo(25);
    }
}
