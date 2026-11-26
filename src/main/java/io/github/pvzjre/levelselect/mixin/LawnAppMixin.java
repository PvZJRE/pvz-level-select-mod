package io.github.pvzjre.levelselect.mixin;

import io.github.pvzjre.levelselect.LevelSelectMod;
import io.github.pvzjre.portable.lawn.LawnApp;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 所有回到主菜单选关界面的路径（关卡退出/小游戏/解谜/生存/帮助信息退出等）都会经过
 * {@code LawnApp.showGameSelector}——在其主体执行前恢复临时关的权威进度（一周目回放的
 * 周目标记清零、临时关号回拨），使本次选关界面显示的状态与权威进度一致。
 */
@Mixin(LawnApp.class)
public class LawnAppMixin {

    // LawnApp::ShowGameSelector (LawnApp.cpp:437)
    @Inject(method = "showGameSelector()V", at = @At("HEAD"))
    private void levelselect$restoreOnSelectorShow(CallbackInfo ci) {
        LevelSelectMod.onVanillaSelectorShow(LawnApp.gLawnApp);
    }
}
