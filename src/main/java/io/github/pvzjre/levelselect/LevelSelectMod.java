package io.github.pvzjre.levelselect;

import io.github.pvzjre.api.lifecycle.GameLifecycleEvents;
import io.github.pvzjre.api.lawn.LawnEvents;
import io.github.pvzjre.portable.lawn.GameMode;
import io.github.pvzjre.portable.lawn.LawnApp;
import io.github.pvzjre.portable.lawn.LawnCommon;
import io.github.pvzjre.portable.sexy.Common;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 冒险模式选关模组：主菜单"冒险模式"按钮改为打开选关页面
 * （一级页面选一周目/二周目，二级页面选大关，三级页面点关卡即玩）。
 *
 * <p>入口：{@code GameSelectorMixin} 拦截 GameSelector 的 Adventure 按钮按下，
 * 调 {@link #openLevelSelect()} 挂出 {@link LevelSelectScreen}。开局决策见
 * {@link LevelStart}：选关是<b>临时进入</b>（内存拨 mLevel，不写存档），权威进度在
 * 回到选关界面或退出游戏时恢复。
 */
public final class LevelSelectMod implements ModInitializer {

    public static final String MOD_ID = "pvz-level-select-mod";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("level-select 已加载：主菜单冒险按钮改为打开选关页面");
        // 退出游戏时若还停在临时关内，恢复权威进度（防止临时关号写进存档）
        GameLifecycleEvents.EXITING.register(() -> restoreTempProgress(LawnApp.gLawnApp));
        // 临时进关期间游戏自动推进（过关 -> endLevel -> 新关卡 initLevel）：
        // 中途存盘槽位与权威进度前沿跟随新关卡，否则推进后的关存不进自己的槽位
        LawnEvents.LEVEL_START.register((theBoard, theLevel, theGameMode, theBackground) -> {
            if (!sSaveRouting || theGameMode != GameMode.GAMEMODE_ADVENTURE) {
                return;
            }
            if (theLevel == sTempFrontier + 1) {
                sTempFrontier = theLevel; // 自然顺延：权威进度前沿跟随
            }
            sRoutingLevel = theLevel;
        });
    }

    /** 原版选关界面每次显示时（所有回主菜单的路径都经过）结账临时关状态。 */
    public static void onVanillaSelectorShow(LawnApp theApp) {
        restoreTempProgress(theApp);
    }

    /** 打开选关页面（已在打开状态则忽略）。在选关界面的冒险按钮被按下时调用。 */
    public static void openLevelSelect() {
        LawnApp aApp = LawnApp.gLawnApp;
        if (aApp == null || aApp.mWidgetManager == null) {
            return;
        }
        restoreTempProgress(aApp);
        if (LevelSelectScreen.findOpen(aApp) != null) {
            return;
        }
        LevelSelectScreen.ensureArt();
        LevelSelectScreen aScreen = new LevelSelectScreen(aApp);
        aScreen.resize(0, 0, aApp.mWidth, aApp.mHeight);
        aApp.mWidgetManager.addWidget(aScreen);
        aApp.mWidgetManager.setFocus(aScreen);
    }

    /**
     * 通用提示弹窗：标题 + 正文 + OK 按钮（原版消息框形态），模组内各处共用。
     *
     * @param theDialogId 模组自留的对话框 id（避免与游戏 Dialogs 及其他模组冲突）
     * @param theTitle    标题（纯文本，不经 LawnStrings 转义）
     * @param theBody     正文（纯文本）
     */
    public static void showNoticeDialog(LawnApp theApp, int theDialogId, String theTitle, String theBody) {
        theApp.lawnMessageBox(theDialogId, theTitle, theBody,
                "[DIALOG_BUTTON_OK]", "", io.github.pvzjre.portable.sexy.Dialog.BUTTONS_FOOTER);
    }

    // ------------------------------------------------------------------
    // 临时关（选关不改进度）：进关只在内存里 setLevel，不写存档；回到选关界面或退出
    // 游戏时，若走的不是进度关（自然顺延），恢复权威进度并落盘
    // ------------------------------------------------------------------

    /** 是否有临时关未结账。 */
    private static boolean sTempActive;
    /** 进入临时关之前的权威进度（mLevel）。 */
    private static int sTempFrontier;
    /** 临时进入的关卡。 */
    private static int sTempLevel;
    /** 一周目回放时临时清零的周目标记（mFinishedAdventure）与其原值。 */
    private static boolean sTempFinishedReset;
    private static int sTempFinishedAdventure;
    /** 存盘名重定向状态：临时进关期间冒险的中途存档按关卡号落到独立槽位。 */
    private static boolean sSaveRouting;
    /** 重定向的目标关卡。 */
    private static int sRoutingLevel;
    /** 重定向的周目（一二周目的槽位互相独立）。 */
    private static boolean sRoutingSecond;
    /** 最后一次进入的关卡与周目（持久化到存档键，主菜单角标显示用）。 */
    private static int sLastPlayedLevel = -1;
    private static boolean sLastPlayedSecond;
    private static boolean sLastLoaded;

    /**
     * 恢复权威进度：临时关不是进度关（玩的是回放关）时，把内存与存档的 mLevel 拨回
     * 进入前的进度，并清掉回放关的中途存盘（否则下次点进度关会走"恢复存档"错加载成
     * 回放关）；临时关恰为进度关（玩的是"下一关"）则游戏已自然顺延，中途存盘保留
     * （= 原版"继续冒险"），不动。
     */
    private static void restoreTempProgress(LawnApp theApp) {
        if (sTempActive && theApp.mPlayerInfo != null) {
            // 该关槽位有中途存盘（本关中途退出过）→ 记为"最后存档的关卡"并持久化；
            // 无存盘（获胜清除/未存过）→ 保留上一次的记录
            String aSlot = rerouteSavedGameName(GameMode.GAMEMODE_ADVENTURE,
                    theApp.mPlayerInfo.mId);
            if (aSlot != null && Files.exists(Paths.get(aSlot))) {
                recordLastPlayed(theApp, sTempLevel, sRoutingSecond);
            }
        }
        sSaveRouting = false; // 结账后回到原版命名（选关界面里的原版流程用原槽位）
        if (!sTempActive) {
            return;
        }
        sTempActive = false;
        if (theApp.mPlayerInfo == null) {
            return;
        }
        if (sTempFinishedReset) {
            // 一周目回放：恢复周目标记
            theApp.mPlayerInfo.mFinishedAdventure = sTempFinishedAdventure;
        }
        // 权威进度 = 前沿（自然顺延已被 LEVEL_START 跟随；回放关的越界推进拨回）
        if (theApp.mPlayerInfo.getLevel() != sTempFrontier) {
            theApp.mPlayerInfo.setLevel(sTempFrontier);
        }
        theApp.writeCurrentUserConfig();
    }

    /**
     * 临时进入：登记临时关状态并只在内存里把 mLevel 拨到目标关（不写存档），
     * 返回开局计划。调用方在合适的时机调 {@link #firePlan} 执行开局。
     *
     * @param theSecondPlaythrough 点击发生在二周目页
     */
    static LevelStart.Plan beginTempEntry(LawnApp theApp, int theLevel, boolean theSecondPlaythrough) {
        int aFrontier = theApp.mPlayerInfo.getLevel();
        sTempActive = true;
        sTempFrontier = aFrontier;
        sTempLevel = theLevel;
        sTempFinishedAdventure = theApp.mPlayerInfo.mFinishedAdventure;
        // 一周目页回放（已通关后）：临时清周目标记，游戏按一周目规则运行该关
        // （原版 1-1：半草皮 + 戴夫开场，而非 F1-1 的全草皮）
        sTempFinishedReset = !theSecondPlaythrough && sTempFinishedAdventure > 0;
        if (sTempFinishedReset) {
            theApp.mPlayerInfo.mFinishedAdventure = 0;
        }
        theApp.mPlayerInfo.setLevel(theLevel); // 仅内存，不写存档
        // 冒险存盘名重定向（临时进关期间生效）：中途存盘按关卡号落到独立槽位
        // （game<档>_<1000+关>.v4，模式号段远离真实模式），玩别的关不再互相覆盖
        sSaveRouting = true;
        sRoutingLevel = theLevel;
        sRoutingSecond = theSecondPlaythrough;
        LevelStart.Plan aPlan = LevelStart.plan(theLevel, theSecondPlaythrough,
                aFrontier, theApp.hasFinishedAdventure(), theApp.saveFileExists());
        if (sTempFinishedReset) {
            // 一周目回放：永不播开场电影；该关槽位有中途存盘则续玩，否则全新开进该关
            aPlan = theApp.saveFileExists() ? LevelStart.Plan.RESUME_SAVE : LevelStart.Plan.PLAY_FRESH;
        }
        return aPlan;
    }

    /** 执行开局计划：开场电影 / 恢复中途存档 / 直接进完整关卡流程。 */
    static void firePlan(LawnApp theApp, LevelStart.Plan thePlan) {
        switch (thePlan) {
        case PLAY_MOVIE -> theApp.preNewGame(GameMode.GAMEMODE_INTRO, false);
        case RESUME_SAVE -> theApp.preNewGame(GameMode.GAMEMODE_ADVENTURE, true);
        case PLAY_FRESH -> theApp.preNewGame(GameMode.GAMEMODE_ADVENTURE, false);
        }
    }

    /**
     * 用选定的关卡开局（临时进入，不写存档进度）。进度权威值始终是当前的 mLevel：
     * 一周目未通关即一周目进度；通关后即二周目进度（二周目通关由游戏自然循环回第 1 关）。
     * 开局决策见 {@link LevelStart#plan}。
     *
     * @param theSecondPlaythrough 点击发生在二周目页
     */
    static void startLevel(LawnApp theApp, int theLevel, boolean theSecondPlaythrough) {
        LevelStart.Plan aPlan = beginTempEntry(theApp, theLevel, theSecondPlaythrough);
        // 通用续玩：本关槽位有中途存盘 → 恢复该关的关卡进度（覆盖 FRESH；
        // 真新档没有槽位存盘，开场电影分支不受影响）
        if (aPlan == LevelStart.Plan.PLAY_FRESH && theApp.saveFileExists()) {
            aPlan = LevelStart.Plan.RESUME_SAVE;
        }
        firePlan(theApp, aPlan);
    }

    // ------------------------------------------------------------------
    // 存盘名重定向（LawnCommonMixin 调用）：迷你游戏/解谜/生存的"一关一槽"来自
    // 存盘名按模式号区分（game<档>_<模式号>）；临时进关期间把冒险的中途存盘映射到
    // 空闲模式号段 1000+关，即可在不动存档读写逻辑的前提下获得同样的每关独立槽位
    // ------------------------------------------------------------------

    /**
     * 冒险中途存盘名重定向。
     *
     * @return 重定向后的存盘名；{@code null} = 不重定向，走原版命名
     */
    public static String rerouteSavedGameName(int theGameMode, int theProfileId) {
        if (sSaveRouting && theGameMode == GameMode.GAMEMODE_ADVENTURE) {
            int aModeKey = (sRoutingSecond ? 1500 : 1000) + sRoutingLevel;
            return LawnCommon.getSavedGameName(aModeKey, theProfileId);
        }
        return null;
    }

    /** 同 {@link #rerouteSavedGameName}，用于旧版 .dat 名（重定向到永不存在的槽位）。 */
    public static String rerouteLegacySavedGameName(int theGameMode, int theProfileId) {
        if (sSaveRouting && theGameMode == GameMode.GAMEMODE_ADVENTURE) {
            int aModeKey = (sRoutingSecond ? 2500 : 2000) + sRoutingLevel;
            return LawnCommon.getSavedGameName(aModeKey, theProfileId);
        }
        return null;
    }

    // ------------------------------------------------------------------
    // "最后存档的关卡"记录：userdata/game<档>_last.json（模组自有小文件，随档案走）
    // ------------------------------------------------------------------

    private static final String LAST_LEVEL_RELATIVE_PATH = "userdata/game%d_last.json";

    /** 读取（懒加载缓存，按档案 id 失效）：{@code null} = 无记录（角标回落默认 1-1）。 */
    public static int[] lastPlayedLevel(LawnApp theApp) {
        int aProfileId = theApp.mPlayerInfo.mId;
        if (sLastLoadedForId != aProfileId) {
            sLastLoadedForId = aProfileId;
            sLastPlayedLevel = -1;
            sLastPlayedSecond = false;
            try {
                String aJson = Files.readString(Paths.get(Common.getAppDataPath(
                        String.format(LAST_LEVEL_RELATIVE_PATH, aProfileId))));
                java.util.regex.Matcher m = java.util.regex.Pattern.compile(
                        "\"level\"\\s*:\\s*(-?\\d+)").matcher(aJson);
                if (m.find()) {
                    sLastPlayedLevel = Integer.parseInt(m.group(1));
                }
                sLastPlayedSecond = aJson.matches("(?s).*\"second\"\\s*:\\s*true.*");
            } catch (IOException | RuntimeException ignored) {
                // 文件缺失/非法：无记录
            }
        }
        return sLastPlayedLevel > 0 ? new int[] {sLastPlayedLevel, sLastPlayedSecond ? 1 : 0} : null;
    }

    private static int sLastLoadedForId = -1;

    /** 记录并持久化"最后存档的关卡"。 */
    private static void recordLastPlayed(LawnApp theApp, int theLevel, boolean theSecond) {
        sLastPlayedLevel = theLevel;
        sLastPlayedSecond = theSecond;
        sLastLoadedForId = theApp.mPlayerInfo.mId;
        try {
            Path aPath = Paths.get(Common.getAppDataPath(
                    String.format(LAST_LEVEL_RELATIVE_PATH, theApp.mPlayerInfo.mId)));
            if (aPath.getParent() != null) {
                Files.createDirectories(aPath.getParent());
            }
            Files.writeString(aPath, "{\n"
                    + "  \"level\": " + theLevel + ",\n"
                    + "  \"second\": " + theSecond + "\n}\n");
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("保存最后存档关卡失败", e);
        }
    }
}
