package io.github.pvzjre.levelselect;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

/**
 * 选关页自带素材的存在性与可解码性（图片解码走 ImageIO，不依赖游戏运行时）。
 */
public class LevelSelectArtTest {

    private static void assertArt(String thePath) throws Exception {
        try (InputStream anIn = LevelSelectMod.class.getResourceAsStream(thePath)) {
            assertNotNull(anIn, "缺少素材资源 " + thePath);
            assertNotNull(ImageIO.read(anIn), "素材无法解码 " + thePath);
        }
    }

    @Test
    public void theSelectScreenArtShipsInTheJar() throws Exception {
        assertArt("/art/levelselect/background_select.png");
        assertArt("/art/levelselect/newmain_select_first.png");
        assertArt("/art/levelselect/newmain_select_repeat.png");
        assertArt("/art/levelselect/newmain_book_seal.png");
        assertArt("/art/levelselect/newmain_book_lock.png");
        assertArt("/art/levelselect/challenge_category_gold_sunflower_new.png");
        assertArt("/art/levelselect/challenge_category_gold_sunflower.png");
        assertArt("/art/levelselect/newmain_bookmark.png");
        assertArt("/art/levelselect/newmain_page_title.png");
        assertArt("/art/levelselect/newmain_ui_close.png");
        assertArt("/art/levelselect/newmain_button_left.png");
        assertArt("/art/levelselect/newmain_button_right.png");
        assertArt("/art/levelselect/newmain_button_left_light.png");
        assertArt("/art/levelselect/newmain_button_right_light.png");
        assertArt("/art/levelselect/newmain_select_point.png");
        assertArt("/art/levelselect/newmain_select_point_light.png");
        assertArt("/art/levelselect/StageSelectFrame.png");
        assertArt("/art/levelselect/StageSelectFrameMask.png");
        assertArt("/art/levelselect/newmain_photo_lock.png");
        assertArt("/art/levelselect/newmain_background_day.png");
        assertArt("/art/levelselect/newmain_background_night.png");
        assertArt("/art/levelselect/newmain_background_universal_right.png");
        assertArt("/art/levelselect/newmain_background_yard_left.png");
        assertArt("/art/levelselect/newmain_background_pool_left.png");
        assertArt("/art/levelselect/newmain_background_roof_left.png");
        for (int i = 1; i <= 5; i++) {
            assertArt("/art/levelselect/adventure" + i + "_img.png");
            assertArt("/art/levelselect/adventure" + i + "_photo.png");
        }
        assertArt("/art/levelselect/adventure5_boss_photo.png");
    }

    @Test
    public void theModDescriptorDeclaresTheEntrypointAndMixin() throws Exception {
        try (InputStream anIn = LevelSelectMod.class.getResourceAsStream("/fabric.mod.json")) {
            assertNotNull(anIn);
            String aJson = new String(anIn.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(aJson.contains("io.github.pvzjre.levelselect.LevelSelectMod"));
            assertTrue(aJson.contains("levelselect.mixins.json"));
        }
    }
}
