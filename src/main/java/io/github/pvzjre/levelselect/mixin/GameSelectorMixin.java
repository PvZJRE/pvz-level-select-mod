package io.github.pvzjre.levelselect.mixin;

import io.github.pvzjre.levelselect.LevelSelectMod;
import io.github.pvzjre.portable.lawn.LawnApp;
import io.github.pvzjre.portable.lawn.widget.GameSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 拦截主菜单选关界面的"冒险模式"按钮（GameSelector.java:1623 的 Adventure 分支）：
 * 打开本模组的选关页面。其余按钮（小游戏/解谜/生存/图鉴等）不受影响。
 * 另：二周目通关后把原版"关卡 *-*"数字补丁显示的关卡号替换为最后存档的关卡
 * （原版数字贴图与坐标原样复用，无横杠样式不变）。
 */
@Mixin(GameSelector.class)
public class GameSelectorMixin {

    @Shadow(remap = false)
    public int mLevel;

    /** Redirect 期间捕获的原 mLevel（TAIL 恢复用）。 */
    @Unique
    private int levelselect$origLevel;

    // GameSelector::ButtonDepress (GameSelector.cpp:1176)
    @Inject(method = "buttonDepress(I)V", at = @At("HEAD"), cancellable = true)
    private void levelselect$interceptAdventure(int theId, CallbackInfo ci) {
        if (theId == GameSelector.GameSelector_Adventure) {
            LevelSelectMod.openLevelSelect();
            ci.cancel();
        }
    }

    /**
     * 二周目通关后（finished ≥ 2）原版数字补丁固定显示"1-1"（进度循环回 1）——在数字块
     * 入口处把 {@code mLevel} 临时换成最后存档的关卡（无记录 = 1），原版块照常绘制，
     * 数字贴图/坐标/无横杠样式全部原样；块尾（TAIL）恢复原值。
     */
    @Redirect(method = "drawOverlay(Lio/github/pvzjre/portable/sexy/graphics/Graphics;)V",
            at = @At(value = "INVOKE",
                    target = "Lio/github/pvzjre/portable/lawn/LawnApp;isIceDemo()Z"))
    private boolean levelselect$swapNumberLevel(LawnApp theApp) {
        levelselect$origLevel = mLevel;
        if (theApp.mPlayerInfo != null && theApp.mPlayerInfo.mFinishedAdventure >= 2) {
            int[] aLast = LevelSelectMod.lastPlayedLevel(theApp);
            mLevel = aLast != null ? aLast[0] : 1;
        }
        return theApp.isIceDemo();
    }

    // GameSelector::DrawOverlay 尾部：数字块已绘制完，恢复 mLevel 原值
    @Inject(method = "drawOverlay(Lio/github/pvzjre/portable/sexy/graphics/Graphics;)V",
            at = @At("TAIL"))
    private void levelselect$restoreNumberLevel(CallbackInfo ci) {
        if (mLevel != levelselect$origLevel) {
            mLevel = levelselect$origLevel;
        }
    }
}
