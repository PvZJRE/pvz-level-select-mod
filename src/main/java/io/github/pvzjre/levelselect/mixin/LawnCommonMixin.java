package io.github.pvzjre.levelselect.mixin;

import io.github.pvzjre.levelselect.LevelSelectMod;
import io.github.pvzjre.portable.lawn.LawnCommon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 冒险中途存盘的"一关一槽"：临时进关期间（LevelSelectMod 的存盘名重定向状态激活时），
 * 把冒险模式的中途存盘名从固定的 {@code game<档>_0} 重定向到按关卡号的
 * {@code game<档>_<1000+关>}——迷你游戏/解谜/生存的每关独立槽位正是来自存盘名按模式号
 * 区分的既有机制，这里只是把冒险临时关借用进同一个空闲号段。存盘与读盘都在保存/加载
 * 时刻现算文件名，所以重定向对两条路径同时生效。
 */
@Mixin(LawnCommon.class)
public class LawnCommonMixin {

    // LawnCommon::GetSavedGameName (LawnCommon.cpp:165-168)
    @Inject(method = "getSavedGameName(II)Ljava/lang/String;", at = @At("HEAD"), cancellable = true)
    private static void levelselect$routeSavedGameName(int theGameMode, int theProfileId,
            CallbackInfoReturnable<String> cir) {
        String aRerouted = LevelSelectMod.rerouteSavedGameName(theGameMode, theProfileId);
        if (aRerouted != null) {
            cir.setReturnValue(aRerouted);
        }
    }

    // LawnCommon::GetLegacySavedGameName (LawnCommon.cpp:170-173)
    @Inject(method = "getLegacySavedGameName(II)Ljava/lang/String;", at = @At("HEAD"), cancellable = true)
    private static void levelselect$routeLegacySavedGameName(int theGameMode, int theProfileId,
            CallbackInfoReturnable<String> cir) {
        String aRerouted = LevelSelectMod.rerouteLegacySavedGameName(theGameMode, theProfileId);
        if (aRerouted != null) {
            cir.setReturnValue(aRerouted);
        }
    }
}
