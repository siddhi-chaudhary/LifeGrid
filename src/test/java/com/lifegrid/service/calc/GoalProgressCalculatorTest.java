package com.lifegrid.service.calc;

import com.lifegrid.entity.GoalStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GoalProgressCalculatorTest {

    @Test
    void progressFollowsMilestones() {
        assertThat(GoalProgressCalculator.percent(1, 4, GoalStatus.IN_PROGRESS)).isEqualTo(25);
        assertThat(GoalProgressCalculator.percent(3, 3, GoalStatus.IN_PROGRESS)).isEqualTo(100);
    }

    @Test
    void goalWithoutMilestonesIsZeroUntilCompleted() {
        assertThat(GoalProgressCalculator.percent(0, 0, GoalStatus.IN_PROGRESS)).isZero();
        assertThat(GoalProgressCalculator.percent(0, 0, GoalStatus.COMPLETED)).isEqualTo(100);
    }

    @Test
    void statusFollowsMilestoneChanges() {
        assertThat(GoalProgressCalculator.statusAfterMilestoneChange(GoalStatus.NOT_STARTED, 1, 3)).isEqualTo(GoalStatus.IN_PROGRESS);
        assertThat(GoalProgressCalculator.statusAfterMilestoneChange(GoalStatus.IN_PROGRESS, 3, 3)).isEqualTo(GoalStatus.COMPLETED);
        assertThat(GoalProgressCalculator.statusAfterMilestoneChange(GoalStatus.COMPLETED, 2, 3)).isEqualTo(GoalStatus.IN_PROGRESS);
        assertThat(GoalProgressCalculator.statusAfterMilestoneChange(GoalStatus.ON_HOLD, 1, 3)).isEqualTo(GoalStatus.ON_HOLD);
        assertThat(GoalProgressCalculator.statusAfterMilestoneChange(GoalStatus.IN_PROGRESS, 0, 0)).isEqualTo(GoalStatus.IN_PROGRESS);
    }
}
