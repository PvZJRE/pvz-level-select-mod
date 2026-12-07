package io.github.pvzjre.levelselect;

import java.util.ArrayList;
import java.util.List;

import io.github.pvzjre.api.resource.ModImages;
import io.github.pvzjre.portable.lawn.ImageID;
import io.github.pvzjre.portable.lawn.GameMode;
import io.github.pvzjre.portable.lawn.LawnCommon;
import io.github.pvzjre.portable.lawn.LawnApp;
import io.github.pvzjre.portable.lawn.MusicTune;
import io.github.pvzjre.portable.lawn.ReanimLoopType;
import io.github.pvzjre.portable.lawn.ReanimationType;
import io.github.pvzjre.portable.lawn.Resources;
import io.github.pvzjre.portable.lawn.SeedPacket;
import io.github.pvzjre.portable.lawn.SeedType;
import io.github.pvzjre.portable.lawn.SoundType;
import io.github.pvzjre.portable.lawn.ZombieType;
import io.github.pvzjre.portable.pvzp.reanim.Reanimation;
import io.github.pvzjre.portable.sexy.Color;
import io.github.pvzjre.portable.sexy.KeyCode;
import io.github.pvzjre.portable.sexy.Rect;
import io.github.pvzjre.portable.sexy.Widget;
import io.github.pvzjre.portable.sexy.WidgetManager;
import io.github.pvzjre.portable.sexy.graphics.Font;
import io.github.pvzjre.portable.sexy.graphics.Graphics;
import io.github.pvzjre.portable.sexy.graphics.Image;
import io.github.pvzjre.portable.sexy.graphics.MemoryImage;

/**
 * 选关页面：覆盖在 GameSelector 之上的全屏透明控件，三级页面。
 *
 * <ul>
 *   <li><b>一级页面</b>（周目选择）：顶部 {@code newmain_page_title} 木牌作标题框，书本封面
 *       轮播（手机版无尽页同款：一次一张居中大卡，相邻卡在屏幕边缘探出一角，左右翻页
 *       箭头 + 底部圆点指示 + 鼠标拖拽，滑动动画吸附）；木牌标题实时显示当前焦点卡的
 *       名称；二周目未解锁时卡面叠加骷髅封印与锁头，点击弹"关卡未解锁"提示；右上
 *       {@code newmain_ui_close} 关闭按钮；</li>
 *   <li><b>二级页面</b>（大关选择）：同款轮播，五张大关封面卡（adventure1-5_img），标题
 *       实时显示简体大关名（僵尸来袭/黑幕降临/后院告急/迷雾重重/屋顶决战；二周目加
 *       "——二周目"后缀），每卡书签常显该大关进度 n/10；未解锁的大关（前一关未通关）
 *       叠加封印 + 锁头，点击弹提示；点击已解锁的大关进入三级页面；</li>
 *   <li><b>三级页面</b>（大关内页）：相框轮播（StageSelectFrame 相框 + adventureN_photo
 *       关卡照片，每大关 10 张，一卡一关），仅拖拽翻页（无左右箭头）；非焦点卡叠加
 *       StageSelectFrameMask 蒙版；红标签位置写关卡号（1-1 / F1-1）；锁定关的照片中央
 *       加 newmain_photo_lock；背景按大关类型选 day/night，底边装饰按大关场景选
 *       yard/pool/roof 左饰 + universal 右饰。点击已解锁的关即开打，开局决策见
 *       {@link LevelStart}。</li>
 * </ul>
 *
 * <p>素材：羊皮纸底图与内页背景（4:3）整幅等比缩放到 800×600，卡片/木牌/箭头/关闭钮按
 * 标注比例缩放，其余 1:1；矩形按钮自绘，图片素材均为模组自带图。
 */
public class LevelSelectScreen extends Widget {

    private static final int PAGE_PLAYTHROUGH = 0;
    private static final int PAGE_STAGES = 1;
    private static final int PAGE_LEVELS = 2;

    private static final int AREAS = 5;
    private static final int LEVELS_PER_AREA = 10;

    // 按钮动作
    private static final int ACTION_FIRST = 1;
    private static final int ACTION_SECOND = 2;
    private static final int ACTION_STAGE = 3;
    private static final int ACTION_LEVEL = 4;
    private static final int ACTION_CLOSE = 7;

    // 按钮形态
    private static final int KIND_BOOK = 1;
    private static final int KIND_STAGE = 2;
    private static final int KIND_FRAME = 3;
    private static final int KIND_CLOSE = 4;


    // 轮播卡（周目封面 / 大关封面，546x369）×0.8：一次一张居中，相邻卡在屏幕边缘探出
    // 一角；左右键（newmain_button_left/right 及 _light 悬停变体）翻页，底部圆点指示当前
    // 页。滑动由 update() 每帧推进，到目标位即"吸附"；也支持鼠标按住卡片区域横向拖拽
    // （松开吸附最近页）
    private static final float CARD_SCALE = 0.9f;
    private static final int CARD_SRC_W = 546;
    private static final int CARD_SRC_H = 369;
    private static final int CARD_W = (int) (CARD_SRC_W * CARD_SCALE);
    private static final int CARD_H = (int) (CARD_SRC_H * CARD_SCALE);
    private static final int CARD_X = (800 - CARD_W) / 2;
    private static final int CARD_Y = 145;
    private static final int CARD_PITCH = CARD_W + 36;
    /** 滑动动画每 tick 的推进量（游戏 100 tick/秒，满页滑动约 0.7 秒）。 */
    private static final float SLIDE_SPEED = 0.06f;
    /** 拖拽判定阈值：按下后移动超过该像素数即视为拖动（否则松开仍算点击）。 */
    private static final int DRAG_THRESHOLD = 8;

    // 翻页箭头（103x156）×0.7，垂直居中于卡片两侧；无页可翻时该侧隐藏。仅周目/大关
    // 轮播使用；大关内页按设计仅拖拽，不放箭头
    private static final float ARROW_SCALE = 0.7f;
    private static final int ARROW_SRC_W = 103;
    private static final int ARROW_SRC_H = 156;
    private static final int ARROW_W = (int) (ARROW_SRC_W * ARROW_SCALE);
    private static final int ARROW_H = (int) (ARROW_SRC_H * ARROW_SCALE);
    private static final int ARROW_X_LEFT = 24;
    private static final int ARROW_X_RIGHT = 800 - ARROW_W - 24;
    private static final int ARROW_Y = CARD_Y + (CARD_H - ARROW_H) / 2;

    // 页面指示点（newmain_select_point 21x20 / newmain_select_point_light 33x32，当前页用
    // 高亮版），底部居中一行、各点垂直对齐中线
    private static final int DOT_CY = 496;
    private static final int DOT_GAP = 14;

    /** 按下态的图片下沉量（按钮式选择器：按下微降、松开才触发）。 */
    private static final int PRESS_DIP_Y = 2;

    // 通关奖章压在卡页插画的右上区域，新旧版排版独立：
    // 周目卡（一级页）用新版 challenge_category_gold_sunflower_new（104x110）×1.36
    // （原 0.68 放大 2 倍，右移 50px）；大关卡（二级页）用旧版
    // challenge_category_gold_sunflower（102x153）×0.68。周目卡=该轮通关后显示，
    // 大关卡=该大关 10/10 后显示
    private static final float MEDAL_NEW_SCALE = 1.36f;
    private static final int MEDAL_NEW_OFFSET_X = (int) (CARD_W * 0.585f) + 27;
    private static final int MEDAL_NEW_OFFSET_Y = -3;
    private static final float MEDAL_OLD_SCALE = 0.68f;
    private static final int MEDAL_OLD_OFFSET_X = (int) (CARD_W * 0.585f);
    private static final int MEDAL_OLD_OFFSET_Y = 0;
    private static final int MEDAL_OFFSET_X = (int) (CARD_W * 0.585f);
    private static final int MEDAL_OFFSET_Y = 0;

    // 通关数量书签（newmain_bookmark，146x110）×0.47，挂卡的左下角（卡宽 8.5% 处起，
    // 底缘在卡高 77.2% 处、燕尾垂出卡底）。周目卡显示该轮 n/50（锁定卡不显示）；
    // 大关卡常显该大关 n/10（锁定卡也显示，同手机版）
    private static final float BOOKMARK_SCALE = 0.47f;
    private static final int BOOKMARK_SRC_W = 146;
    private static final int BOOKMARK_SRC_H = 110;
    private static final int BOOKMARK_W = (int) (BOOKMARK_SRC_W * BOOKMARK_SCALE);
    private static final int BOOKMARK_H = (int) (BOOKMARK_SRC_H * BOOKMARK_SCALE);
    private static final int BOOKMARK_OFFSET_X = (int) (CARD_W * 0.085f);
    private static final int BOOKMARK_OFFSET_Y = (int) (CARD_H * 0.772f);
    /** 冒险模式每轮总关数（5 大关 × 10）。 */
    private static final int TOTAL_LEVELS = AREAS * LEVELS_PER_AREA;
    /** 雪人剪影色：纯黑高不透明（夜色照片上清晰可辨；图鉴的 alpha 40 是对着
     * 浅色窗口底设计的，在夜色照片上完全不可见）。 */
    private static final Color YETI_GHOST_COLOR = new Color(0, 0, 0, 230);
    /** 照片僵尸的统一位移（屏幕像素）：全部僵尸向右 60、向上 5（僵王目标点内回扣 10 保持不动）。 */
    private static final int ZOMBIE_SHIFT_X = 60;
    private static final int ZOMBIE_SHIFT_Y = -5;

    // 锁定叠加层：封印组合（newmain_book_seal，249x200，含骷髅/锁头/红绶带）按原设计图
    // 约占卡宽 21%，位于卡宽 67.3%、卡高 29% 处；独立锁头（newmain_book_lock，114x126）
    // 按原设计图约占卡宽 10%，绝对定位在卡宽 71%、卡高 38.1% 处（不随封印组合联动）
    private static final int SEAL_SRC_W = 249;
    private static final int SEAL_SRC_H = 200;
    private static final float SEAL_SCALE = 0.36f;
    private static final int SEAL_W = (int) (SEAL_SRC_W * SEAL_SCALE);
    private static final int SEAL_H = (int) (SEAL_SRC_H * SEAL_SCALE);
    private static final int SEAL_OFFSET_X = (int) (CARD_W * 0.673f) + 17;
    private static final int SEAL_OFFSET_Y = (int) (CARD_H * 0.29f);
    private static final float LOCK_SCALE = 0.38f;
    private static final int LOCK_SRC_W = 114;
    private static final int LOCK_SRC_H = 126;
    private static final int LOCK_W = (int) (LOCK_SRC_W * LOCK_SCALE);
    private static final int LOCK_H = (int) (LOCK_SRC_H * LOCK_SCALE);
    // 锁头位置独立于封印组合（不随其联动），直接给出在卡位上的绝对偏移
    private static final int LOCK_OFFSET_X = (int) (CARD_W * 0.71f) + 16;
    private static final int LOCK_OFFSET_Y = (int) (CARD_H * 0.381f) - 5;

