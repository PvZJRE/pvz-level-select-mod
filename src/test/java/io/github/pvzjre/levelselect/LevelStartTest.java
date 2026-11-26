package io.github.pvzjre.levelselect;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import io.github.pvzjre.levelselect.LevelStart.Plan;

/**
 * {@link LevelStart#plan} 的决策表覆盖——选关点击的三条开局通道
 * （播开场电影 / 恢复中途存档 / 直接进关）。
 */
public class LevelStartTest {

    // ---- 一周目：开场电影只属于"新档首次 1-1" ----

    @Test
    public void theFreshFirstLevel1PlaysTheMovie() {
        // 新档（进度 1-1、未通关冒险、无中途存档）首次点 1-1
        assertEquals(Plan.PLAY_MOVIE, LevelStart.plan(1, false, 1, false, false));
    }

    @Test
    public void theFreshFirstLevel1ResumesWhenAMidLevelSaveExists() {
        // 有中途存档时恢复存档优先于电影（原版电影条件本身要求无存档）
        assertEquals(Plan.RESUME_SAVE, LevelStart.plan(1, false, 1, false, true));
    }

    @Test
    public void theCompletedLevel1ReentrySkipsTheMovie() {
        // 进度已越过 1-1（如 3-10）后回玩 1-1：不播电影，直接进关
        assertEquals(Plan.PLAY_FRESH, LevelStart.plan(1, false, 30, false, false));
    }

    @Test
    public void theFinishedAdventureReplayOfLevel1SkipsTheMovie() {
        // 已通关一周目（进度重置为 1）再从一周目页点 1-1：也不播电影
        assertEquals(Plan.PLAY_FRESH, LevelStart.plan(1, false, 1, true, false));
    }

    @Test
    public void otherLevelsNeverPlayTheMovie() {
        // 当前进度关（无存档）、跳关前进、跳关后退，都不播电影
        assertEquals(Plan.PLAY_FRESH, LevelStart.plan(34, false, 34, false, false));
        assertEquals(Plan.PLAY_FRESH, LevelStart.plan(34, false, 1, false, false));
        assertEquals(Plan.PLAY_FRESH, LevelStart.plan(1, false, 34, false, false));
    }

    // ---- 当前关的中途存档恢复 ----

    @Test
    public void theFrontierLevelResumesItsSave() {
        assertEquals(Plan.RESUME_SAVE, LevelStart.plan(34, false, 34, false, true));
    }

    // ---- 二周目：任何情形都不播电影 ----

    @Test
    public void theSecondPlaythroughLevel1NeverPlaysTheMovie() {
        // F1-1（已通关、进度重置 1、无存档）：直接进关
        assertEquals(Plan.PLAY_FRESH, LevelStart.plan(1, true, 1, true, false));
        // 防御：即使状态异常（未通关也点了二周目）也不播电影
        assertEquals(Plan.PLAY_FRESH, LevelStart.plan(1, true, 1, false, false));
    }

    @Test
    public void theSecondPlaythroughResumesTheSaveOnItsFrontier() {
        assertEquals(Plan.RESUME_SAVE, LevelStart.plan(1, true, 1, true, true));
    }
}
