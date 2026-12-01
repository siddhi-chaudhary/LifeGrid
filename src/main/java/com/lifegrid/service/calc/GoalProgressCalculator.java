package com.lifegrid.service.calc;

import com.lifegrid.entity.GoalStatus;

/** Goal progress is driven by milestones; a goal without milestones is 0% until it is marked completed. */
public final class GoalProgressCalculator {

    private GoalProgressCalculator() {}

    public static int percent(int done, int total, GoalStatus status) {
        if (total > 0) return (int) Math.round(done * 100.0 / total);
        return status == GoalStatus.COMPLETED ? 100 : 0;
    }

    /** Status that follows from a milestone change. */
    public static GoalStatus statusAfterMilestoneChange(GoalStatus current, int done, int total) {
        if (total == 0) return current;
        if (done == total) return GoalStatus.COMPLETED;
        if (current == GoalStatus.COMPLETED) return GoalStatus.IN_PROGRESS;
        if (done > 0 && current == GoalStatus.NOT_STARTED) return GoalStatus.IN_PROGRESS;
        return current;
    }
}