    // 三级页面（大关内页）：相框卡（StageSelectFrame 411x342）×0.9 轮播，仅拖拽翻页
    // （不放左右箭头，无标题与指示点）；相框内嵌关卡照片，红标签写关卡号，非焦点卡叠
    // StageSelectFrameMask 蒙版，锁定关照片中央加 newmain_photo_lock
    private static final float FRAME_SCALE = 1.0f;
    private static final int FRAME_SRC_W = 411;
    private static final int FRAME_SRC_H = 342;
    private static final int FRAME_W = (int) (FRAME_SRC_W * FRAME_SCALE);
    private static final int FRAME_H = (int) (FRAME_SRC_H * FRAME_SCALE);
    private static final int FRAME_X = (800 - FRAME_W) / 2;
    private static final int FRAME_Y = (600 - FRAME_H) / 2;
    private static final int FRAME_PITCH = (int) (FRAME_W * 1.25f);
    // 照片窗口（源图坐标换算）：相纸白区内、避开右侧红标签；照片略偏下放更显自然
    private static final int PHOTO_X = (int) (38 * FRAME_SCALE);
    private static final int PHOTO_Y = (int) (82 * FRAME_SCALE);
    private static final int PHOTO_W = (int) (290 * FRAME_SCALE);
    private static final int PHOTO_H = (int) (210 * FRAME_SCALE);
    // 红标签中心（源图坐标换算），关卡号写在这里
    private static final int BAND_CX = (int) (372 * FRAME_SCALE);
    private static final int BAND_CY = (int) (127 * FRAME_SCALE);
    // 照片锁（144x187）×0.5，居中于照片窗口
    private static final float PHOTO_LOCK_SCALE = 0.5f;
    private static final int PHOTO_LOCK_SRC_W = 144;
    private static final int PHOTO_LOCK_SRC_H = 187;
    private static final int PHOTO_LOCK_W = (int) (PHOTO_LOCK_SRC_W * PHOTO_LOCK_SCALE);
    private static final int PHOTO_LOCK_H = (int) (PHOTO_LOCK_SRC_H * PHOTO_LOCK_SCALE);

    // 内页底边装饰 ×0.45：底边对齐屏幕左右下角。背景按大关类型（白天系 = 白天/泳池/
    // 屋顶 → day，黑夜系 = 黑夜/浓雾 → night）；左饰按场景（白天/黑夜 → yard，泳池/浓雾
    // → pool，屋顶 → roof），右饰通用
    private static final float DECO_SCALE = 0.45f;

    /** 锁定提示对话框 id（游戏 Dialogs 最高 5x，修改器占 900-908，modmenu 占 920/921）。 */
    private static final int DIALOG_LOCKED = 931;

    // ------------------------------------------------------------------
    // 大关内页僵尸分布（大关内页僵尸分布.txt）：每关照片上贴 1-2 只图鉴缩略 cel
    // （ReanimatorCache 预渲染贴图，同大图鉴索引页，静帧、无实体）
    // ------------------------------------------------------------------

    /** 内页照片僵尸的贴图缩放（照片随卡放大，僵尸等比跟到 0.62）。 */
    private static final float ZOMBIE_DRAW_SCALE = 0.62f;
    /** 预渲染缩略 cel 的尺寸（ReanimatorCache 的 200x210）。 */
    private static final int ZOMBIE_CEL_W = 200;
    private static final int ZOMBIE_CEL_H = 210;

    /** 一关照片上的僵尸站位（脚底锚点 = 缩略 cel 底边，照片高度比例）：1 只居中偏右，2 只并排。 */
    private static final float[][] ZOMBIE_ANCHORS_ONE = {{0.58f, 0.95f}};
    private static final float[][] ZOMBIE_ANCHORS_TWO = {{0.44f, 0.95f}, {0.70f, 0.92f}};

    /** 一周目每关的僵尸分布（大关内页僵尸分布.txt，关卡 1..50）。 */
    private static final int[][] FIRST_RUN_ZOMBIES = {
        {ZombieType.ZOMBIE_NORMAL},
        {ZombieType.ZOMBIE_FLAG, ZombieType.ZOMBIE_NORMAL},
        {ZombieType.ZOMBIE_TRAFFIC_CONE},
        {ZombieType.ZOMBIE_TRAFFIC_CONE, ZombieType.ZOMBIE_NORMAL},
        {ZombieType.ZOMBIE_TRAFFIC_CONE, ZombieType.ZOMBIE_FLAG},
        {ZombieType.ZOMBIE_POLEVAULTER},
        {ZombieType.ZOMBIE_POLEVAULTER, ZombieType.ZOMBIE_NORMAL},
        {ZombieType.ZOMBIE_PAIL},
        {ZombieType.ZOMBIE_PAIL, ZombieType.ZOMBIE_NORMAL},
        {ZombieType.ZOMBIE_POLEVAULTER, ZombieType.ZOMBIE_PAIL},
        {ZombieType.ZOMBIE_NEWSPAPER},
        {ZombieType.ZOMBIE_NEWSPAPER, ZombieType.ZOMBIE_NORMAL},
        {ZombieType.ZOMBIE_DOOR},
        {ZombieType.ZOMBIE_DOOR, ZombieType.ZOMBIE_NORMAL},
        {ZombieType.ZOMBIE_NEWSPAPER, ZombieType.ZOMBIE_DOOR},
        {ZombieType.ZOMBIE_FOOTBALL},
        {ZombieType.ZOMBIE_DOOR, ZombieType.ZOMBIE_TRAFFIC_CONE},
        {ZombieType.ZOMBIE_DANCER},
        {ZombieType.ZOMBIE_BACKUP_DANCER, ZombieType.ZOMBIE_NORMAL},
        {ZombieType.ZOMBIE_DANCER, ZombieType.ZOMBIE_FOOTBALL},
        {ZombieType.ZOMBIE_DUCKY_TUBE},
        {ZombieType.ZOMBIE_TRAFFIC_CONE, ZombieType.ZOMBIE_DUCKY_TUBE},
        {ZombieType.ZOMBIE_SNORKEL},
        {ZombieType.ZOMBIE_FLAG, ZombieType.ZOMBIE_SNORKEL},
        {ZombieType.ZOMBIE_DUCKY_TUBE, ZombieType.ZOMBIE_TRAFFIC_CONE},
        {ZombieType.ZOMBIE_ZAMBONI},
        {ZombieType.ZOMBIE_DUCKY_TUBE, ZombieType.ZOMBIE_PAIL},
        {ZombieType.ZOMBIE_DOLPHIN_RIDER},
        {ZombieType.ZOMBIE_SNORKEL, ZombieType.ZOMBIE_DOLPHIN_RIDER},
        {ZombieType.ZOMBIE_DOLPHIN_RIDER, ZombieType.ZOMBIE_DUCKY_TUBE},
        {ZombieType.ZOMBIE_JACK_IN_THE_BOX},
        {ZombieType.ZOMBIE_FLAG, ZombieType.ZOMBIE_DUCKY_TUBE},
        {ZombieType.ZOMBIE_BALLOON},
        {ZombieType.ZOMBIE_DUCKY_TUBE, ZombieType.ZOMBIE_BALLOON},
        {ZombieType.ZOMBIE_JACK_IN_THE_BOX, ZombieType.ZOMBIE_FLAG},
        {ZombieType.ZOMBIE_DIGGER},
        {ZombieType.ZOMBIE_DIGGER, ZombieType.ZOMBIE_DUCKY_TUBE},
        {ZombieType.ZOMBIE_POGO},
        {ZombieType.ZOMBIE_POGO, ZombieType.ZOMBIE_DUCKY_TUBE},
        {ZombieType.ZOMBIE_DIGGER, ZombieType.ZOMBIE_JACK_IN_THE_BOX},
        {ZombieType.ZOMBIE_BUNGEE},
        {ZombieType.ZOMBIE_NORMAL, ZombieType.ZOMBIE_BUNGEE},
        {ZombieType.ZOMBIE_LADDER},
        {ZombieType.ZOMBIE_TRAFFIC_CONE, ZombieType.ZOMBIE_LADDER},
        {ZombieType.ZOMBIE_BUNGEE, ZombieType.ZOMBIE_BUNGEE},
        {ZombieType.ZOMBIE_CATAPULT},
        {ZombieType.ZOMBIE_NORMAL, ZombieType.ZOMBIE_CATAPULT},
        {ZombieType.ZOMBIE_GARGANTUAR},
        {ZombieType.ZOMBIE_GARGANTUAR, ZombieType.ZOMBIE_IMP},
        {ZombieType.ZOMBIE_BOSS},
    };

    /** 一关照片上的僵尸类型（二周目仅 F1-1 与 F4-10 不同，其余与一周目一致）。 */
    private static int[] zombiesForLevel(int theLevel, boolean theSecond) {
        if (theSecond && theLevel == 1) {
            return new int[] {ZombieType.ZOMBIE_NORMAL, ZombieType.ZOMBIE_NORMAL};
        }
        if (theSecond && theLevel == 40) {
            return new int[] {ZombieType.ZOMBIE_YETI, ZombieType.ZOMBIE_JACK_IN_THE_BOX};
        }
        return FIRST_RUN_ZOMBIES[theLevel - 1];
    }

    // newmain_page_title（531x203）木牌按 TITLE_SCALE 缩放绘制，深色内槽（标题文字落位，
    // 源图坐标，随缩放换算）——ChallengeScreen 一切元素都是 1:1 原生尺寸，牌子缩到一半与之相称
    private static final float TITLE_SCALE = 0.5f;
    private static final int TITLE_SRC_W = 531;
    private static final int TITLE_SRC_H = 203;
    private static final int TITLE_SLOT_SRC_X = 60;
    private static final int TITLE_SLOT_SRC_Y = 95;
    private static final int TITLE_SLOT_SRC_W = 410;
    private static final int TITLE_SLOT_SRC_H = 80;
    private static final int TITLE_DRAW_W = (int) (TITLE_SRC_W * TITLE_SCALE);
    private static final int TITLE_DRAW_H = (int) (TITLE_SRC_H * TITLE_SCALE);
    private static final int TITLE_SLOT_X = (int) (TITLE_SLOT_SRC_X * TITLE_SCALE);
    private static final int TITLE_SLOT_Y = (int) (TITLE_SLOT_SRC_Y * TITLE_SCALE);
    private static final int TITLE_SLOT_W = (int) (TITLE_SLOT_SRC_W * TITLE_SCALE);
    private static final int TITLE_SLOT_H = (int) (TITLE_SLOT_SRC_H * TITLE_SCALE);
    /** 二级/三级页面木牌的上提量（绳索出画，给卡面腾竖向空间）。 */
    private static final int TITLE_SUBPAGE_OFFSET_Y = -20;

