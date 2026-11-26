package io.github.pvzjre.levelselect;

/**
 * 选关点击后的开局决策（纯逻辑，不依赖游戏对象，便于单测）。
 *
 * <p>选关是<b>临时进入</b>：只在内存里把 mLevel 拨到目标关（不写存档），回到选关界面或
 * 退出游戏时由 {@code LevelSelectMod.restoreTempProgress} 恢复权威进度——因此选关本身
 * 不改动冒险模式进度。进度权威值始终是当前的 mLevel：一周目未通关即一周目进度；
 * 通关后即二周目进度（二周目通关由游戏自然循环回第 1 关）。
 *
 * <p>三条开局通道：
 * <ol>
 *   <li><b>新档首次进 1-1</b>（一周目页、点击 1-1、点击前进度也在 1-1、未通关过冒险、无中途
 *       存档）→ 播开场电影（GAMEMODE_INTRO），电影结束由游戏自动接一周目 1-1——与原版
 *       GameSelector.java:1031 的 vanilla 链路一致；</li>
 *   <li><b>点的关与当前进度相同且有中途存档</b> → 恢复存档（vanilla 的"继续冒险"行为）；</li>
 *   <li><b>其余</b>（回玩已完成的关卡、玩到进度关）→ 直接进入该关的完整关卡流程。</li>
 * </ol>
 */
public final class LevelStart {

    /** 选中一个关卡后的开局方式。 */
    public enum Plan {
        /** 播 GAMEMODE_INTRO 开场电影（新档首次 1-1），结束自动接 1-1。 */
        PLAY_MOVIE,
        /** 恢复该关的中途存档（preNewGame 的 lookForSavedGame 通道）。 */
        RESUME_SAVE,
        /** 直接开新局进入该关（完整关卡过场；中途存档会被 preNewGame 顺带清除）。 */
        PLAY_FRESH
    }

    private LevelStart() {
    }

    /**
     * 决策一个选关点击的开局方式。
     *
     * @param theLevel             被点击的关卡（1..50；二周目页与一周目页共用同一套关卡编号）
     * @param theSecondPlaythrough 点击发生在二周目页
     * @param thePreLevel          点击前的冒险进度（mPlayerInfo.getLevel()）
     * @param theFinishedAdventure 是否已通关过一周目（mFinishedAdventure &gt; 0）
     * @param theSaveExists        是否存在冒险中途存档（saveFileExists()）
     */
    public static Plan plan(int theLevel, boolean theSecondPlaythrough, int thePreLevel,
            boolean theFinishedAdventure, boolean theSaveExists) {
        if (!theSecondPlaythrough && theLevel == 1 && thePreLevel == 1
                && !theFinishedAdventure && !theSaveExists) {
            return Plan.PLAY_MOVIE;
        }
        if (theLevel == thePreLevel && theSaveExists) {
            return Plan.RESUME_SAVE;
        }
        return Plan.PLAY_FRESH;
    }
}
