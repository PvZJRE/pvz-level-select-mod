package io.github.pvzjre.levelselect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.junit.jupiter.api.Test;

/**
 * 翻译资源与加载器：两个语言文件齐全、解析为扁平 key→string、get 的回落顺序。
 */
public class LevelSelectLangTest {

    private static String readResource(String thePath) throws Exception {
        try (InputStream anIn = LevelSelectLang.class.getResourceAsStream(thePath)) {
            assertNotNull(anIn, thePath + " 缺失");
            return new String(anIn.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    public void theLangFilesParseAndCoverTheKeys() throws Exception {
        Map<String, String> aZh = LevelSelectLang.parseForTest(readResource("/assets/lang/zh_cn.json"));
        Map<String, String> anEn = LevelSelectLang.parseForTest(readResource("/assets/lang/en_us.json"));

        String[] aKeys = {"levelselect.title.fallback", "levelselect.playthrough.first",
                "levelselect.playthrough.second", "levelselect.second.suffix", "levelselect.second.prefix",
                "levelselect.stage.1", "levelselect.stage.2", "levelselect.stage.3",
                "levelselect.stage.4", "levelselect.stage.5",
                "levelselect.locked.title", "levelselect.locked.body"};
        for (String aKey : aKeys) {
            assertTrue(aZh.containsKey(aKey), "zh_cn 缺键 " + aKey);
            assertTrue(anEn.containsKey(aKey), "en_us 缺键 " + aKey);
        }
        // 中文文案抽样
        assertEquals("冒险模式一周目", aZh.get("levelselect.playthrough.first"));
        assertEquals("屋顶决战", aZh.get("levelselect.stage.5"));
        // 英文文案抽样
        assertEquals("Adventure Mode - Second Playthrough", anEn.get("levelselect.playthrough.second"));
    }

    @Test
    public void theGetterFallsBackToTheKeyWhenMissing() {
        // 空解析表：get 回落键名本身
        Map<String, String> anEmpty = LevelSelectLang.parseForTest("{}");
        assertEquals("some.missing.key", LevelSelectLang.getForTest("some.missing.key", anEmpty));
        Map<String, String> aTable = LevelSelectLang.parseForTest(
                "{\n  \"some.key\": \"某个文本\"\n}");
        assertEquals("某个文本", LevelSelectLang.getForTest("some.key", aTable));
    }
}