    // 关闭钮（74x75）按 0.6 缩放
    private static final float CLOSE_SCALE = 0.6f;
    private static final int CLOSE_SRC_W = 74;
    private static final int CLOSE_SRC_H = 75;
    private static final int CLOSE_W = (int) (CLOSE_SRC_W * CLOSE_SCALE);
    private static final int CLOSE_H = (int) (CLOSE_SRC_H * CLOSE_SCALE);
    private static final int CLOSE_X = 742;
    private static final int CLOSE_Y_PAGE1 = 10;
    private static final int CLOSE_Y_SUBPAGE = CLOSE_Y_PAGE1;

    // 配色
    private static final Color COLOR_TITLE_TEXT = new Color(255, 244, 214);
    /** PvZ 原版文字绿：商店页金币数字用色（StoreScreen.java:559，同为 CONTINUUMBOLD14 字体）。 */
    private static final Color COLOR_TITLE_GREEN = new Color(180, 255, 90);
    private static final Color COLOR_BORDER = new Color(56, 38, 16);
    private static final Color COLOR_TEXT = new Color(255, 244, 214);
    private static final Color COLOR_FRONTIER = new Color(255, 220, 80);
    private static final Color COLOR_DISABLED_TEXT = new Color(160, 150, 140);

    private static MemoryImage sBackground;
    private static MemoryImage sBackgroundDay;    // 内页背景：白天系（白天/泳池/屋顶）
    private static MemoryImage sBackgroundNight;  // 内页背景：黑夜系（黑夜/浓雾）
    private static MemoryImage sDecoYardLeft;     // 内页左底饰：白天/黑夜（院前）
    private static MemoryImage sDecoPoolLeft;     // 内页左底饰：泳池/浓雾
    private static MemoryImage sDecoRoofLeft;     // 内页左底饰：屋顶
    private static MemoryImage sDecoRight;        // 内页右底饰：通用
    private static MemoryImage sCoverFirst;   // 书本式封面：一周目（白天草坪）
    private static MemoryImage sCoverRepeat;  // 书本式封面：二周目（屋顶僵王）
    private static MemoryImage sBookSeal;     // 锁定叠加：骷髅封印
    private static MemoryImage sBookLock;     // 锁定叠加：锁头
    private static MemoryImage sMedalNew;     // 通关奖章（新版，一级页面周目卡）
    private static MemoryImage sMedalOld;     // 通关奖章（旧版，二级页面大关卡）
    private static MemoryImage sBookmark;     // 通关数量书签
    private static MemoryImage sPageTitle;
    private static MemoryImage sClose;
    private static MemoryImage sArrowLeft;        // 翻页箭头（常态）
    private static MemoryImage sArrowRight;
    private static MemoryImage sArrowLeftLight;   // 翻页箭头（悬停）
    private static MemoryImage sArrowRightLight;
    private static MemoryImage sPoint;            // 轮播指示点（非当前页）
    private static MemoryImage sPointLight;       // 轮播指示点（当前页）
    private static MemoryImage sStageFrame;       // 内页相框（StageSelectFrame）
    private static MemoryImage sStageFrameMask;   // 内页相框蒙版（非焦点卡压暗）
    private static MemoryImage sPhotoLock;        // 内页锁定关的照片锁
    private static final MemoryImage[] sAreaPages = new MemoryImage[AREAS];   // 大关封面
    private static final MemoryImage[] sStagePhotos = new MemoryImage[AREAS]; // 大关关卡照片
    private static Image sLootItemShovel;  // *-5 物品：铲子
    private static Image sLootItemAlmanac; // 2-5 物品：图鉴
    private static Image sLootItemKeys;    // 3-5 物品：车钥匙
    private static Image sLootItemTaco;    // 4-5 物品：玉米卷
    private static Image sLootItemCan;     // 5-5 物品：水壶
    private static Image sLootNote;        // *-10 掉落物纸条（带红封条的小纸条）
    private static Image sLootTrophy;      // 完成 5-10：向日葵奖杯屏
    private static Image sLootMoneyBag;    // 二周目掉落：钱袋（MONEYBAG_HI_RES）
    private static MemoryImage sStageBossPhoto; // 5-10（屋顶决战 Boss 关）照片：夜晚屋顶
    private static MemoryImage sZombieCanvas;   // 照片僵尸统一渲染的离屏画布（照片窗口 + 右/底溢出条）
    private static MemoryImage sBossProbeCanvas;  // 僵王内容包围盒的一次性探测画布（加高）
    /** 僵王自动落位：内容包围盒是否已测（相对 mTrans 的偏移缓存）。 */
    private static boolean sBossBboxReady;
    private static int sBossContentOffsetX;
    private static int sBossContentOffsetY;
    private static Font sFontTitle;
    private static Font sFontSmall;
    private static boolean sArtLoaded;

    /**
     * 自绘按钮：命中区 + 形态（周目卡/大关卡/相框卡/关闭）+ 标签 + 动作。轮播卡不在
     * {@code mButtons} 里（位置随滑动变化），命中测试单独处理。
     */
    private static class UiButton {
        final int mKind;
        final int mAction;
        final int mLevel;
        final Rect mRect = new Rect(0, 0, 0, 0);
        final String mLabel;
        final boolean mEnabled;
        /** 锁定态（二周目卡/未解锁大关卡/未解锁关）：点击不进入，弹"关卡未解锁"提示。 */
        final boolean mLocked;

        UiButton(int theKind, int theAction, int theLevel, int theX, int theY, int theW, int theH,
                String theLabel, boolean theEnabled, boolean theLocked) {
            mKind = theKind;
            mAction = theAction;
            mLevel = theLevel;
            mRect.mX = theX;
            mRect.mY = theY;
            mRect.mWidth = theW;
            mRect.mHeight = theH;
            mLabel = theLabel;
            mEnabled = theEnabled;
            mLocked = theLocked;
        }
    }

    private final LawnApp mApp;
    private int mPage = PAGE_PLAYTHROUGH;
    private boolean mSecondPage;
    private int mAreaIndex;
    private int mMouseX = -1;
    private int mMouseY = -1;
    /** 当前按下的按钮（松开在其矩形内才触发；按下期间图片下沉 PRESS_DIP_Y）。 */
    private UiButton mPressedButton;
    /** 轮播：当前吸附页下标与滑动位置（卡位单位，浮点），由 update() 逐帧推进吸附。 */
    private int mCarouselIndex;
    private float mSlidePos;
    /** 轮播：按住的箭头（-1 无，0 左，1 右）与按住的卡（-1 无，否则卡下标）。 */
    private int mPressedArrow = -1;
    private int mPressedCard = -1;
    /** 待消费的大关页初始高亮下标（-1 = 按进度规则决定），rebuildButtons 消费后复位。 */
    private int mStageHighlight = -1;
    /** 轮播：鼠标拖拽状态（按住卡片区域横向拖动翻页，松开吸附最近页）。 */
    private boolean mDragActive;
    private boolean mDragMoved;
    private int mDragStartX;
    private float mDragStartSlidePos;

    /** 当前轮播的卡（周目页 2 张 / 大关页 5 张 / 内页 10 张），进入页面时按进度重建。 */
    private final List<UiButton> mCards = new ArrayList<>();
    /** 内页每张相框卡的僵尸类型表（与 mCards 对齐），照片按它贴图鉴缩略 cel。 */
    private final List<int[]> mCardZombies = new ArrayList<>();
    private final List<UiButton> mButtons = new ArrayList<>();

    public LevelSelectScreen(LawnApp theApp) {
        mApp = theApp;
        mDoFinger = true;
        rebuildButtons();
        // 选关界面全程用选卡音乐（幂等确保，页内切换页面不重播——切换页面不碰音乐）；
        // 关闭返回选关界面时恢复主菜单曲，点关启动则不干预（关卡开场幂等确保同一首，无缝衔接）
        mApp.mMusic.makeSureMusicIsPlaying(MusicTune.MUSIC_TUNE_CHOOSE_YOUR_SEEDS);
    }

    // ------------------------------------------------------------------
    // 素材与查找
    // ------------------------------------------------------------------

    /** 懒加载整包素材（底图/内页背景装饰/封面/锁定叠加/装饰/标题牌/箭头/相框）与字体。 */
    public static void ensureArt() {
        if (sArtLoaded) {
            return;
        }
        sArtLoaded = true;
        sBackground = ModImages.load(LevelSelectMod.class, "art/levelselect/background_select.png");
        sBackgroundDay = ModImages.load(LevelSelectMod.class, "art/levelselect/newmain_background_day.png");
        sBackgroundNight = ModImages.load(LevelSelectMod.class, "art/levelselect/newmain_background_night.png");
        sDecoYardLeft = ModImages.load(LevelSelectMod.class, "art/levelselect/newmain_background_yard_left.png");
        sDecoPoolLeft = ModImages.load(LevelSelectMod.class, "art/levelselect/newmain_background_pool_left.png");
        sDecoRoofLeft = ModImages.load(LevelSelectMod.class, "art/levelselect/newmain_background_roof_left.png");
        sDecoRight = ModImages.load(LevelSelectMod.class, "art/levelselect/newmain_background_universal_right.png");
        sCoverFirst = ModImages.load(LevelSelectMod.class, "art/levelselect/newmain_select_first.png");
        sCoverRepeat = ModImages.load(LevelSelectMod.class, "art/levelselect/newmain_select_repeat.png");
        sBookSeal = ModImages.load(LevelSelectMod.class, "art/levelselect/newmain_book_seal.png");
        sBookLock = ModImages.load(LevelSelectMod.class, "art/levelselect/newmain_book_lock.png");
        sMedalNew = ModImages.load(LevelSelectMod.class, "art/levelselect/challenge_category_gold_sunflower_new.png");
        sMedalOld = ModImages.load(LevelSelectMod.class, "art/levelselect/challenge_category_gold_sunflower.png");
        sBookmark = ModImages.load(LevelSelectMod.class, "art/levelselect/newmain_bookmark.png");
        sPageTitle = ModImages.load(LevelSelectMod.class, "art/levelselect/newmain_page_title.png");
        sClose = ModImages.load(LevelSelectMod.class, "art/levelselect/newmain_ui_close.png");
        sArrowLeft = ModImages.load(LevelSelectMod.class, "art/levelselect/newmain_button_left.png");
        sArrowRight = ModImages.load(LevelSelectMod.class, "art/levelselect/newmain_button_right.png");
        sArrowLeftLight = ModImages.load(LevelSelectMod.class, "art/levelselect/newmain_button_left_light.png");
        sArrowRightLight = ModImages.load(LevelSelectMod.class, "art/levelselect/newmain_button_right_light.png");
        sPoint = ModImages.load(LevelSelectMod.class, "art/levelselect/newmain_select_point.png");
        sPointLight = ModImages.load(LevelSelectMod.class, "art/levelselect/newmain_select_point_light.png");
        sStageFrame = ModImages.load(LevelSelectMod.class, "art/levelselect/StageSelectFrame.png");
        sStageFrameMask = ModImages.load(LevelSelectMod.class, "art/levelselect/StageSelectFrameMask.png");
        sPhotoLock = ModImages.load(LevelSelectMod.class, "art/levelselect/newmain_photo_lock.png");
        sLootTrophy = Resources.getImageById(ImageID.IMAGE_SUNFLOWER_TROPHY);
        sLootMoneyBag = Resources.getImageById(ImageID.IMAGE_MONEYBAG_HI_RES);
        sLootNote = Resources.getImageById(ImageID.IMAGE_ZOMBIE_NOTE_SMALL);
        sLootItemShovel = Resources.getImageById(ImageID.IMAGE_SHOVEL_HI_RES);
        sLootItemAlmanac = Resources.getImageById(ImageID.IMAGE_ALMANAC);
        sLootItemKeys = Resources.getImageById(ImageID.IMAGE_CARKEYS);
        sLootItemTaco = Resources.getImageById(ImageID.IMAGE_TACO);
        sLootItemCan = Resources.getImageById(ImageID.IMAGE_WATERINGCAN);
        sLootTrophy = Resources.getImageById(ImageID.IMAGE_SUNFLOWER_TROPHY);
        sLootMoneyBag = Resources.getImageById(ImageID.IMAGE_MONEYBAG_HI_RES);
        sLootNote = Resources.getImageById(ImageID.IMAGE_ZOMBIE_NOTE_SMALL);
        for (int i = 0; i < AREAS; i++) {
            sAreaPages[i] = ModImages.load(LevelSelectMod.class,
                    "art/levelselect/adventure" + (i + 1) + "_img.png");
            sStagePhotos[i] = ModImages.load(LevelSelectMod.class,
                    "art/levelselect/adventure" + (i + 1) + "_photo.png");
        }
        sStageBossPhoto = ModImages.load(LevelSelectMod.class, "art/levelselect/adventure5_boss_photo.png");
        sFontTitle = Resources.getFontById(Resources.FONT_CONTINUUMBOLD14_ID);
        sFontSmall = Resources.getFontById(Resources.FONT_BRIANNETOD12_ID);
    }

