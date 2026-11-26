package io.github.pvzjre.levelselect;

import io.github.pvzjre.portable.sexy.SexyAppBase;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 选关模组的展示文本：从 {@code /assets/lang/en_us.json} 与 {@code /assets/lang/zh_cn.json}
 * 读取（扁平 key→string 的 JSON）。语言判定跟随游戏本体——LawnStrings 首句的
 * {@code [LOCALE]}（中文版为 "Simplified Chinese_China Mainland"，英文版为
 * "English_United States" 或不存在）：LOCALE 含 "Chinese" 时 zh_cn 逐键覆盖 en_us
 * （键缺失回落 en_us），否则（英文或其他语言/键不存在）直接用 en_us；键完全缺失时
 * 返回键名本身（便于发现缺翻译）。
 */
public final class LevelSelectLang {

    private static Map<String, String> sStrings;

    private LevelSelectLang() {
    }

    /** 取展示文本：当前语言缺失回落 en_us，再缺失返回键名本身。 */
    public static String get(String theKey) {
        ensureLoaded();
        String aText = sStrings.get(theKey);
        return aText != null ? aText : theKey;
    }

    private static void ensureLoaded() {
        if (sStrings != null) {
            return;
        }
        Map<String, String> aStrings = parse(read("/assets/lang/en_us.json"));
        // 语言跟随游戏本体：LawnStrings [LOCALE]（中文版 "Simplified Chinese_China
        // Mainland"）含 "Chinese" → zh_cn 覆盖；英文/不存在 → 仅 en_us
        String aLocale = SexyAppBase.current != null
                ? SexyAppBase.current.getString("LOCALE", "") : "";
        if (aLocale.contains("Chinese")) {
            aStrings.putAll(parse(read("/assets/lang/zh_cn.json")));
        }
        sStrings = aStrings;
    }

    private static String read(String thePath) {
        try (InputStream anIn = LevelSelectLang.class.getResourceAsStream(thePath)) {
            if (anIn == null) {
                return "";
            }
            return new String(anIn.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "";
        }
    }

    /** 最小扁平 JSON 解析：只取 "key": "value" 字符串对（支持 \" 等常见转义）。 */
    private static Map<String, String> parse(String theJson) {
        Map<String, String> aMap = new LinkedHashMap<>();
        Matcher m = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
                .matcher(theJson);
        while (m.find()) {
            aMap.put(unescape(m.group(1)), unescape(m.group(2)));
        }
        return aMap;
    }

    /** 测试辅助：解析指定 JSON 文本。 */
    static Map<String, String> parseForTest(String theJson) {
        return parse(theJson);
    }

    /** 测试辅助：在指定表上查键（回落键名本身，不走加载缓存）。 */
    static String getForTest(String theKey, Map<String, String> theTable) {
        String aText = theTable.get(theKey);
        return aText != null ? aText : theKey;
    }

    private static String unescape(String theText) {
        return theText.replace("\\\"", "\"").replace("\\\\", "\\").replace("\\n", "\n");
    }
}