    /** 当前已打开的选关页（无则 {@code null}）。 */
    public static LevelSelectScreen findOpen(LawnApp theApp) {
        WidgetManager aManager = theApp.mWidgetManager;
        if (aManager == null) {
            return null;
        }
        for (Widget aWidget : aManager.mWidgets) {
            if (aWidget instanceof LevelSelectScreen) {
                return (LevelSelectScreen) aWidget;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // 页面与按钮
    // ------------------------------------------------------------------

    private void showPage1() {
        mPage = PAGE_PLAYTHROUGH;
        rebuildButtons();
    }

    /** 进入大关轮播页；{@code theHighlight} 指定初始高亮的大关下标（-1 = 按进度规则）。 */
    private void showStagePage(boolean theSecond, int theHighlight) {
        mSecondPage = theSecond;
        mPage = PAGE_STAGES;
        mStageHighlight = theHighlight;
        rebuildButtons();
    }

    private void showLevelList(int theArea) {
        mAreaIndex = theArea;
        mPage = PAGE_LEVELS;
        rebuildButtons();
    }



    private void rebuildButtons() {
        mButtons.clear();
        mCards.clear();
        mCardZombies.clear();
        mCarouselIndex = 0;
        mSlidePos = 0;
        switch (mPage) {
        case PAGE_PLAYTHROUGH -> {
            // 周目轮播：二周目未解锁时呈骷髅封印卡（可点击，弹未解锁提示）
            boolean aFinished = mApp.hasFinishedAdventure();
            mCards.add(new UiButton(KIND_BOOK, ACTION_FIRST, 0, CARD_X, CARD_Y, CARD_W, CARD_H,
                    LevelSelectLang.get("levelselect.playthrough.first"), true, false));
            mCards.add(new UiButton(KIND_BOOK, ACTION_SECOND, 1, CARD_X, CARD_Y, CARD_W, CARD_H,
                    LevelSelectLang.get("levelselect.playthrough.second"), true, !aFinished));
            mButtons.add(new UiButton(KIND_CLOSE, ACTION_CLOSE, 0, CLOSE_X, CLOSE_Y_PAGE1,
                    CLOSE_W, CLOSE_H, null, true, false));
        }
        case PAGE_STAGES -> {
            // 大关轮播：五张大关封面，前一关未通关的封印 + 锁头（可点击，弹未解锁提示）；
            // 二周目的大关名加"——二周目"后缀（木牌标题随焦点卡实时显示）
            for (int aStage = 0; aStage < AREAS; aStage++) {
                String aName = LevelSelectLang.get("levelselect.stage." + (aStage + 1))
                        + (mSecondPage ? LevelSelectLang.get("levelselect.second.suffix") : "");
                mCards.add(new UiButton(KIND_STAGE, ACTION_STAGE, aStage + 1, CARD_X, CARD_Y,
                        CARD_W, CARD_H, aName, true, !stageUnlocked(aStage)));
            }
            // 初始高亮：三级页面返回时 = 刚出来的大关；一级页面进入时 = 当前周目进度
            // 所在大关（该周目已通关则初始化在第 1 大关）
            if (mStageHighlight >= 0) {
                mCarouselIndex = Math.max(0, Math.min(AREAS - 1, mStageHighlight));
            } else if (!playthroughDone()) {
                mCarouselIndex = Math.max(0, Math.min(AREAS - 1,
                        (mApp.mPlayerInfo.getLevel() - 1) / LEVELS_PER_AREA));
            }
            mSlidePos = mCarouselIndex;
            mStageHighlight = -1;
            mButtons.add(new UiButton(KIND_CLOSE, ACTION_CLOSE, 0, CLOSE_X, CLOSE_Y_SUBPAGE,
                    CLOSE_W, CLOSE_H, null, true, false));
        }
        default -> {
            // 大关内页：本大关 10 张相框卡（一卡一关），锁定关的照片中央加锁；
            // 每张照片按僵尸分布表画 1-2 只图鉴同款僵尸
            for (int aSub = 1; aSub <= LEVELS_PER_AREA; aSub++) {
                int aLevel = mAreaIndex * LEVELS_PER_AREA + aSub;
                mCards.add(new UiButton(KIND_FRAME, ACTION_LEVEL, aLevel, FRAME_X, FRAME_Y,
                        FRAME_W, FRAME_H, levelLabel(aLevel, mSecondPage), true, !levelUnlocked(aLevel)));
            }
            for (int aSub = 1; aSub <= LEVELS_PER_AREA; aSub++) {
                int aLevel = mAreaIndex * LEVELS_PER_AREA + aSub;
                mCardZombies.add(zombiesForLevel(aLevel, mSecondPage));
            }
            // 初始高亮：进入的是进度所在大关 → 自动吸附到进度关；否则初始化在第 1 关
            if (!playthroughDone() && mApp.mPlayerInfo.getLevel() > mAreaIndex * LEVELS_PER_AREA) {
                int aFrontier = mApp.mPlayerInfo.getLevel() - mAreaIndex * LEVELS_PER_AREA;
                mCarouselIndex = Math.min(LEVELS_PER_AREA, aFrontier) - 1;
                mSlidePos = mCarouselIndex;
            }
            mButtons.add(new UiButton(KIND_CLOSE, ACTION_CLOSE, 0, CLOSE_X, CLOSE_Y_SUBPAGE,
                    CLOSE_W, CLOSE_H, null, true, false));
        }
        }
    }

    // ------------------------------------------------------------------
    // 绘制
    // ------------------------------------------------------------------

    @Override
    public void draw(Graphics g) {
        // 底图整幅铺满（4:3 源等比缩放到逻辑 800x600），遮住底下的选关界面
        if (mPage == PAGE_LEVELS) {
            drawStageBackdrop(g);
        } else if (sBackground != null) {
            g.drawImage(sBackground,
                    new Rect(0, 0, mWidth, mHeight),
                    new Rect(0, 0, sBackground.mWidth, sBackground.mHeight));
        }

        if (mPage == PAGE_LEVELS) {
            drawLevelFramesPage(g);
        } else {
            drawCarouselPage(g);
        }

        for (UiButton aButton : mButtons) {
            if (aButton.mKind == KIND_CLOSE) {
                drawCloseButton(g, aButton);
            }
        }
    }

    /** 内页背景：白天系（白天/泳池/屋顶）用 day，黑夜系（黑夜/浓雾）用 night；
     *  屋顶决战（5-10）为高亮关时整页切夜晚（Boss 夜战），移开恢复。 */
    private void drawStageBackdrop(Graphics g) {
        boolean aBossFocused = mAreaIndex == 4 && mCarouselIndex == LEVELS_PER_AREA - 1;
        MemoryImage aBackdrop = stageIsNight(mAreaIndex) || aBossFocused ? sBackgroundNight : sBackgroundDay;
        if (aBackdrop != null) {
            g.drawImage(aBackdrop,
                    new Rect(0, 0, mWidth, mHeight),
                    new Rect(0, 0, aBackdrop.mWidth, aBackdrop.mHeight));
        }
        // 底饰：先画右侧通用饰，再画左侧场景饰（左饰压在右饰上层）；均底边对齐屏幕下缘
        if (sDecoRight != null) {
            int aW = (int) (sDecoRight.mWidth * DECO_SCALE);
            int aH = (int) (sDecoRight.mHeight * DECO_SCALE);
            g.drawImage(sDecoRight, new Rect(mWidth - aW, mHeight - aH, aW, aH),
                    new Rect(0, 0, sDecoRight.mWidth, sDecoRight.mHeight));
        }
        MemoryImage aLeft = stageLeftDeco(mAreaIndex);
        if (aLeft != null) {
            int aW = (int) (aLeft.mWidth * DECO_SCALE);
            int aH = (int) (aLeft.mHeight * DECO_SCALE);
            g.drawImage(aLeft, new Rect(0, mHeight - aH, aW, aH),
                    new Rect(0, 0, aLeft.mWidth, aLeft.mHeight));
        }
    }

    /** 轮播页（周目/大关共用）：标题实时跟随焦点卡，卡按滑动位置绘制，箭头 + 圆点。 */
    private void drawCarouselPage(Graphics g) {
        // 标题实时跟随当前焦点卡（滑动过中点即切换到另一张卡的名称）
        int aFocus = Math.max(0, Math.min(mCards.size() - 1, Math.round(mSlidePos)));
        String aTitle = mCards.isEmpty() ? LevelSelectLang.get("levelselect.title.fallback")
                : mCards.get(aFocus).mLabel;
        drawPageTitle(g, (mWidth - TITLE_DRAW_W) / 2, 0, aTitle, COLOR_TITLE_GREEN);

        // 轮播：卡按滑动位置绘制（相邻卡在屏幕边缘探出一角），居中的卡盖在上面
        for (int i = mCards.size() - 1; i >= 0; i--) {
            int aX = CARD_X + (int) ((i - mSlidePos) * CARD_PITCH);
            if (aX <= -CARD_W || aX >= mWidth) {
                continue;
            }
            drawCard(g, mCards.get(i), aX, CARD_Y, mPressedCard == i);
        }

        drawArrow(g, 0);
        drawArrow(g, 1);
        drawDots(g);
    }

    /** 标题木牌 + 落在深色内槽里的页面标题（颜色随页传入）。 */
    private void drawPageTitle(Graphics g, int theSignX, int theSignY, String theTitle, Color theColor) {
        if (sPageTitle != null) {
            g.drawImage(sPageTitle, new Rect(theSignX, theSignY, TITLE_DRAW_W, TITLE_DRAW_H),
                    new Rect(0, 0, TITLE_SRC_W, TITLE_SRC_H));
        }
        if (sFontTitle == null) {
            return;
        }
        int aBaseY = theSignY + TITLE_SLOT_Y
                + (TITLE_SLOT_H - sFontTitle.mHeight) / 2 + sFontTitle.mAscent + sFontTitle.mAscentPadding;
        int aWidth = sFontTitle.stringWidth(theTitle);
        g.setFont(sFontTitle);
        g.drawString(theTitle, theSignX + TITLE_SLOT_X + (TITLE_SLOT_W - aWidth) / 2, aBaseY,
                theColor);
    }

    /** 三级页面（大关内页）：相框轮播铺满主区（仅拖拽，无标题与指示点）。 */
    private void drawLevelFramesPage(Graphics g) {
        // 高亮跟随吸附目标页：拖动/滑动过程当前高亮保持，吸附切换后才换卡高亮
        for (int i = mCards.size() - 1; i >= 0; i--) {
            int aX = FRAME_X + (int) ((i - mSlidePos) * FRAME_PITCH);
            if (aX <= -FRAME_W || aX >= mWidth) {
                continue;
            }
            // 高亮跟随吸附目标页：拖动/滑动过程当前高亮保持，吸附切换后才换卡高亮
            boolean aFocused = i == mCarouselIndex;
            int[] aZombies = mCardZombies.size() == mCards.size() ? mCardZombies.get(i) : null;
            drawFrameCard(g, mCards.get(i), aX, FRAME_Y, mPressedCard == i, !aFocused, aZombies);
        }
    }

    /** 首页轮播滑动动画：滑动位置逐帧向当前吸附页推进，到 位即吸附；拖拽中不推进。 */
    @Override
    public void update() {
        super.update();
        if (mDragActive) {
            return;
        }
        if (mSlidePos != mCarouselIndex) {
            if (mSlidePos < mCarouselIndex) {
                mSlidePos = Math.min(mCarouselIndex, mSlidePos + SLIDE_SPEED);
            } else {
                mSlidePos = Math.max(mCarouselIndex, mSlidePos - SLIDE_SPEED);
            }
        }
    }

    /** 卡片的命中矩形（滑动中按动画位置算）。 */
    private Rect cardRect(int theX) {
        return new Rect(theX, CARD_Y, CARD_W, CARD_H);
    }

    /** 相框卡的命中矩形。 */
    private Rect frameRect(int theX) {
        return new Rect(theX, FRAME_Y, FRAME_W, FRAME_H);
    }

    /** 箭头的命中矩形。 */
    private Rect arrowRect(int theSide) {
        return new Rect(theSide == 0 ? ARROW_X_LEFT : ARROW_X_RIGHT, ARROW_Y, ARROW_W, ARROW_H);
    }

    /** 箭头是否可用（该侧还有页可翻）。 */
    private boolean arrowEnabled(int theSide) {
        return theSide == 0 ? mCarouselIndex > 0 : mCarouselIndex < mCards.size() - 1;
    }

    /** 翻页箭头：常态图，悬停换高亮变体，按下微降；无页可翻的该侧不画。 */
    private void drawArrow(Graphics g, int theSide) {
        if (!arrowEnabled(theSide)) {
            return;
        }
        boolean aHover = rectContains(arrowRect(theSide), mMouseX, mMouseY);
        boolean aPressed = mPressedArrow == theSide;
        MemoryImage anImage;
        if (theSide == 0) {
            anImage = aHover ? sArrowLeftLight : sArrowLeft;
        } else {
            anImage = aHover ? sArrowRightLight : sArrowRight;
        }
        if (anImage == null) {
            return;
        }
        int aDipY = aPressed ? PRESS_DIP_Y : 0;
        int anX = theSide == 0 ? ARROW_X_LEFT : ARROW_X_RIGHT;
        g.drawImage(anImage, new Rect(anX, ARROW_Y + aDipY, ARROW_W, ARROW_H),
                new Rect(0, 0, ARROW_SRC_W, ARROW_SRC_H));
    }

    /**
     * 底部页面指示点：当前吸附页用高亮大点（33x32），其余用普通点（21x20），一行居中、
     * 各点垂直对齐中线、点间留固定空隙。
     */
    private void drawDots(Graphics g) {
        MemoryImage[] anImages = new MemoryImage[mCards.size()];
        int aTotal = 0;
        for (int i = 0; i < anImages.length; i++) {
            anImages[i] = i == mCarouselIndex ? sPointLight : sPoint;
            if (anImages[i] != null) {
                aTotal += anImages[i].mWidth;
            }
        }
        aTotal += DOT_GAP * (anImages.length - 1);
        int aX = mWidth / 2 - aTotal / 2;
        for (int i = 0; i < anImages.length; i++) {
            MemoryImage anImage = anImages[i];
            if (anImage == null) {
                continue;
            }
            g.drawImage(anImage, aX, DOT_CY - anImage.mHeight / 2);
            aX += anImage.mWidth + DOT_GAP;
        }
    }

    /**
     * 轮播卡统一绘制：周目卡（封面 + 奖章 + 书签）与大关卡（封面 + 书签）共用，
     * 锁定卡叠加封印 + 锁头。按下微降（按钮式选择器）。
     */
    private void drawCard(Graphics g, UiButton theButton, int theX, int theY, boolean thePressed) {
        int aDipY = thePressed ? PRESS_DIP_Y : 0;

        // 封面
        MemoryImage aCover;
        if (theButton.mKind == KIND_BOOK) {
            aCover = theButton.mLevel == 0 ? sCoverFirst : sCoverRepeat;
        } else {
            aCover = sAreaPages[theButton.mLevel - 1];
        }
        if (aCover != null) {
            g.drawImage(aCover, new Rect(theX, theY + aDipY, CARD_W, CARD_H),
                    new Rect(0, 0, CARD_SRC_W, CARD_SRC_H));
        }

        if (theButton.mLocked) {
            // 锁定叠加：右侧骷髅封印 + 独立锁头
            if (sBookSeal != null) {
                g.drawImage(sBookSeal, new Rect(theX + SEAL_OFFSET_X, theY + SEAL_OFFSET_Y + aDipY,
                                SEAL_W, SEAL_H),
                        new Rect(0, 0, SEAL_SRC_W, SEAL_SRC_H));
            }
            if (sBookLock != null) {
                g.drawImage(sBookLock, new Rect(theX + LOCK_OFFSET_X, theY + LOCK_OFFSET_Y + aDipY,
                                LOCK_W, LOCK_H),
                        new Rect(0, 0, LOCK_SRC_W, LOCK_SRC_H));
            }
        }

        // 通关奖章：骑压卡的右上角（周目卡=该轮通关，用新版；大关卡=该大关 10/10，用旧版）
        boolean aMedal = theButton.mKind == KIND_BOOK
                ? playthroughEarned(theButton.mLevel)
                : stageCompletedLevels(theButton.mLevel - 1) == LEVELS_PER_AREA;
        boolean aBookCard = theButton.mKind == KIND_BOOK;
        MemoryImage aMedalImage = aBookCard ? sMedalNew : sMedalOld;
        if (aMedal && aMedalImage != null) {
            float aMedalScale = aBookCard ? MEDAL_NEW_SCALE : MEDAL_OLD_SCALE;
            int aMedalOffsetX = aBookCard ? MEDAL_NEW_OFFSET_X : MEDAL_OLD_OFFSET_X;
            int aMedalOffsetY = aBookCard ? MEDAL_NEW_OFFSET_Y : MEDAL_OLD_OFFSET_Y;
            int aMedalW = (int) (aMedalImage.mWidth * aMedalScale);
            int aMedalH = (int) (aMedalImage.mHeight * aMedalScale);
            g.drawImage(aMedalImage, new Rect(theX + aMedalOffsetX, theY + aMedalOffsetY + aDipY,
                            aMedalW, aMedalH),
                    new Rect(0, 0, aMedalImage.mWidth, aMedalImage.mHeight));
        }

        // 通关数量书签：周目卡 = 该轮 n/50（锁定卡不显示）；大关卡 = 该大关 n/10（常显）
        if (sBookmark != null && (theButton.mKind == KIND_STAGE || !theButton.mLocked)) {
            int aCount;
            if (theButton.mKind == KIND_STAGE) {
                aCount = stageCompletedLevels(theButton.mLevel - 1);
            } else {
                aCount = playthroughCompletedLevels(theButton.mLevel);
            }
            int aBookmarkX = theX + BOOKMARK_OFFSET_X;
            int aBookmarkY = theY + BOOKMARK_OFFSET_Y + aDipY;
            g.drawImage(sBookmark, new Rect(aBookmarkX, aBookmarkY, BOOKMARK_W, BOOKMARK_H),
                    new Rect(0, 0, BOOKMARK_SRC_W, BOOKMARK_SRC_H));
            if (sFontSmall != null) {
                String aText = aCount + "/" + (theButton.mKind == KIND_STAGE ? LEVELS_PER_AREA : TOTAL_LEVELS);
                g.setFont(sFontSmall);
                g.drawString(aText, aBookmarkX + BOOKMARK_W / 2 - sFontSmall.stringWidth(aText) / 2,
                        aBookmarkY + 20, Color.White);
            }
        }
    }

    /**
     * 内页相框卡：相框 + 内嵌关卡照片 + 红标签上的关卡号；非焦点卡叠蒙版压暗；
     * 锁定关在照片中央加锁头。按下微降（仅焦点卡）。
     */
    private void drawFrameCard(Graphics g, UiButton theButton, int theX, int theY,
            boolean thePressed, boolean theMasked, int[] theZombies) {
        int aDipY = thePressed ? PRESS_DIP_Y : 0;

        if (sStageFrame != null) {
            g.drawImage(sStageFrame, new Rect(theX, theY + aDipY, FRAME_W, FRAME_H),
                    new Rect(0, 0, FRAME_SRC_W, FRAME_SRC_H));
        }
        // 封面：5-10（屋顶决战 Boss 关）用夜晚照片
        MemoryImage aPhoto = mAreaIndex == 4 && theButton.mLevel == TOTAL_LEVELS
                ? sStageBossPhoto : sStagePhotos[mAreaIndex];
        if (aPhoto != null) {
            g.drawImage(aPhoto, new Rect(theX + PHOTO_X, theY + PHOTO_Y + aDipY, PHOTO_W, PHOTO_H),
                    new Rect(0, 0, aPhoto.mWidth, aPhoto.mHeight));
        }

        // 分布表僵尸：图鉴缩略 cel（ReanimatorCache 预渲染静帧，无实体，同大图鉴索引页），
        // cel 底边贴站位点（脚底），裁剪在照片窗口内，随卡下沉/滑动。
        // 每只僵尸用独立的子 Graphics（translate 是累加的，共用会互相叠加位移）
        // 战利品：已完成关在相框右下角挂该关的通关奖励种子包（静态，随卡下沉/滑动）；
        // 不奖励植物的关（分布公式里的跳过关）无战利品
        if (theButton.mKind == KIND_FRAME && !theButton.mLocked && levelCompleted(theButton.mLevel)) {
            // 奖励屏按键：完成关 N 后的奖励屏以 N+1 为键（5-10 循环回 1 = 向日葵奖杯屏）
            int aKey = theButton.mLevel == TOTAL_LEVELS ? 1 : theButton.mLevel + 1;
            int aSub = (theButton.mLevel - 1) % LEVELS_PER_AREA + 1;
            int aArea = (theButton.mLevel - 1) / LEVELS_PER_AREA;
            Graphics aLootG = g.create();
            aLootG.setClipRect(theX + PHOTO_X, theY + PHOTO_Y + aDipY, FRAME_W - PHOTO_X, FRAME_H - PHOTO_Y);
            aLootG.translate(theX + PHOTO_X + (int) (PHOTO_W * 0.60f) + 112,
                    theY + PHOTO_Y + (int) (PHOTO_H * 0.38f) + 88 + aDipY);
            aLootG.mScaleX = ZOMBIE_DRAW_SCALE;
            aLootG.mScaleY = ZOMBIE_DRAW_SCALE;
            if (mSecondPage) {
                // 二周目掉落（原版二周目不再奖励植物）：*-9 纸条；5-10 钻石袋（材质与钱袋相同）；其余钱袋
                Image aBagImage = sLootMoneyBag;
                if (aSub == 9 && sLootNote != null) {
                    drawImageFitted(aLootG, sLootNote, 0, 0, 44, 68);
                } else if (aBagImage != null) {
                    drawImageFitted(aLootG, aBagImage, 0, 0, 56, 74);
                }
            } else if (aKey == 1) {
                // 完成 5-10：向日葵奖杯屏（SUNFLOWER_TROPHY 图集 0=银 1=金，取 0 号格，
                // 比其他战利品上移 5px）
                drawImageCelFitted(aLootG, sLootTrophy, 0, 0, -8, 64, 74);
            } else if (aKey % 10 == 5) {
                // 大关物品：铲子/图鉴/车钥匙/玉米卷/水壶（1-4/2-4/3-4/4-4/5-4 完成时）
                Image[] anItems = { sLootItemShovel, sLootItemAlmanac, sLootItemKeys,
                        sLootItemTaco, sLootItemCan };
                drawImageFitted(aLootG, anItems[(aKey - 5) / 10], 0, 0, 60, 80);
            } else if (aKey % 10 == 0) {
                // *-10：掉落物纸条（带红封条的小纸条，进入下一大关时拾取）——
                // 原生比例子画布（不掉模糊）
                Graphics aNoteG = g.create();
                aNoteG.setClipRect(theX + PHOTO_X, theY + PHOTO_Y + aDipY, FRAME_W - PHOTO_X, FRAME_H - PHOTO_Y);
                aNoteG.translate(theX + PHOTO_X + (int) (PHOTO_W * 0.60f) + 112,
                        theY + PHOTO_Y + (int) (PHOTO_H * 0.38f) + 88 + aDipY);
                drawImageFitted(aNoteG, sLootNote, 0, 0, 64, 78);
            } else {
                // 该关的通关奖励种子包（原版公式 getAwardSeedForLevel(N)，分布公式无
                // 新植物的关无种子包）——原生比例子画布（不掉模糊）
                Graphics aSeedG = g.create();
                aSeedG.setClipRect(theX + PHOTO_X, theY + PHOTO_Y + aDipY, FRAME_W - PHOTO_X, FRAME_H - PHOTO_Y);
                aSeedG.translate(theX + PHOTO_X + (int) (PHOTO_W * 0.60f) + 112,
                        theY + PHOTO_Y + (int) (PHOTO_H * 0.38f) + 80 + aDipY);
                SeedPacket.drawSeedPacket(aSeedG, 0.0f, 0.0f,
                        LawnApp.getAwardSeedForLevel(theButton.mLevel),
                        SeedType.SEED_NONE, 0.0f, 255, false, false);
            }
        }

        // 分布表僵尸：图鉴缩略 cel（ReanimatorCache 预渲染静帧，无实体，同大图鉴索引页），
        // 统一走照片 alpha 蒙版通道（详见 drawZombiesMasked——撕边形状裁剪，僵王溢出条同款）
        if (theZombies != null && theZombies.length > 0 && aPhoto != null) {
            drawZombiesMasked(g, theX, theY, aDipY, theZombies, aPhoto);
        }

        if (theButton.mLocked && sPhotoLock != null) {
            // 锁定关：照片中央加锁头
            g.drawImage(sPhotoLock, new Rect(theX + PHOTO_X + PHOTO_W / 2 - PHOTO_LOCK_W / 2,
                            theY + PHOTO_Y + PHOTO_H / 2 - PHOTO_LOCK_H / 2 + aDipY,
                            PHOTO_LOCK_W, PHOTO_LOCK_H),
                    new Rect(0, 0, PHOTO_LOCK_SRC_W, PHOTO_LOCK_SRC_H));
        }

        // 红标签上的关卡号（白字，随卡下沉）——先画编号再画蒙版，让蒙版把非焦点卡的
        // 编号一起盖住
        if (sFontTitle != null) {
            g.setFont(sFontTitle);
            g.drawString(theButton.mLabel, theX + BAND_CX - sFontTitle.stringWidth(theButton.mLabel) / 2,
                    theY + BAND_CY + aDipY, Color.White);
        }
        if (theMasked && sStageFrameMask != null) {
            // 非焦点卡蒙版（与相框同形的半透明压暗层）
            g.drawImage(sStageFrameMask, new Rect(theX, theY + aDipY, FRAME_W, FRAME_H),
                    new Rect(0, 0, FRAME_SRC_W, FRAME_SRC_H));
        }
    }

    /** 将图片等比缩放绘制进 boxW×boxH 的框（顶左对齐；图片缺失时静默跳过）。 */
    private static void drawImageFitted(Graphics g, Image theImage, int theX, int theY,
            int theBoxW, int theBoxH) {
        if (theImage == null) {
            return;
        }
        double aScale = Math.min(theBoxW / (double) theImage.mWidth, theBoxH / (double) theImage.mHeight);
        int aW = Math.max(1, (int) (theImage.mWidth * aScale));
        int aH = Math.max(1, (int) (theImage.mHeight * aScale));
        g.drawImage(theImage, new Rect(theX, theY, aW, aH), new Rect(0, 0, theImage.mWidth, theImage.mHeight));
    }

    /**
     * 照片僵尸的统一渲染通道（僵王的"斜边裁剪"泛化到所有卡）：全部僵尸先画进离屏画布
     * （照片窗口 + 右/底各 20px 溢出条），再用该卡照片材质的 alpha 通道做蒙版合成——
     * 僵尸只显示在照片材质实际有像素的地方，跟随撕边形状（"斜边裁剪"，看起来像真正
     * 画在照片上）；溢出条里的部分以僵尸自身材质渲染在相框纸面上（僵王的探出效果）。
     */
    private void drawZombiesMasked(Graphics g, int theX, int theY, int aDipY,
            int[] theZombies, MemoryImage theMaskPhoto) {
        int aCanvasW = PHOTO_W;
        int aCanvasH = PHOTO_H;
        if (sZombieCanvas == null) {
            sZombieCanvas = ModImages.blank(aCanvasW, aCanvasH);
        }
        int[] aCanvasBits = sZombieCanvas.getBits();
        java.util.Arrays.fill(aCanvasBits, 0, aCanvasW * aCanvasH, 0);

        float[][] anAnchors = theZombies.length > 1 ? ZOMBIE_ANCHORS_TWO : ZOMBIE_ANCHORS_ONE;
        for (int i = 0; i < theZombies.length; i++) {
            int aType = theZombies[i];
            float[] anAnchor = anAnchors[Math.min(i, anAnchors.length - 1)];
            int anAnchorX = theX + PHOTO_X + (int) (PHOTO_W * anAnchor[0]) + ZOMBIE_SHIFT_X;
            int anAnchorY = theY + PHOTO_Y + (int) (PHOTO_H * anAnchor[1]) + aDipY + ZOMBIE_SHIFT_Y;
            if (aType == ZombieType.ZOMBIE_BOSS) {
                // 僵王：自动落位（内容包围盒底边中心 = 目标点）+ alpha 蒙版
                // （目标点相对通用锚点的额外偏移：左 -25、上 -25）
                drawBossIntoCanvas(aCanvasW, aCanvasH, aCanvasBits,
                        (int) (PHOTO_W * 0.72f) + ZOMBIE_SHIFT_X - 45,
                        (int) (PHOTO_H * 0.95f) - 100);
                continue;
            }

            // pvzpDrawImageScaledF 的平移自带 h/2 与 w/2 的中心化偏移（aTransX =
            // w/2*s + posX + mTransX），要落到"cel 底边中心 = 锚点"，位移须是
            // (celW*s, celH*1.5*s) 的负数；坐标换算为画布相对原点（aDipY 由 blit 位
            // 置承担，不重复计算）
            Graphics aZombieG = new Graphics(sZombieCanvas);
            aZombieG.mScaleX = 1.0f;
            aZombieG.mScaleY = 1.0f;
            aZombieG.translate(anAnchorX - theX - PHOTO_X - (int) (ZOMBIE_CEL_W * ZOMBIE_DRAW_SCALE),
                    anAnchorY - theY - PHOTO_Y - aDipY - (int) (ZOMBIE_CEL_H * 1.5f * ZOMBIE_DRAW_SCALE));
            // 图鉴网格的同款逐型居中微调（AlmanacDialog.java:858-895）
            switch (aType) {
            case ZombieType.ZOMBIE_POLEVAULTER -> aZombieG.translateF(2, -3);
            case ZombieType.ZOMBIE_FLAG -> aZombieG.translateF(2, 10);
            case ZombieType.ZOMBIE_TRAFFIC_CONE -> aZombieG.translateF(0, 12);
            case ZombieType.ZOMBIE_PAIL -> aZombieG.translateF(0, 9);
            case ZombieType.ZOMBIE_FOOTBALL -> aZombieG.translateF(-15, -1);
            case ZombieType.ZOMBIE_ZAMBONI -> aZombieG.translateF(0, 3);
            case ZombieType.ZOMBIE_DOLPHIN_RIDER -> aZombieG.translateF(-2, -10);
            case ZombieType.ZOMBIE_POGO -> aZombieG.translateF(0, -3);
            case ZombieType.ZOMBIE_GARGANTUAR -> aZombieG.translateF(15, 17);
            case ZombieType.ZOMBIE_IMP -> aZombieG.translateF(-8, -7);
            case ZombieType.ZOMBIE_BUNGEE -> aZombieG.translateF(-4, 3);
            case ZombieType.ZOMBIE_DANCER -> aZombieG.translateF(0, 15);
            case ZombieType.ZOMBIE_BACKUP_DANCER -> aZombieG.translateF(-4, 20);
            case ZombieType.ZOMBIE_SNORKEL -> aZombieG.translateF(-10, 0);
            case ZombieType.ZOMBIE_YETI -> aZombieG.translateF(0, 4);
            case ZombieType.ZOMBIE_CATAPULT -> aZombieG.translateF(-24, -1);
            case ZombieType.ZOMBIE_LADDER -> aZombieG.translateF(0, -3);
            default -> {
            }
            }
            // 图鉴同款剪影（AlmanacDialog.java:1074 zombieHasSilhouette 复用）：
            // 二周目未打到 4-10 前（进度未到 40 且二周目未通关），雪人染成近黑半透明
            // 剪影而非本体（与图鉴网格同款数值）
            boolean aYetiGhost = aType == ZombieType.ZOMBIE_YETI && mSecondPage
                    && !playthroughDone() && mApp.mPlayerInfo.getLevel() < 40;
            if (aYetiGhost) {
                aZombieG.setColor(YETI_GHOST_COLOR);
                aZombieG.setColorizeImages(true);
            }
            int aDrawType = aType == ZombieType.ZOMBIE_POLEVAULTER
                    ? ZombieType.ZOMBIE_CACHED_POLEVAULTER_WITH_POLE : aType;
            mApp.mReanimatorCache.drawCachedZombie(aZombieG, 0, 0, aDrawType);
            if (aYetiGhost) {
                aZombieG.setColorizeImages(false);
            }
        }

        // alpha 蒙版：画布 alpha × 照片材质 alpha（撕边裁剪，材质外 = 0）——僵尸只在
        // 照片材质范围内渲染。逐行按各自宽度索引：照片材质 289 宽与画布窗口 290 宽
        // 差 1px，线性索引会错位且越界
        int[] aPhotoBits = theMaskPhoto.getBits();
        int aPhotoW = theMaskPhoto.mWidth;
        int aPhotoH = theMaskPhoto.mHeight;
        for (int y = 0; y < aCanvasH; y++) {
            for (int x = 0; x < aCanvasW; x++) {
                int i = y * aCanvasW + x;
                int aCanvasA = aCanvasBits[i] >>> 24;
                int aMaskA;
                if (x < aPhotoW && y < aPhotoH) {
                    aMaskA = aPhotoBits[y * aPhotoW + x] >>> 24;
                } else {
                    aMaskA = 0;
                }
                aCanvasBits[i] = (aCanvasBits[i] & 0x00FFFFFF) | (aCanvasA * aMaskA / 255 << 24);
            }
        }

        g.drawImage(sZombieCanvas, new Rect(theX + PHOTO_X, theY + PHOTO_Y + aDipY, aCanvasW, aCanvasH),
                new Rect(0, 0, aCanvasW, aCanvasH));
    }

    /**
     * 僵王：画进画布并自动落位——首帧以参考位（mTrans = 0,0）用僵王 reanim 直接渲染
     * （不经被 200×210 cel 裁掉下身的缓存图），在高出 250px 的探测画布上测出完整内容
     * 包围盒（相对 mTrans 的中心偏移），之后每帧让"内容包围盒中心 = 目标点"落位。
     * 目标点 = 照片中部偏右；照片材质外的部分由蒙版裁掉。
     */
    private void drawBossIntoCanvas(int aCanvasW, int aCanvasH, int[] aCanvasBits,
            int theTargetX, int theTargetY) {
        if (!sBossBboxReady) {
            if (sBossProbeCanvas == null) {
                sBossProbeCanvas = ModImages.blank(aCanvasW, aCanvasH);
            }
            int[] aProbeBits = sBossProbeCanvas.getBits();
            java.util.Arrays.fill(aProbeBits, 0, aProbeBits.length - 1, 0);
            Graphics aProbeG = new Graphics(sBossProbeCanvas);
            aProbeG.mScaleX = ZOMBIE_DRAW_SCALE;
            aProbeG.mScaleY = ZOMBIE_DRAW_SCALE;
            drawBossReanim(aProbeG);
            int aMinX = sBossProbeCanvas.mWidth;
            int aMaxX = -1;
            int aMinY = sBossProbeCanvas.mHeight;
            int aMaxY = -1;
            for (int y = 0; y < sBossProbeCanvas.mHeight; y++) {
                for (int x = 0; x < sBossProbeCanvas.mWidth; x++) {
                    if ((aProbeBits[y * sBossProbeCanvas.mWidth + x] >>> 24) > 0) {
                        aMinX = Math.min(aMinX, x);
                        aMaxX = Math.max(aMaxX, x);
                        aMinY = Math.min(aMinY, y);
                        aMaxY = Math.max(aMaxY, y);
                    }
                }
            }
            if (aMaxX < 0) {
                return; // 内容为空（异常）：保持隐藏
            }
            // 内容相对 mTrans(0,0) 的偏移：中心 x 与中心 y
            sBossContentOffsetX = (aMinX + aMaxX) / 2;
            sBossContentOffsetY = (aMinY + aMaxY) / 2;
            sBossBboxReady = true;
        }
        // 正式绘制：内容包围盒中心 = 目标点
        java.util.Arrays.fill(aCanvasBits, 0, aCanvasW * aCanvasH, 0);
        Graphics aG = new Graphics(sZombieCanvas);
        aG.mScaleX = ZOMBIE_DRAW_SCALE;
        aG.mScaleY = ZOMBIE_DRAW_SCALE;
        aG.translate(theTargetX - sBossContentOffsetX, theTargetY - sBossContentOffsetY);
        drawBossReanim(aG);
    }

    /**
     * 僵王 reanim 的直接渲染（复刻 ReanimatorCache.makeCachedZombieFrame 僵王分支的
     * 绘制序列：本体 anim_head_idle + 驾驶员，body1/neck/head2 隐藏后重绘分层，用后
     * 释放）——不经 200×210 缓存 cel，完整内容不被 cel 边界裁剪。
     */
    private void drawBossReanim(Graphics theG) {
        Reanimation aReanim = new Reanimation();
        aReanim.reanimationInitializeType(-524.0f, -88.0f, ReanimationType.REANIM_BOSS);
        aReanim.setFramesForLayer("anim_head_idle");
        Reanimation aReanimDriver = new Reanimation();
        aReanimDriver.reanimationInitializeType(46.0f, 22.0f, ReanimationType.REANIM_BOSS_DRIVER);
        aReanimDriver.setFramesForLayer("anim_idle");
        aReanim.draw(theG);
        aReanimDriver.draw(theG);
        aReanim.assignRenderGroupToTrack("boss_body1", Reanimation.RENDER_GROUP_HIDDEN);
        aReanim.assignRenderGroupToTrack("boss_neck", Reanimation.RENDER_GROUP_HIDDEN);
        aReanim.assignRenderGroupToTrack("boss_head2", Reanimation.RENDER_GROUP_HIDDEN);
        aReanim.draw(theG);
        aReanim.reanimationDie();
        aReanim.reanimationDelete();
        aReanimDriver.reanimationDie();
        aReanimDriver.reanimationDelete();
    }

    /** {@link #drawImageFitted} 的 cel 版：只画图集的第 {@code theCel} 格（横排图集）。 */
    private static void drawImageCelFitted(Graphics g, Image theImage, int theCel, int theX, int theY,
            int theBoxW, int theBoxH) {
        if (theImage == null) {
            return;
        }
        int aCelW = theImage.getCelWidth();
        int aCelH = theImage.getCelHeight();
        double aScale = Math.min(theBoxW / (double) aCelW, theBoxH / (double) aCelH);
        int aW = Math.max(1, (int) (aCelW * aScale));
        int aH = Math.max(1, (int) (aCelH * aScale));
        g.drawImage(theImage, new Rect(theX, theY, aW, aH),
                new Rect(theCel * aCelW, 0, aCelW, aCelH));
    }

    /** 关闭按钮：X 图（0.6 缩放，按下微降）。一级页面 = 关闭选关页，子页面 = 回上级。 */
    private void drawCloseButton(Graphics g, UiButton theButton) {
        if (sClose == null) {
            return;
        }
        int aDipY = theButton == mPressedButton ? PRESS_DIP_Y : 0;
        g.drawImage(sClose, new Rect(theButton.mRect.mX, theButton.mRect.mY + aDipY, CLOSE_W, CLOSE_H),
                new Rect(0, 0, CLOSE_SRC_W, CLOSE_SRC_H));
    }

    // ------------------------------------------------------------------
    // 交互
    // ------------------------------------------------------------------

    /** 按下：记录按住的箭头/卡片/按钮（下沉），同时在卡片纵向区域武装拖拽，不立即触发。 */
    @Override
    public void mouseDown(int x, int y, int theClickCount) {
        mMouseX = x;
        mMouseY = y;
        mPressedButton = null;
        mPressedArrow = -1;
        mPressedCard = -1;
        mDragActive = false;
        mDragMoved = false;
        for (UiButton aButton : mButtons) {
            if (aButton.mEnabled && rectContains(aButton.mRect, x, y)) {
                mPressedButton = aButton;
                return;
            }
        }
        if (mPage == PAGE_LEVELS) {
            // 内页卡（命中测试用内页几何）
            boolean aSettled = mSlidePos == mCarouselIndex;
            if (aSettled) {
                for (int i = 0; i < mCards.size(); i++) {
                    if (rectContains(frameRect(FRAME_X + (int) ((i - mSlidePos) * FRAME_PITCH)), x, y)) {
                        mPressedCard = i;
                        break;
                    }
                }
            }
            if (y >= FRAME_Y && y < FRAME_Y + FRAME_H) {
                mDragActive = true;
                mDragStartX = x;
                mDragStartSlidePos = mSlidePos;
            }
            return;
        }
        for (int aSide = 0; aSide < 2; aSide++) {
            if (arrowEnabled(aSide) && rectContains(arrowRect(aSide), x, y)) {
                mPressedArrow = aSide;
                return;
            }
        }
        boolean aSettled = mSlidePos == mCarouselIndex;
        if (aSettled) {
            for (int i = 0; i < mCards.size(); i++) {
                Rect aRect = cardRect(CARD_X + (int) ((i - mSlidePos) * CARD_PITCH));
                if (rectContains(aRect, x, y)) {
                    mPressedCard = i;
                    break;
                }
            }
        }
        // 卡片纵向区域内武装拖拽（点击箭头/关闭钮不走这里）
        if (y >= CARD_Y && y < CARD_Y + CARD_H) {
            mDragActive = true;
            mDragStartX = x;
            mDragStartSlidePos = mSlidePos;
        }
    }

    /** 拖动：移动超阈值后卡片实时跟手（1 像素 = 1/卡距 页），并解除按压下沉。 */
    @Override
    public void mouseDrag(int x, int y) {
        mMouseX = x;
        mMouseY = y;
        if (mDragActive && !mDragMoved && Math.abs(x - mDragStartX) > DRAG_THRESHOLD) {
            mDragMoved = true;
            mPressedCard = -1;
        }
        if (mDragActive && mDragMoved) {
            int aPitch = mPage == PAGE_LEVELS ? FRAME_PITCH : CARD_PITCH;
            int aMax = mPage == PAGE_LEVELS ? mCards.size() - 1 : mCards.size() - 1;
            float aPos = mDragStartSlidePos - (x - mDragStartX) / (float) aPitch;
            mSlidePos = Math.max(0, Math.min(aMax, aPos));
        }
    }

    /**
     * 松开：拖拽过则吸附到最近的页（残余距离由 update() 动画收尾），否则按点击处理
     * （仍压在按下的目标上才触发，拖出再松开 = 取消，同原生按钮）。
     */
    @Override
    public void mouseUp(int x, int y, int theClickCount) {
        mMouseX = x;
        mMouseY = y;
        boolean aWasDrag = mDragActive && mDragMoved;
        mDragActive = false;
        mDragMoved = false;
        if (aWasDrag) {
            mPressedCard = -1;
            carouselGoTo(Math.round(mSlidePos));
            return;
        }

        UiButton aPressed = mPressedButton;
        mPressedButton = null;
        int aPressedArrow = mPressedArrow;
        mPressedArrow = -1;
        int aPressedCard = mPressedCard;
        mPressedCard = -1;

        if (aPressed != null) {
            if (!rectContains(aPressed.mRect, x, y)) {
                return;
            }
            mApp.playSample(SoundType.SOUND_GRAVEBUTTON);
            if (aPressed.mAction == ACTION_CLOSE) {
                if (mPage == PAGE_LEVELS) {
                    showStagePage(mSecondPage, mAreaIndex);
                } else if (mPage == PAGE_STAGES) {
                    showPage1();
                } else {
                    closeToGameSelector();
                }
            }
            return;
        }

        if (aPressedArrow != -1) {
            if (rectContains(arrowRect(aPressedArrow), x, y)) {
                mApp.playSample(SoundType.SOUND_GRAVEBUTTON);
                // 注意：aPressedArrow 是方向（0 左 / 1 右），不是目标页下标
                carouselGoTo(mCarouselIndex + (aPressedArrow == 0 ? -1 : 1));
            }
            return;
        }

        if (aPressedCard != -1 && mSlidePos == mCarouselIndex) {
            if (aPressedCard != mCarouselIndex) {
                // 探出的相邻卡：点它直接翻到那一页
                if (mPage == PAGE_LEVELS) {
                    if (rectContains(frameRect(FRAME_X + (int) ((aPressedCard - mSlidePos) * FRAME_PITCH)), x, y)) {
                        mApp.playSample(SoundType.SOUND_GRAVEBUTTON);
                        carouselGoTo(aPressedCard);
                    }
                    return;
                }
                if (rectContains(cardRect(CARD_X + (int) ((aPressedCard - mSlidePos) * CARD_PITCH)), x, y)) {
                    mApp.playSample(SoundType.SOUND_GRAVEBUTTON);
                    carouselGoTo(aPressedCard);
                }
                return;
            }
            boolean aHit;
            if (mPage == PAGE_LEVELS) {
                aHit = rectContains(frameRect(FRAME_X), x, y);
            } else {
                aHit = rectContains(cardRect(CARD_X), x, y);
            }
            if (!aHit) {
                return;
            }
            mApp.playSample(SoundType.SOUND_GRAVEBUTTON);
            UiButton aCard = mCards.get(aPressedCard);
            if (aCard.mLocked) {
                showLockedDialog();
                return;
            }
            if (aCard.mAction == ACTION_STAGE) {
                showLevelList(aCard.mLevel - 1);
            } else if (aCard.mAction == ACTION_LEVEL) {
                launch(aCard.mLevel);
            } else {
                showStagePage(aCard.mAction == ACTION_SECOND, -1);
            }
        }
    }

    /** 轮播吸附到指定页（滑动动画由 update() 逐帧推进）。 */
    private void carouselGoTo(int theIndex) {
        mCarouselIndex = Math.max(0, Math.min(mCards.size() - 1, theIndex));
    }

    @Override
    public void keyDown(int theKey) {
        if (theKey == KeyCode.KEYCODE_ESCAPE) {
            if (mPage == PAGE_LEVELS) {
                showStagePage(mSecondPage, mAreaIndex);
            } else if (mPage == PAGE_STAGES) {
                showPage1();
            } else {
                closeToGameSelector();
            }
        } else if (mPage != PAGE_LEVELS && mSlidePos == mCarouselIndex) {
            if (theKey == KeyCode.KEYCODE_LEFT && arrowEnabled(0)) {
                carouselGoTo(mCarouselIndex - 1);
            } else if (theKey == KeyCode.KEYCODE_RIGHT && arrowEnabled(1)) {
                carouselGoTo(mCarouselIndex + 1);
            }
        }
    }

    private void launch(int theLevel) {
        close();
        mApp.killGameSelector();
        LevelSelectMod.startLevel(mApp, theLevel, mSecondPage);
    }

    /** 关闭选关页并刷新选关界面实例（kill + show，确保底层界面的状态显示全部按最新进度刷新）。 */
    private void closeToGameSelector() {
        close();
        mApp.killGameSelector();
        mApp.showGameSelector();
    }

    /** 锁定提示（通用弹窗见 {@link LevelSelectMod#showNoticeDialog}）。 */
    private void showLockedDialog() {
        LevelSelectMod.showNoticeDialog(mApp, DIALOG_LOCKED,
                LevelSelectLang.get("levelselect.locked.title"), LevelSelectLang.get("levelselect.locked.body"));
    }

    private void close() {
        WidgetManager aManager = mApp.mWidgetManager;
        if (aManager != null) {
            aManager.removeWidget(this);
        }
        mApp.safeDeleteWidget(this);
    }

    // ------------------------------------------------------------------
    // 进度与工具
    // ------------------------------------------------------------------

    /** 当前所在周目是否已整体通关（一周目页看 hasFinishedAdventure，二周目页看 ≥ 2）。 */
    private boolean playthroughDone() {
        return mSecondPage ? mApp.mPlayerInfo.mFinishedAdventure >= 2 : mApp.hasFinishedAdventure();
    }

    /** 该轮（0 = 一周目，1 = 二周目）是否已通关：第 N 轮通关 = mFinishedAdventure ≥ N+1。 */
    private boolean playthroughEarned(int thePlaythrough) {
        return mApp.mPlayerInfo.mFinishedAdventure > thePlaythrough;
    }

    /**
     * 该轮已通关的关卡数：未打到该轮 = 0；已通关该轮 = 全部 50 关；否则 =
     * 当前进度 −1（mLevel 是"下一关"）。冒险只有一份进度标量，二周目页在同一标量上
     * 解读出第二轮的进度。
     */
    private int playthroughCompletedLevels(int thePlaythrough) {
        int aFinished = mApp.mPlayerInfo.mFinishedAdventure;
        if (aFinished > thePlaythrough) {
            return TOTAL_LEVELS;
        }
        if (aFinished < thePlaythrough) {
            return 0;
        }
        return Math.max(0, Math.min(mApp.mPlayerInfo.getLevel() - 1, TOTAL_LEVELS));
    }

    /** 大关（0 基）是否已解锁：进度越过该关起点（或该轮已整体通关）。 */
    private boolean stageUnlocked(int theStage) {
        if (playthroughDone()) {
            return true;
        }
        return mApp.mPlayerInfo.getLevel() > theStage * LEVELS_PER_AREA;
    }

    /** 大关（0 基）内已通关的关卡数（该轮进度落在该大关内的部分，0..10）。 */
    private int stageCompletedLevels(int theStage) {
        int aDone = playthroughCompletedLevels(mSecondPage ? 1 : 0);
        return Math.max(0, Math.min(aDone - theStage * LEVELS_PER_AREA, LEVELS_PER_AREA));
    }

    /** 关（1..50）是否已解锁：进度到达该关（或该轮已整体通关）。 */
    private boolean levelUnlocked(int theLevel) {
        if (playthroughDone()) {
            return true;
        }
        return theLevel <= mApp.mPlayerInfo.getLevel();
    }

    /** 关（1..50）是否已完成：该轮通关 = 全部完成；否则进度已越过该关（进度关未算）。 */
    private boolean levelCompleted(int theLevel) {
        if (playthroughDone()) {
            return true;
        }
        return theLevel < mApp.mPlayerInfo.getLevel();
    }

    /** 大关（0 基）是否为黑夜系背景（黑夜/浓雾）；白天/泳池/屋顶为白天系。 */
    private static boolean stageIsNight(int theStage) {
        return theStage == 1 || theStage == 3;
    }

    /** 大关（0 基）的左底饰：白天/黑夜 → 院前，泳池/浓雾 → 泳池，屋顶 → 屋顶。 */
    private MemoryImage stageLeftDeco(int theStage) {
        if (theStage == 4) {
            return sDecoRoofLeft;
        }
        if (theStage == 2 || theStage == 3) {
            return sDecoPoolLeft;
        }
        return sDecoYardLeft;
    }

    private static String levelLabel(int theLevel, boolean theSecond) {
        int aStage = (theLevel - 1) / LEVELS_PER_AREA + 1;
        int aSub = theLevel - (aStage - 1) * LEVELS_PER_AREA;
        return (theSecond ? LevelSelectLang.get("levelselect.second.prefix") : "") + aStage + "-" + aSub;
    }

    private static boolean rectContains(Rect theRect, int theX, int theY) {
        return theX >= theRect.mX && theX < theRect.mX + theRect.mWidth
                && theY >= theRect.mY && theY < theRect.mY + theRect.mHeight;
    }
}
