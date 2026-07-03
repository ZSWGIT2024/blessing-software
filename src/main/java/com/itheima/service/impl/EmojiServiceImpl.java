// EmojiServiceImpl.java
package com.itheima.service.impl;

import com.itheima.dto.*;
import com.itheima.exception.BusinessException;
import com.itheima.pojo.*;
import com.itheima.mapper.EmojiMapper;
import com.itheima.service.EmojiService;
import com.itheima.utils.AliOssUtil;
import com.itheima.utils.ThreadLocalUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class EmojiServiceImpl implements EmojiService {

    private final EmojiMapper emojiMapper;
    private final AliOssUtil aliOssUtil;
    private final EmojiCacheService emojiCacheService;

    @Value("${upload.max-size.chat:10485760}") // 聊天文件最大10MB
    private long maxImageSize;

    // 系统Emoji分类数据（硬编码在后端）
    private static final Map<String, SystemEmojiCategory> SYSTEM_EMOJI_CATEGORIES = new LinkedHashMap<>();
    private static final Map<String, List<SystemEmoji>> SYSTEM_EMOJI_MAP = new HashMap<>();

    // 静态初始化块，加载系统Emoji数据
    static {
        // ==================== 分类定义 ====================
        SYSTEM_EMOJI_CATEGORIES.put("smileys", new SystemEmojiCategory("smileys", "😀", "笑脸"));
        SYSTEM_EMOJI_CATEGORIES.put("gestures", new SystemEmojiCategory("gestures", "👋", "手势"));
        SYSTEM_EMOJI_CATEGORIES.put("people", new SystemEmojiCategory("people", "🧑", "人物"));
        SYSTEM_EMOJI_CATEGORIES.put("hearts", new SystemEmojiCategory("hearts", "❤️", "心形"));
        SYSTEM_EMOJI_CATEGORIES.put("animals", new SystemEmojiCategory("animals", "🐶", "动物"));
        SYSTEM_EMOJI_CATEGORIES.put("nature", new SystemEmojiCategory("nature", "🌸", "自然"));
        SYSTEM_EMOJI_CATEGORIES.put("food", new SystemEmojiCategory("food", "🍎", "食物"));
        SYSTEM_EMOJI_CATEGORIES.put("activities", new SystemEmojiCategory("activities", "⚽", "活动"));
        SYSTEM_EMOJI_CATEGORIES.put("travel", new SystemEmojiCategory("travel", "✈️", "旅行"));
        SYSTEM_EMOJI_CATEGORIES.put("objects", new SystemEmojiCategory("objects", "💡", "物品"));
        SYSTEM_EMOJI_CATEGORIES.put("festivals", new SystemEmojiCategory("festivals", "🎉", "节日"));
        SYSTEM_EMOJI_CATEGORIES.put("wechat", new SystemEmojiCategory("wechat", "🥺", "微信热款"));
        SYSTEM_EMOJI_CATEGORIES.put("symbols", new SystemEmojiCategory("symbols", "🔣", "符号"));
        SYSTEM_EMOJI_CATEGORIES.put("flags", new SystemEmojiCategory("flags", "🏁", "旗帜"));

        // ==================== 😀 笑脸 ====================
        SYSTEM_EMOJI_MAP.put("smileys", Arrays.asList(
                new SystemEmoji("😀", "grinning face", "smileys"),
                new SystemEmoji("😁", "beaming face with smiling eyes", "smileys"),
                new SystemEmoji("😂", "face with tears of joy", "smileys"),
                new SystemEmoji("🤣", "rolling on the floor laughing", "smileys"),
                new SystemEmoji("😃", "grinning face with big eyes", "smileys"),
                new SystemEmoji("😄", "grinning face with smiling eyes", "smileys"),
                new SystemEmoji("😅", "grinning face with sweat", "smileys"),
                new SystemEmoji("😆", "grinning squinting face", "smileys"),
                new SystemEmoji("😉", "winking face", "smileys"),
                new SystemEmoji("😊", "smiling face with smiling eyes", "smileys"),
                new SystemEmoji("😋", "face savoring food", "smileys"),
                new SystemEmoji("😎", "smiling face with sunglasses", "smileys"),
                new SystemEmoji("😍", "smiling face with heart-eyes", "smileys"),
                new SystemEmoji("🥰", "smiling face with hearts", "smileys"),
                new SystemEmoji("😘", "face blowing a kiss", "smileys"),
                new SystemEmoji("😗", "kissing face", "smileys"),
                new SystemEmoji("😙", "kissing face with smiling eyes", "smileys"),
                new SystemEmoji("😚", "kissing face with closed eyes", "smileys"),
                new SystemEmoji("🙂", "slightly smiling face", "smileys"),
                new SystemEmoji("🤗", "hugging face", "smileys"),
                new SystemEmoji("🤩", "star-struck", "smileys"),
                new SystemEmoji("🤔", "thinking face", "smileys"),
                new SystemEmoji("🤨", "face with raised eyebrow", "smileys"),
                new SystemEmoji("😐", "neutral face", "smileys"),
                new SystemEmoji("😑", "expressionless face", "smileys"),
                new SystemEmoji("😶", "face without mouth", "smileys"),
                new SystemEmoji("🙄", "face with rolling eyes", "smileys"),
                new SystemEmoji("😏", "smirking face", "smileys"),
                new SystemEmoji("😣", "persevering face", "smileys"),
                new SystemEmoji("😥", "disappointed but relieved face", "smileys"),
                new SystemEmoji("😮", "face with open mouth", "smileys"),
                new SystemEmoji("🤐", "zipper-mouth face", "smileys"),
                new SystemEmoji("😯", "hushed face", "smileys"),
                new SystemEmoji("😪", "sleepy face", "smileys"),
                new SystemEmoji("😫", "tired face", "smileys"),
                new SystemEmoji("🥱", "yawning face", "smileys"),
                new SystemEmoji("😨", "fearful face", "smileys"),
                new SystemEmoji("😰", "anxious face with sweat", "smileys"),
                new SystemEmoji("😱", "face screaming in fear", "smileys"),
                new SystemEmoji("😲", "astonished face", "smileys"),
                new SystemEmoji("😳", "flushed face", "smileys"),
                new SystemEmoji("😵", "dizzy face", "smileys"),
                new SystemEmoji("😡", "pouting face", "smileys"),
                new SystemEmoji("😠", "angry face", "smileys"),
                new SystemEmoji("🤬", "face with symbols on mouth", "smileys"),
                new SystemEmoji("😷", "face with medical mask", "smileys"),
                new SystemEmoji("🤒", "face with thermometer", "smileys"),
                new SystemEmoji("🤕", "face with head-bandage", "smileys"),
                new SystemEmoji("🤢", "nauseated face", "smileys"),
                new SystemEmoji("🤮", "face vomiting", "smileys"),
                new SystemEmoji("🤧", "sneezing face", "smileys"),
                new SystemEmoji("🥵", "hot face", "smileys"),
                new SystemEmoji("🥶", "cold face", "smileys"),
                new SystemEmoji("🥴", "woozy face", "smileys"),
                new SystemEmoji("😈", "smiling face with horns", "smileys"),
                new SystemEmoji("👿", "angry face with horns", "smileys"),
                new SystemEmoji("👹", "ogre", "smileys"),
                new SystemEmoji("👺", "goblin", "smileys"),
                new SystemEmoji("💀", "skull", "smileys"),
                new SystemEmoji("☠️", "skull and crossbones", "smileys"),
                new SystemEmoji("👻", "ghost", "smileys"),
                new SystemEmoji("👽", "alien", "smileys"),
                new SystemEmoji("👾", "alien monster", "smileys"),
                new SystemEmoji("🤖", "robot", "smileys"),
                new SystemEmoji("😺", "smiling cat face", "smileys"),
                new SystemEmoji("😸", "grinning cat face with smiling eyes", "smileys"),
                new SystemEmoji("😹", "cat face with tears of joy", "smileys"),
                new SystemEmoji("😻", "smiling cat face with heart-eyes", "smileys"),
                new SystemEmoji("😼", "cat face with wry smile", "smileys"),
                new SystemEmoji("😽", "kissing cat face", "smileys"),
                new SystemEmoji("🙀", "weary cat face", "smileys"),
                new SystemEmoji("😿", "crying cat face", "smileys"),
                new SystemEmoji("😾", "pouting cat face", "smileys"),
                new SystemEmoji("🙈", "see-no-evil monkey", "smileys"),
                new SystemEmoji("🙉", "hear-no-evil monkey", "smileys"),
                new SystemEmoji("🙊", "speak-no-evil monkey", "smileys")
        ));

        // ==================== 👋 手势 ====================
        SYSTEM_EMOJI_MAP.put("gestures", Arrays.asList(
                new SystemEmoji("👋", "waving hand", "gestures"),
                new SystemEmoji("🤚", "raised back of hand", "gestures"),
                new SystemEmoji("🖐️", "hand with fingers splayed", "gestures"),
                new SystemEmoji("✋", "raised hand", "gestures"),
                new SystemEmoji("🖖", "vulcan salute", "gestures"),
                new SystemEmoji("🫱", "rightwards hand", "gestures"),
                new SystemEmoji("🫲", "leftwards hand", "gestures"),
                new SystemEmoji("🫳", "palm down hand", "gestures"),
                new SystemEmoji("🫴", "palm up hand", "gestures"),
                new SystemEmoji("👌", "OK hand", "gestures"),
                new SystemEmoji("🤌", "pinched fingers", "gestures"),
                new SystemEmoji("🤏", "pinching hand", "gestures"),
                new SystemEmoji("✌️", "victory hand", "gestures"),
                new SystemEmoji("🤞", "crossed fingers", "gestures"),
                new SystemEmoji("🤟", "love-you gesture", "gestures"),
                new SystemEmoji("🤘", "sign of the horns", "gestures"),
                new SystemEmoji("🤙", "call me hand", "gestures"),
                new SystemEmoji("👈", "backhand index pointing left", "gestures"),
                new SystemEmoji("👉", "backhand index pointing right", "gestures"),
                new SystemEmoji("👆", "backhand index pointing up", "gestures"),
                new SystemEmoji("🖕", "middle finger", "gestures"),
                new SystemEmoji("👇", "backhand index pointing down", "gestures"),
                new SystemEmoji("☝️", "index pointing up", "gestures"),
                new SystemEmoji("👍", "thumbs up", "gestures"),
                new SystemEmoji("👎", "thumbs down", "gestures"),
                new SystemEmoji("✊", "raised fist", "gestures"),
                new SystemEmoji("👊", "oncoming fist", "gestures"),
                new SystemEmoji("🤛", "left-facing fist", "gestures"),
                new SystemEmoji("🤜", "right-facing fist", "gestures"),
                new SystemEmoji("👏", "clapping hands", "gestures"),
                new SystemEmoji("🙌", "raising hands", "gestures"),
                new SystemEmoji("🫶", "heart hands", "gestures"),
                new SystemEmoji("🤝", "handshake", "gestures"),
                new SystemEmoji("🙏", "folded hands", "gestures"),
                new SystemEmoji("🤲", "palms up together", "gestures"),
                new SystemEmoji("💅", "nail polish", "gestures"),
                new SystemEmoji("🤳", "selfie", "gestures"),
                new SystemEmoji("💪", "flexed biceps", "gestures"),
                new SystemEmoji("🦵", "leg", "gestures"),
                new SystemEmoji("🦶", "foot", "gestures")
        ));

        // ==================== 🧑 人物 ====================
        SYSTEM_EMOJI_MAP.put("people", Arrays.asList(
                new SystemEmoji("👂", "ear", "people"),
                new SystemEmoji("👃", "nose", "people"),
                new SystemEmoji("🧠", "brain", "people"),
                new SystemEmoji("🫀", "anatomical heart", "people"),
                new SystemEmoji("🫁", "lungs", "people"),
                new SystemEmoji("🦷", "tooth", "people"),
                new SystemEmoji("🦴", "bone", "people"),
                new SystemEmoji("👀", "eyes", "people"),
                new SystemEmoji("👁️", "eye", "people"),
                new SystemEmoji("👅", "tongue", "people"),
                new SystemEmoji("👄", "mouth", "people"),
                new SystemEmoji("👶", "baby", "people"),
                new SystemEmoji("🧒", "child", "people"),
                new SystemEmoji("👦", "boy", "people"),
                new SystemEmoji("👧", "girl", "people"),
                new SystemEmoji("🧑", "person", "people"),
                new SystemEmoji("👱", "person blond hair", "people"),
                new SystemEmoji("👨", "man", "people"),
                new SystemEmoji("👩", "woman", "people"),
                new SystemEmoji("🧓", "older person", "people"),
                new SystemEmoji("👴", "old man", "people"),
                new SystemEmoji("👵", "old woman", "people"),
                new SystemEmoji("🙍", "person frowning", "people"),
                new SystemEmoji("🙎", "person pouting", "people"),
                new SystemEmoji("🙅", "person gesturing NO", "people"),
                new SystemEmoji("🙆", "person gesturing OK", "people"),
                new SystemEmoji("💁", "person tipping hand", "people"),
                new SystemEmoji("🙋", "person raising hand", "people"),
                new SystemEmoji("🧏", "deaf person", "people"),
                new SystemEmoji("🙇", "person bowing", "people"),
                new SystemEmoji("🤦", "person facepalming", "people"),
                new SystemEmoji("🤷", "person shrugging", "people"),
                new SystemEmoji("👮", "police officer", "people"),
                new SystemEmoji("🕵️", "detective", "people"),
                new SystemEmoji("💂", "guard", "people"),
                new SystemEmoji("🥷", "ninja", "people"),
                new SystemEmoji("👷", "construction worker", "people"),
                new SystemEmoji("🤴", "prince", "people"),
                new SystemEmoji("👸", "princess", "people"),
                new SystemEmoji("👳", "person wearing turban", "people"),
                new SystemEmoji("👲", "man with skullcap", "people"),
                new SystemEmoji("🧕", "woman with headscarf", "people"),
                new SystemEmoji("🤵", "person in tuxedo", "people"),
                new SystemEmoji("👰", "person with veil", "people"),
                new SystemEmoji("🤰", "pregnant woman", "people"),
                new SystemEmoji("🤱", "breast-feeding", "people"),
                new SystemEmoji("👼", "baby angel", "people"),
                new SystemEmoji("🎅", "Santa Claus", "people"),
                new SystemEmoji("🤶", "Mrs. Claus", "people"),
                new SystemEmoji("🦸", "superhero", "people"),
                new SystemEmoji("🦹", "supervillain", "people"),
                new SystemEmoji("🧙", "mage", "people"),
                new SystemEmoji("🧚", "fairy", "people"),
                new SystemEmoji("🧛", "vampire", "people"),
                new SystemEmoji("🧜", "merperson", "people"),
                new SystemEmoji("🧝", "elf", "people"),
                new SystemEmoji("🧞", "genie", "people"),
                new SystemEmoji("🧟", "zombie", "people"),
                new SystemEmoji("💆", "person getting massage", "people"),
                new SystemEmoji("💇", "person getting haircut", "people"),
                new SystemEmoji("🚶", "person walking", "people"),
                new SystemEmoji("🧍", "person standing", "people"),
                new SystemEmoji("🧎", "person kneeling", "people"),
                new SystemEmoji("🏃", "person running", "people"),
                new SystemEmoji("💃", "woman dancing", "people"),
                new SystemEmoji("🕺", "man dancing", "people"),
                new SystemEmoji("👯", "people with bunny ears", "people"),
                new SystemEmoji("🕴️", "person in suit levitating", "people")
        ));

        // ==================== ❤️ 心形 ====================
        SYSTEM_EMOJI_MAP.put("hearts", Arrays.asList(
                new SystemEmoji("❤️", "red heart", "hearts"),
                new SystemEmoji("🧡", "orange heart", "hearts"),
                new SystemEmoji("💛", "yellow heart", "hearts"),
                new SystemEmoji("💚", "green heart", "hearts"),
                new SystemEmoji("💙", "blue heart", "hearts"),
                new SystemEmoji("💜", "purple heart", "hearts"),
                new SystemEmoji("🤎", "brown heart", "hearts"),
                new SystemEmoji("🖤", "black heart", "hearts"),
                new SystemEmoji("🤍", "white heart", "hearts"),
                new SystemEmoji("💕", "two hearts", "hearts"),
                new SystemEmoji("💞", "revolving hearts", "hearts"),
                new SystemEmoji("💓", "beating heart", "hearts"),
                new SystemEmoji("💗", "growing heart", "hearts"),
                new SystemEmoji("💖", "sparkling heart", "hearts"),
                new SystemEmoji("💘", "heart with arrow", "hearts"),
                new SystemEmoji("💝", "heart with ribbon", "hearts"),
                new SystemEmoji("💟", "heart decoration", "hearts"),
                new SystemEmoji("❣️", "heart exclamation", "hearts"),
                new SystemEmoji("💔", "broken heart", "hearts"),
                new SystemEmoji("🩷", "pink heart", "hearts"),
                new SystemEmoji("🩵", "light blue heart", "hearts"),
                new SystemEmoji("🩶", "grey heart", "hearts"),
                new SystemEmoji("💋", "kiss mark", "hearts"),
                new SystemEmoji("💌", "love letter", "hearts")
        ));

        // ==================== 🐶 动物 ====================
        SYSTEM_EMOJI_MAP.put("animals", Arrays.asList(
                // 哺乳动物
                new SystemEmoji("🐶", "dog face", "animals"),
                new SystemEmoji("🐱", "cat face", "animals"),
                new SystemEmoji("🐭", "mouse face", "animals"),
                new SystemEmoji("🐹", "hamster", "animals"),
                new SystemEmoji("🐰", "rabbit face", "animals"),
                new SystemEmoji("🦊", "fox", "animals"),
                new SystemEmoji("🐻", "bear", "animals"),
                new SystemEmoji("🐼", "panda", "animals"),
                new SystemEmoji("🐨", "koala", "animals"),
                new SystemEmoji("🐯", "tiger face", "animals"),
                new SystemEmoji("🦁", "lion", "animals"),
                new SystemEmoji("🐮", "cow face", "animals"),
                new SystemEmoji("🐷", "pig face", "animals"),
                new SystemEmoji("🐽", "pig nose", "animals"),
                new SystemEmoji("🐸", "frog", "animals"),
                new SystemEmoji("🐵", "monkey face", "animals"),
                new SystemEmoji("🐒", "monkey", "animals"),
                new SystemEmoji("🦍", "gorilla", "animals"),
                new SystemEmoji("🦧", "orangutan", "animals"),
                new SystemEmoji("🐩", "poodle", "animals"),
                new SystemEmoji("🐺", "wolf", "animals"),
                new SystemEmoji("🦝", "raccoon", "animals"),
                new SystemEmoji("🐗", "boar", "animals"),
                new SystemEmoji("🦄", "unicorn", "animals"),
                new SystemEmoji("🐴", "horse face", "animals"),
                new SystemEmoji("🦓", "zebra", "animals"),
                new SystemEmoji("🦌", "deer", "animals"),
                new SystemEmoji("🐑", "ewe", "animals"),
                new SystemEmoji("🐐", "goat", "animals"),
                new SystemEmoji("🦙", "llama", "animals"),
                new SystemEmoji("🐪", "camel", "animals"),
                new SystemEmoji("🦣", "elephant", "animals"),
                new SystemEmoji("🦛", "hippopotamus", "animals"),
                new SystemEmoji("🦏", "rhinoceros", "animals"),
                new SystemEmoji("🐀", "rat", "animals"),
                new SystemEmoji("🐿️", "chipmunk", "animals"),
                new SystemEmoji("🦔", "hedgehog", "animals"),
                new SystemEmoji("🦇", "bat", "animals"),
                new SystemEmoji("🐊", "crocodile", "animals"),
                new SystemEmoji("🐢", "turtle", "animals"),
                new SystemEmoji("🦎", "lizard", "animals"),
                new SystemEmoji("🐍", "snake", "animals"),
                new SystemEmoji("🦕", "sauropod", "animals"),
                new SystemEmoji("🦖", "T-Rex", "animals"),
                // 鸟类
                new SystemEmoji("🐦", "bird", "animals"),
                new SystemEmoji("🐧", "penguin", "animals"),
                new SystemEmoji("🕊️", "dove", "animals"),
                new SystemEmoji("🦅", "eagle", "animals"),
                new SystemEmoji("🦆", "duck", "animals"),
                new SystemEmoji("🦉", "owl", "animals"),
                new SystemEmoji("🦜", "parrot", "animals"),
                new SystemEmoji("🐓", "rooster", "animals"),
                new SystemEmoji("🐤", "baby chick", "animals"),
                // 海洋生物
                new SystemEmoji("🐙", "octopus", "animals"),
                new SystemEmoji("🦑", "squid", "animals"),
                new SystemEmoji("🦐", "shrimp", "animals"),
                new SystemEmoji("🦞", "lobster", "animals"),
                new SystemEmoji("🦀", "crab", "animals"),
                new SystemEmoji("🐟", "fish", "animals"),
                new SystemEmoji("🐠", "tropical fish", "animals"),
                new SystemEmoji("🐡", "blowfish", "animals"),
                new SystemEmoji("🐬", "dolphin", "animals"),
                new SystemEmoji("🐳", "spouting whale", "animals"),
                new SystemEmoji("🐋", "whale", "animals"),
                new SystemEmoji("🦈", "shark", "animals"),
                // 昆虫
                new SystemEmoji("🦋", "butterfly", "animals"),
                new SystemEmoji("🐛", "bug", "animals"),
                new SystemEmoji("🐝", "honeybee", "animals"),
                new SystemEmoji("🐞", "lady beetle", "animals"),
                new SystemEmoji("🦗", "cricket", "animals"),
                new SystemEmoji("🐌", "snail", "animals"),
                new SystemEmoji("🕷️", "spider", "animals"),
                new SystemEmoji("🦟", "mosquito", "animals"),
                new SystemEmoji("🦂", "scorpion", "animals"),
                new SystemEmoji("🦠", "microbe", "animals")
        ));

        // ==================== 🌸 自然 ====================
        SYSTEM_EMOJI_MAP.put("nature", Arrays.asList(
                // 花
                new SystemEmoji("🌸", "cherry blossom", "nature"),
                new SystemEmoji("🌹", "rose", "nature"),
                new SystemEmoji("🌺", "hibiscus", "nature"),
                new SystemEmoji("🌻", "sunflower", "nature"),
                new SystemEmoji("🌷", "tulip", "nature"),
                new SystemEmoji("🌼", "blossom", "nature"),
                new SystemEmoji("💐", "bouquet", "nature"),
                new SystemEmoji("🌿", "herb", "nature"),
                new SystemEmoji("🍀", "four leaf clover", "nature"),
                new SystemEmoji("🌱", "seedling", "nature"),
                new SystemEmoji("🌲", "evergreen tree", "nature"),
                new SystemEmoji("🌳", "deciduous tree", "nature"),
                new SystemEmoji("🌴", "palm tree", "nature"),
                new SystemEmoji("🌵", "cactus", "nature"),
                new SystemEmoji("🍄", "mushroom", "nature"),
                new SystemEmoji("🌾", "sheaf of rice", "nature"),
                // 自然现象
                new SystemEmoji("☀️", "sun", "nature"),
                new SystemEmoji("🌞", "sun with face", "nature"),
                new SystemEmoji("🌟", "glowing star", "nature"),
                new SystemEmoji("🌠", "shooting star", "nature"),
                new SystemEmoji("🌙", "crescent moon", "nature"),
                new SystemEmoji("🌕", "full moon", "nature"),
                new SystemEmoji("🌎", "globe Americas", "nature"),
                new SystemEmoji("🌍", "globe Europe-Africa", "nature"),
                new SystemEmoji("🌏", "globe Asia-Australia", "nature"),
                new SystemEmoji("🌈", "rainbow", "nature"),
                new SystemEmoji("🌀", "cyclone", "nature"),
                new SystemEmoji("🔥", "fire", "nature"),
                new SystemEmoji("💧", "droplet", "nature"),
                new SystemEmoji("🌊", "water wave", "nature"),
                new SystemEmoji("❄️", "snowflake", "nature"),
                new SystemEmoji("☃️", "snowman", "nature"),
                new SystemEmoji("⛄", "snowman without snow", "nature"),
                new SystemEmoji("⚡", "high voltage", "nature"),
                new SystemEmoji("🌪️", "tornado", "nature")
        ));

        // ==================== 🍎 食物 ====================
        SYSTEM_EMOJI_MAP.put("food", Arrays.asList(
                // 水果
                new SystemEmoji("🍎", "red apple", "food"),
                new SystemEmoji("🍐", "pear", "food"),
                new SystemEmoji("🍊", "tangerine", "food"),
                new SystemEmoji("🍋", "lemon", "food"),
                new SystemEmoji("🍌", "banana", "food"),
                new SystemEmoji("🍉", "watermelon", "food"),
                new SystemEmoji("🍇", "grapes", "food"),
                new SystemEmoji("🍓", "strawberry", "food"),
                new SystemEmoji("🫐", "blueberries", "food"),
                new SystemEmoji("🍈", "melon", "food"),
                new SystemEmoji("🍒", "cherries", "food"),
                new SystemEmoji("🍑", "peach", "food"),
                new SystemEmoji("🥭", "mango", "food"),
                new SystemEmoji("🍍", "pineapple", "food"),
                new SystemEmoji("🥥", "coconut", "food"),
                new SystemEmoji("🥝", "kiwi fruit", "food"),
                new SystemEmoji("🍅", "tomato", "food"),
                new SystemEmoji("🍆", "eggplant", "food"),
                new SystemEmoji("🥑", "avocado", "food"),
                new SystemEmoji("🌽", "corn", "food"),
                new SystemEmoji("🥕", "carrot", "food"),
                new SystemEmoji("🥦", "broccoli", "food"),
                new SystemEmoji("🥬", "leafy green", "food"),
                new SystemEmoji("🥒", "cucumber", "food"),
                new SystemEmoji("🌶️", "hot pepper", "food"),
                new SystemEmoji("🫑", "bell pepper", "food"),
                // 主食 & 快餐
                new SystemEmoji("🍞", "bread", "food"),
                new SystemEmoji("🥐", "croissant", "food"),
                new SystemEmoji("🥖", "baguette bread", "food"),
                new SystemEmoji("🍔", "hamburger", "food"),
                new SystemEmoji("🍟", "french fries", "food"),
                new SystemEmoji("🌭", "hot dog", "food"),
                new SystemEmoji("🍕", "pizza", "food"),
                new SystemEmoji("🥪", "sandwich", "food"),
                new SystemEmoji("🌮", "taco", "food"),
                new SystemEmoji("🌯", "burrito", "food"),
                new SystemEmoji("🥟", "dumpling", "food"),
                new SystemEmoji("🍜", "steaming bowl", "food"),
                new SystemEmoji("🍝", "spaghetti", "food"),
                new SystemEmoji("🍣", "sushi", "food"),
                new SystemEmoji("🍱", "bento box", "food"),
                new SystemEmoji("🍛", "curry rice", "food"),
                new SystemEmoji("🍙", "rice ball", "food"),
                new SystemEmoji("🥠", "fortune cookie", "food"),
                // 甜点
                new SystemEmoji("🍦", "soft ice cream", "food"),
                new SystemEmoji("🍧", "shaved ice", "food"),
                new SystemEmoji("🍨", "ice cream", "food"),
                new SystemEmoji("🍩", "doughnut", "food"),
                new SystemEmoji("🍪", "cookie", "food"),
                new SystemEmoji("🎂", "birthday cake", "food"),
                new SystemEmoji("🍰", "shortcake", "food"),
                new SystemEmoji("🧁", "cupcake", "food"),
                new SystemEmoji("🍫", "chocolate", "food"),
                new SystemEmoji("🍬", "candy", "food"),
                new SystemEmoji("🍭", "lollipop", "food"),
                // 饮料
                new SystemEmoji("☕", "hot beverage", "food"),
                new SystemEmoji("🫖", "teapot", "food"),
                new SystemEmoji("🍵", "teacup without handle", "food"),
                new SystemEmoji("🧃", "beverage box", "food"),
                new SystemEmoji("🥤", "cup with straw", "food"),
                new SystemEmoji("🧋", "bubble tea", "food"),
                new SystemEmoji("🍺", "beer mug", "food"),
                new SystemEmoji("🍻", "clinking beer mugs", "food"),
                new SystemEmoji("🍷", "wine glass", "food"),
                new SystemEmoji("🥂", "clinking glasses", "food"),
                new SystemEmoji("🍸", "cocktail glass", "food"),
                new SystemEmoji("🍹", "tropical drink", "food")
        ));

        // ==================== ⚽ 活动 ====================
        SYSTEM_EMOJI_MAP.put("activities", Arrays.asList(
                // 球类运动
                new SystemEmoji("⚽", "soccer ball", "activities"),
                new SystemEmoji("🏀", "basketball", "activities"),
                new SystemEmoji("🏈", "american football", "activities"),
                new SystemEmoji("⚾", "baseball", "activities"),
                new SystemEmoji("🥎", "softball", "activities"),
                new SystemEmoji("🏐", "volleyball", "activities"),
                new SystemEmoji("🏉", "rugby football", "activities"),
                new SystemEmoji("🎾", "tennis", "activities"),
                new SystemEmoji("🏓", "ping pong", "activities"),
                new SystemEmoji("🏸", "badminton", "activities"),
                new SystemEmoji("🥏", "flying disc", "activities"),
                new SystemEmoji("🎱", "8 ball", "activities"),
                new SystemEmoji("🏏", "cricket", "activities"),
                new SystemEmoji("🏑", "field hockey", "activities"),
                new SystemEmoji("🏒", "ice hockey", "activities"),
                new SystemEmoji("🥍", "lacrosse", "activities"),
                new SystemEmoji("⛳", "flag in hole", "activities"),
                // 格斗 & 健身
                new SystemEmoji("🥊", "boxing glove", "activities"),
                new SystemEmoji("🥋", "martial arts uniform", "activities"),
                new SystemEmoji("🤼", "people wrestling", "activities"),
                new SystemEmoji("🤸", "person cartwheeling", "activities"),
                new SystemEmoji("🤺", "person fencing", "activities"),
                new SystemEmoji("🏋️", "person lifting weights", "activities"),
                new SystemEmoji("🤹", "person juggling", "activities"),
                // 水上运动
                new SystemEmoji("🏊", "person swimming", "activities"),
                new SystemEmoji("🏄", "person surfing", "activities"),
                new SystemEmoji("🚣", "person rowing boat", "activities"),
                new SystemEmoji("🏂", "snowboarder", "activities"),
                new SystemEmoji("🎿", "skis", "activities"),
                new SystemEmoji("⛸️", "ice skate", "activities"),
                new SystemEmoji("🛷", "sled", "activities"),
                new SystemEmoji("🥌", "curling stone", "activities"),
                // 其他活动
                new SystemEmoji("🎯", "bullseye", "activities"),
                new SystemEmoji("🎳", "bowling", "activities"),
                new SystemEmoji("🎣", "fishing pole", "activities"),
                new SystemEmoji("🎽", "running shirt", "activities"),
                new SystemEmoji("🥅", "goal net", "activities"),
                new SystemEmoji("🎪", "circus tent", "activities"),
                new SystemEmoji("🎨", "artist palette", "activities"),
                new SystemEmoji("🎵", "musical note", "activities"),
                new SystemEmoji("🎶", "musical notes", "activities"),
                new SystemEmoji("🎤", "microphone", "activities"),
                new SystemEmoji("🎧", "headphone", "activities"),
                new SystemEmoji("🎷", "saxophone", "activities"),
                new SystemEmoji("🎸", "guitar", "activities"),
                new SystemEmoji("🎹", "musical keyboard", "activities"),
                new SystemEmoji("🎺", "trumpet", "activities"),
                new SystemEmoji("🎻", "violin", "activities"),
                new SystemEmoji("🥁", "drum", "activities"),
                new SystemEmoji("🎮", "video game", "activities"),
                new SystemEmoji("🕹️", "joystick", "activities"),
                new SystemEmoji("🎲", "game die", "activities"),
                new SystemEmoji("♟️", "chess pawn", "activities"),
                new SystemEmoji("🎭", "performing arts", "activities")
        ));

        // ==================== ✈️ 旅行 & 交通 ====================
        SYSTEM_EMOJI_MAP.put("travel", Arrays.asList(
                // 航空
                new SystemEmoji("✈️", "airplane", "travel"),
                new SystemEmoji("🛫", "airplane departure", "travel"),
                new SystemEmoji("🛬", "airplane arrival", "travel"),
                new SystemEmoji("💺", "seat", "travel"),
                new SystemEmoji("🚁", "helicopter", "travel"),
                new SystemEmoji("🛩️", "small airplane", "travel"),
                new SystemEmoji("🛰️", "satellite", "travel"),
                new SystemEmoji("🚀", "rocket", "travel"),
                new SystemEmoji("🛸", "flying saucer", "travel"),
                // 铁路
                new SystemEmoji("🚂", "locomotive", "travel"),
                new SystemEmoji("🚊", "tram", "travel"),
                new SystemEmoji("🚉", "station", "travel"),
                new SystemEmoji("🚆", "train", "travel"),
                new SystemEmoji("🚄", "high-speed train", "travel"),
                new SystemEmoji("🚅", "bullet train", "travel"),
                new SystemEmoji("🚈", "light rail", "travel"),
                new SystemEmoji("🚇", "metro", "travel"),
                new SystemEmoji("🚝", "monorail", "travel"),
                new SystemEmoji("🚋", "tram car", "travel"),
                new SystemEmoji("🚃", "railway car", "travel"),
                // 公路
                new SystemEmoji("🚗", "automobile", "travel"),
                new SystemEmoji("🚕", "taxi", "travel"),
                new SystemEmoji("🚙", "SUV", "travel"),
                new SystemEmoji("🚌", "bus", "travel"),
                new SystemEmoji("🚎", "trolleybus", "travel"),
                new SystemEmoji("🏎️", "racing car", "travel"),
                new SystemEmoji("🚓", "police car", "travel"),
                new SystemEmoji("🚑", "ambulance", "travel"),
                new SystemEmoji("🚒", "fire engine", "travel"),
                new SystemEmoji("🚐", "minibus", "travel"),
                new SystemEmoji("🚛", "articulated lorry", "travel"),
                new SystemEmoji("🚚", "truck", "travel"),
                new SystemEmoji("🚜", "tractor", "travel"),
                new SystemEmoji("🛻", "pickup truck", "travel"),
                // 两轮 & 三轮
                new SystemEmoji("🚲", "bicycle", "travel"),
                new SystemEmoji("🛴", "scooter", "travel"),
                new SystemEmoji("🛵", "motor scooter", "travel"),
                new SystemEmoji("🏍️", "motorcycle", "travel"),
                new SystemEmoji("🛺", "auto rickshaw", "travel"),
                // 船舶
                new SystemEmoji("⚓", "anchor", "travel"),
                new SystemEmoji("⛵", "sailboat", "travel"),
                new SystemEmoji("🛶", "canoe", "travel"),
                new SystemEmoji("🚤", "speedboat", "travel"),
                new SystemEmoji("🛳️", "passenger ship", "travel"),
                new SystemEmoji("⛴️", "ferry", "travel"),
                new SystemEmoji("🚢", "ship", "travel"),
                // 交通标志
                new SystemEmoji("🚦", "traffic light", "travel"),
                new SystemEmoji("🚥", "horizontal traffic light", "travel"),
                new SystemEmoji("🛑", "stop sign", "travel"),
                new SystemEmoji("🚧", "construction", "travel"),
                new SystemEmoji("⛽", "fuel pump", "travel"),
                new SystemEmoji("🗺️", "world map", "travel"),
                new SystemEmoji("🧭", "compass", "travel")
        ));

        // ==================== 💡 物品 ====================
        SYSTEM_EMOJI_MAP.put("objects", Arrays.asList(
                // 照明
                new SystemEmoji("💡", "light bulb", "objects"),
                new SystemEmoji("🔦", "flashlight", "objects"),
                new SystemEmoji("🕯️", "candle", "objects"),
                new SystemEmoji("🏮", "red paper lantern", "objects"),
                // 科技
                new SystemEmoji("📱", "mobile phone", "objects"),
                new SystemEmoji("💻", "laptop", "objects"),
                new SystemEmoji("⌨️", "keyboard", "objects"),
                new SystemEmoji("🖥️", "desktop computer", "objects"),
                new SystemEmoji("🖨️", "printer", "objects"),
                new SystemEmoji("📷", "camera", "objects"),
                new SystemEmoji("📸", "camera with flash", "objects"),
                new SystemEmoji("📹", "video camera", "objects"),
                new SystemEmoji("📼", "videocassette", "objects"),
                new SystemEmoji("🔍", "magnifying glass tilted left", "objects"),
                new SystemEmoji("🔎", "magnifying glass tilted right", "objects"),
                new SystemEmoji("🔬", "microscope", "objects"),
                new SystemEmoji("🔭", "telescope", "objects"),
                new SystemEmoji("📡", "satellite antenna", "objects"),
                // 文具
                new SystemEmoji("✏️", "pencil", "objects"),
                new SystemEmoji("✒️", "fountain pen", "objects"),
                new SystemEmoji("🖊️", "pen", "objects"),
                new SystemEmoji("📖", "open book", "objects"),
                new SystemEmoji("📚", "books", "objects"),
                new SystemEmoji("📕", "closed book", "objects"),
                new SystemEmoji("📰", "newspaper", "objects"),
                new SystemEmoji("🔖", "bookmark", "objects"),
                new SystemEmoji("📎", "paperclip", "objects"),
                new SystemEmoji("📌", "pushpin", "objects"),
                new SystemEmoji("✂️", "scissors", "objects"),
                // 物品
                new SystemEmoji("🔑", "key", "objects"),
                new SystemEmoji("🔒", "locked", "objects"),
                new SystemEmoji("🔓", "unlocked", "objects"),
                new SystemEmoji("🗿", "moai", "objects"),
                new SystemEmoji("⚰️", "coffin", "objects"),
                new SystemEmoji("🪦", "headstone", "objects"),
                new SystemEmoji("🏺", "amphora", "objects"),
                new SystemEmoji("💈", "barber pole", "objects"),
                new SystemEmoji("🚬", "cigarette", "objects"),
                new SystemEmoji("🛏️", "bed", "objects"),
                new SystemEmoji("🛋️", "couch and lamp", "objects"),
                new SystemEmoji("🚽", "toilet", "objects"),
                new SystemEmoji("🚿", "shower", "objects"),
                new SystemEmoji("🛀", "person taking bath", "objects"),
                new SystemEmoji("⌚", "watch", "objects"),
                new SystemEmoji("⏰", "alarm clock", "objects"),
                new SystemEmoji("💳", "credit card", "objects"),
                new SystemEmoji("💰", "money bag", "objects"),
                new SystemEmoji("💎", "gem stone", "objects"),
                new SystemEmoji("🎁", "wrapped gift", "objects"),
                new SystemEmoji("💣", "bomb", "objects"),
                new SystemEmoji("🔫", "pistol", "objects"),
                new SystemEmoji("🏹", "bow and arrow", "objects"),
                new SystemEmoji("🛡️", "shield", "objects")
        ));

        // ==================== 🎉 节日 ====================
        SYSTEM_EMOJI_MAP.put("festivals", Arrays.asList(
                new SystemEmoji("🎉", "party popper", "festivals"),
                new SystemEmoji("🎊", "confetti ball", "festivals"),
                new SystemEmoji("🎈", "balloon", "festivals"),
                new SystemEmoji("🎀", "ribbon", "festivals"),
                new SystemEmoji("🎁", "wrapped gift", "festivals"),
                new SystemEmoji("🎃", "jack-o-lantern", "festivals"),
                new SystemEmoji("🎄", "Christmas tree", "festivals"),
                new SystemEmoji("🎆", "fireworks", "festivals"),
                new SystemEmoji("🎇", "sparkler", "festivals"),
                new SystemEmoji("🧨", "firecracker", "festivals"),
                new SystemEmoji("✨", "sparkles", "festivals"),
                new SystemEmoji("🎋", "tanabata tree", "festivals"),
                new SystemEmoji("🎍", "pine decoration", "festivals"),
                new SystemEmoji("🎎", "Japanese dolls", "festivals"),
                new SystemEmoji("🎏", "carp streamer", "festivals"),
                new SystemEmoji("🎐", "wind chime", "festivals"),
                new SystemEmoji("🎑", "moon viewing", "festivals"),
                new SystemEmoji("🧧", "red envelope", "festivals"),
                new SystemEmoji("🎗️", "reminder ribbon", "festivals"),
                new SystemEmoji("🎟️", "admission tickets", "festivals"),
                new SystemEmoji("🎫", "ticket", "festivals"),
                new SystemEmoji("🎖️", "military medal", "festivals"),
                new SystemEmoji("🏆", "trophy", "festivals"),
                new SystemEmoji("🏅", "sports medal", "festivals"),
                new SystemEmoji("🥇", "1st place medal", "festivals"),
                new SystemEmoji("🥈", "2nd place medal", "festivals"),
                new SystemEmoji("🥉", "3rd place medal", "festivals"),
                new SystemEmoji("🪄", "magic wand", "festivals"),
                new SystemEmoji("🎂", "birthday cake", "festivals"),
                new SystemEmoji("🥳", "partying face", "festivals")
        ));

        // ==================== 🥺 微信热款 ====================
        SYSTEM_EMOJI_MAP.put("wechat", Arrays.asList(
                // 微信热门脸（狗头系列）
                new SystemEmoji("🥺", "pleading face", "wechat"),
                new SystemEmoji("🫡", "saluting face", "wechat"),
                new SystemEmoji("🫠", "melting face", "wechat"),
                new SystemEmoji("🫣", "face with peeking eye", "wechat"),
                new SystemEmoji("🫤", "face with diagonal mouth", "wechat"),
                new SystemEmoji("🥸", "disguised face", "wechat"),
                new SystemEmoji("🫨", "shaking face", "wechat"),
                new SystemEmoji("😶‍🌫️", "face in clouds", "wechat"),
                // 萌宠爪印 & 狗猫变体（微信狗头猫头文化）
                new SystemEmoji("🐾", "paw prints", "wechat"),
                new SystemEmoji("🐕", "dog", "wechat"),
                new SystemEmoji("🦮", "guide dog", "wechat"),
                new SystemEmoji("🐕‍🦺", "service dog", "wechat"),
                new SystemEmoji("🐈", "cat", "wechat"),
                new SystemEmoji("🐈‍⬛", "black cat", "wechat"),
                // 新晋萌宠
                new SystemEmoji("🦦", "otter", "wechat"),
                new SystemEmoji("🦭", "seal", "wechat"),
                new SystemEmoji("🦥", "sloth", "wechat"),
                new SystemEmoji("🦫", "beaver", "wechat"),
                // 鸟类补充
                new SystemEmoji("🦤", "dodo", "wechat"),
                new SystemEmoji("🪿", "goose", "wechat")
        ));

        // ==================== 🔣 符号 ====================
        SYSTEM_EMOJI_MAP.put("symbols", Arrays.asList(
                // 方向 & 标志
                new SystemEmoji("🔣", "input symbols", "symbols"),
                new SystemEmoji("🔤", "input latin letters", "symbols"),
                new SystemEmoji("🔡", "input latin lowercase", "symbols"),
                new SystemEmoji("🔠", "input latin uppercase", "symbols"),
                new SystemEmoji("🔢", "input numbers", "symbols"),
                new SystemEmoji("#️⃣", "keycap #", "symbols"),
                new SystemEmoji("0️⃣", "keycap 0", "symbols"),
                new SystemEmoji("1️⃣", "keycap 1", "symbols"),
                new SystemEmoji("2️⃣", "keycap 2", "symbols"),
                new SystemEmoji("3️⃣", "keycap 3", "symbols"),
                new SystemEmoji("4️⃣", "keycap 4", "symbols"),
                new SystemEmoji("5️⃣", "keycap 5", "symbols"),
                new SystemEmoji("6️⃣", "keycap 6", "symbols"),
                new SystemEmoji("7️⃣", "keycap 7", "symbols"),
                new SystemEmoji("8️⃣", "keycap 8", "symbols"),
                new SystemEmoji("9️⃣", "keycap 9", "symbols"),
                new SystemEmoji("🔟", "keycap 10", "symbols"),
                // 通用符号
                new SystemEmoji("💯", "hundred points", "symbols"),
                new SystemEmoji("💢", "anger symbol", "symbols"),
                new SystemEmoji("💥", "collision", "symbols"),
                new SystemEmoji("💫", "dizzy", "symbols"),
                new SystemEmoji("💦", "sweat droplets", "symbols"),
                new SystemEmoji("💨", "dashing away", "symbols"),
                new SystemEmoji("🕳️", "hole", "symbols"),
                new SystemEmoji("💬", "speech balloon", "symbols"),
                new SystemEmoji("🗨️", "left speech bubble", "symbols"),
                new SystemEmoji("🗯️", "right anger bubble", "symbols"),
                new SystemEmoji("💭", "thought balloon", "symbols"),
                new SystemEmoji("💤", "ZZZ", "symbols"),
                // 箭头
                new SystemEmoji("⬆️", "up arrow", "symbols"),
                new SystemEmoji("⬇️", "down arrow", "symbols"),
                new SystemEmoji("⬅️", "left arrow", "symbols"),
                new SystemEmoji("➡️", "right arrow", "symbols"),
                new SystemEmoji("🔄", "counterclockwise arrows", "symbols"),
                new SystemEmoji("🔃", "clockwise arrows", "symbols"),
                // 形状 & 标志
                new SystemEmoji("🔴", "red circle", "symbols"),
                new SystemEmoji("🟠", "orange circle", "symbols"),
                new SystemEmoji("🟡", "yellow circle", "symbols"),
                new SystemEmoji("🟢", "green circle", "symbols"),
                new SystemEmoji("🔵", "blue circle", "symbols"),
                new SystemEmoji("🟣", "purple circle", "symbols"),
                new SystemEmoji("⚫", "black circle", "symbols"),
                new SystemEmoji("⚪", "white circle", "symbols"),
                new SystemEmoji("🔲", "black square button", "symbols"),
                new SystemEmoji("🔳", "white square button", "symbols"),
                new SystemEmoji("✅", "green check mark", "symbols"),
                new SystemEmoji("❌", "cross mark", "symbols"),
                new SystemEmoji("❓", "question mark", "symbols"),
                new SystemEmoji("❗", "exclamation mark", "symbols"),
                new SystemEmoji("🚫", "prohibited", "symbols"),
                new SystemEmoji("🚸", "children crossing", "symbols"),
                new SystemEmoji("☢️", "radioactive", "symbols"),
                new SystemEmoji("☣️", "biohazard", "symbols"),
                new SystemEmoji("♻️", "recycling symbol", "symbols"),
                new SystemEmoji("📛", "name badge", "symbols"),
                new SystemEmoji("🔞", "no one under eighteen", "symbols"),
                // 星座
                new SystemEmoji("♈", "Aries", "symbols"),
                new SystemEmoji("♉", "Taurus", "symbols"),
                new SystemEmoji("♊", "Gemini", "symbols"),
                new SystemEmoji("♋", "Cancer", "symbols"),
                new SystemEmoji("♌", "Leo", "symbols"),
                new SystemEmoji("♍", "Virgo", "symbols"),
                new SystemEmoji("♎", "Libra", "symbols"),
                new SystemEmoji("♏", "Scorpio", "symbols"),
                new SystemEmoji("♐", "Sagittarius", "symbols"),
                new SystemEmoji("♑", "Capricorn", "symbols"),
                new SystemEmoji("♒", "Aquarius", "symbols"),
                new SystemEmoji("♓", "Pisces", "symbols"),
                new SystemEmoji("⛎", "Ophiuchus", "symbols")
        ));

        // ==================== 🏁 旗帜 ====================
        SYSTEM_EMOJI_MAP.put("flags", Arrays.asList(
                // 通用旗帜
                new SystemEmoji("🏁", "chequered flag", "flags"),
                new SystemEmoji("🚩", "triangular flag", "flags"),
                new SystemEmoji("🎌", "crossed flags", "flags"),
                new SystemEmoji("🏴", "black flag", "flags"),
                new SystemEmoji("🏳️", "white flag", "flags"),
                new SystemEmoji("🏳️‍🌈", "rainbow flag", "flags"),
                new SystemEmoji("🏴‍☠️", "pirate flag", "flags"),
                // 亚洲
                new SystemEmoji("🇨🇳", "China", "flags"),
                new SystemEmoji("🇯🇵", "Japan", "flags"),
                new SystemEmoji("🇰🇷", "South Korea", "flags"),
                new SystemEmoji("🇮🇳", "India", "flags"),
                new SystemEmoji("🇸🇬", "Singapore", "flags"),
                new SystemEmoji("🇹🇭", "Thailand", "flags"),
                new SystemEmoji("🇻🇳", "Vietnam", "flags"),
                new SystemEmoji("🇲🇾", "Malaysia", "flags"),
                new SystemEmoji("🇵🇭", "Philippines", "flags"),
                new SystemEmoji("🇮🇩", "Indonesia", "flags"),
                new SystemEmoji("🇹🇷", "Turkey", "flags"),
                new SystemEmoji("🇸🇦", "Saudi Arabia", "flags"),
                new SystemEmoji("🇦🇪", "UAE", "flags"),
                new SystemEmoji("🇮🇱", "Israel", "flags"),
                // 欧洲
                new SystemEmoji("🇬🇧", "United Kingdom", "flags"),
                new SystemEmoji("🇫🇷", "France", "flags"),
                new SystemEmoji("🇩🇪", "Germany", "flags"),
                new SystemEmoji("🇮🇹", "Italy", "flags"),
                new SystemEmoji("🇪🇸", "Spain", "flags"),
                new SystemEmoji("🇵🇹", "Portugal", "flags"),
                new SystemEmoji("🇳🇱", "Netherlands", "flags"),
                new SystemEmoji("🇧🇪", "Belgium", "flags"),
                new SystemEmoji("🇨🇭", "Switzerland", "flags"),
                new SystemEmoji("🇦🇹", "Austria", "flags"),
                new SystemEmoji("🇸🇪", "Sweden", "flags"),
                new SystemEmoji("🇳🇴", "Norway", "flags"),
                new SystemEmoji("🇩🇰", "Denmark", "flags"),
                new SystemEmoji("🇫🇮", "Finland", "flags"),
                new SystemEmoji("🇮🇪", "Ireland", "flags"),
                new SystemEmoji("🇵🇱", "Poland", "flags"),
                new SystemEmoji("🇨🇿", "Czech Republic", "flags"),
                new SystemEmoji("🇬🇷", "Greece", "flags"),
                new SystemEmoji("🇭🇺", "Hungary", "flags"),
                new SystemEmoji("🇷🇴", "Romania", "flags"),
                new SystemEmoji("🇺🇦", "Ukraine", "flags"),
                new SystemEmoji("🇷🇺", "Russia", "flags"),
                // 美洲
                new SystemEmoji("🇺🇸", "United States", "flags"),
                new SystemEmoji("🇨🇦", "Canada", "flags"),
                new SystemEmoji("🇲🇽", "Mexico", "flags"),
                new SystemEmoji("🇧🇷", "Brazil", "flags"),
                new SystemEmoji("🇦🇷", "Argentina", "flags"),
                new SystemEmoji("🇨🇱", "Chile", "flags"),
                new SystemEmoji("🇨🇴", "Colombia", "flags"),
                // 大洋洲
                new SystemEmoji("🇦🇺", "Australia", "flags"),
                new SystemEmoji("🇳🇿", "New Zealand", "flags"),
                // 非洲
                new SystemEmoji("🇿🇦", "South Africa", "flags"),
                new SystemEmoji("🇪🇬", "Egypt", "flags"),
                new SystemEmoji("🇳🇬", "Nigeria", "flags"),
                new SystemEmoji("🇰🇪", "Kenya", "flags"),
                new SystemEmoji("🇲🇦", "Morocco", "flags")
        ));
    }

    // 内部类，用于组织系统Emoji数据
    private static class SystemEmojiCategory {
        String id;
        String icon;
        String name;

        SystemEmojiCategory(String id, String icon, String name) {
            this.id = id;
            this.icon = icon;
            this.name = name;
        }
    }

    private static class SystemEmoji {
        String code;
        String name;
        String category;

        SystemEmoji(String code, String name, String category) {
            this.code = code;
            this.name = name;
            this.category = category;
        }
    }

    @Override
    public List<Map<String, Object>> getSystemEmojiCategories() {
        List<Map<String, Object>> categories = new ArrayList<>();
        for (SystemEmojiCategory category : SYSTEM_EMOJI_CATEGORIES.values()) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", category.id);
            map.put("icon", category.icon);
            map.put("name", category.name);
            categories.add(map);
        }
        return categories;
    }

    @Override
    public List<EmojiDTO> getSystemEmojis(String category) {
        List<SystemEmoji> emojiList = SYSTEM_EMOJI_MAP.getOrDefault(category, new ArrayList<>());
        return emojiList.stream().map(se -> {
            EmojiDTO dto = new EmojiDTO();
            dto.setCode(se.code);
            dto.setName(se.name);
            dto.setCategory(se.category);
            dto.setType("emoji");
            return dto;
        }).collect(Collectors.toList());
    }

    @Override
    public List<EmojiPackDTO> getEmojiPacks() {
        // 查缓存
        List<EmojiPackDTO> cached = emojiCacheService.getCachedPacks();
        if (cached != null) return cached;

        List<EmojiPack> packs = emojiMapper.selectAllPacks();
        List<EmojiPackDTO> dtos = new ArrayList<>();

        for (EmojiPack pack : packs) {
            EmojiPackDTO dto = new EmojiPackDTO();
            dto.setId(pack.getId());
            dto.setPackName(pack.getPackName());
            dto.setCoverUrl(pack.getCoverUrl());
            dto.setDescription(pack.getDescription());
            dto.setItemCount(emojiMapper.countPackItems(pack.getId()));
            dtos.add(dto);
        }
        // 写缓存（防穿透）
        if (dtos.isEmpty()) {
            emojiCacheService.cacheEmptyPacks();
        } else {
            emojiCacheService.cachePacks(dtos);
        }
        return dtos;
    }

    @Override
    public List<EmojiPackItemDTO> getEmojiPackItems(Long packId) {
        // 查缓存
        List<EmojiPackItemDTO> cached = emojiCacheService.getCachedPackItems(packId);
        if (cached != null) return cached;

        Integer userId = getCurrentUserId();
        List<EmojiPackItem> items = emojiMapper.selectPackItems(packId);
        List<EmojiPackItemDTO> dtos = new ArrayList<>();

        for (EmojiPackItem item : items) {
            EmojiPackItemDTO dto = new EmojiPackItemDTO();
            dto.setId(item.getId());
            dto.setPackId(item.getPackId());
            dto.setImageUrl(item.getImageUrl());
            dto.setDescription(item.getDescription());
            // 检查是否已收藏
            int count = emojiMapper.checkPackItemFavorite(userId, item.getId());
            dto.setIsFavorite(count > 0);
            dtos.add(dto);
        }
        // 写缓存（防穿透）
        if (dtos.isEmpty()) {
            emojiCacheService.cacheEmptyPackItems(packId);
        } else {
            emojiCacheService.cachePackItems(packId, dtos);
        }
        return dtos;
    }

    @Override
    @Transactional
    public EmojiPackDTO createEmojiPack(EmojiPackDTO emojiPackDTO) {
        // 参数校验
        if (emojiPackDTO.getPackName() == null || emojiPackDTO.getPackName().trim().isEmpty()) {
            throw new BusinessException("表情包名称不能为空");
        }

        EmojiPack emojiPack = new EmojiPack();
        emojiPack.setPackName(emojiPackDTO.getPackName());
        emojiPack.setCoverUrl(emojiPackDTO.getCoverUrl());
        emojiPack.setDescription(emojiPackDTO.getDescription());
        emojiPack.setStatus(1); // 默认启用

        emojiMapper.insertEmojiPack(emojiPack);
        emojiCacheService.evictPacks(); // 表情包列表变更

        emojiPackDTO.setId(emojiPack.getId());
        emojiPackDTO.setItemCount(0);

        return emojiPackDTO;
    }

    @Override
    @Transactional
    public void updateEmojiPack(EmojiPackDTO emojiPackDTO) {
        // 检查表情包是否存在
        EmojiPack existingPack = emojiMapper.selectPackById(emojiPackDTO.getId());
        if (existingPack == null) {
            throw new BusinessException("表情包不存在");
        }

        EmojiPack emojiPack = new EmojiPack();
        emojiPack.setId(emojiPackDTO.getId());
        emojiPack.setPackName(emojiPackDTO.getPackName());
        emojiPack.setCoverUrl(emojiPackDTO.getCoverUrl());
        emojiPack.setDescription(emojiPackDTO.getDescription());

        emojiMapper.updateEmojiPack(emojiPack);
        emojiCacheService.evictPacks(); // 表情包信息变更
    }

    @Override
    @Transactional
    public void deleteEmojiPack(Long packId) {
        // 检查表情包是否存在
        EmojiPack pack = emojiMapper.selectPackById(packId);
        if (pack == null) {
            throw new BusinessException("表情包不存在");
        }

        // 软删除或硬删除，这里使用硬删除
        emojiMapper.deleteEmojiPack(packId);
        emojiCacheService.evictAllEmojiPackCache(packId); // 清除表情包及内容缓存
    }

    @Override
    public String uploadPackCover(MultipartFile file) {
        try {
            // 1. 文件校验
            if (file.isEmpty()) {
                throw new BusinessException("文件不能为空");
            }

            if (file.getSize() > maxImageSize) {
                throw new BusinessException("图片大小不能超过 " + (maxImageSize / 1024 / 1024) + "MB");
            }

            // 2. 校验文件类型
            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                throw new BusinessException("请上传图片文件");
            }

            // 3. 生成OSS路径
            String originalFilename = file.getOriginalFilename();
            String extension = getFileExtension(originalFilename);
            String datePath = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
            String uuid = UUID.randomUUID().toString();

            // OSS对象名称：emoji/pack/cover/{date}/{uuid}.{ext}
            String objectName = String.format("emoji/pack/cover/%s/%s.%s",
                    datePath, uuid, extension);

            // 4. 上传到OSS
            String fileUrl = aliOssUtil.uploadFile(objectName, file.getInputStream());
            log.info("表情包封面上传成功: {}", fileUrl);

            return fileUrl;

        } catch (IOException e) {
            log.error("表情包封面上传失败", e);
            throw new BusinessException("封面上传失败，请稍后重试");
        }
    }

    @Override
    @Transactional
    public List<EmojiPackItemDTO> uploadPackItems(Long packId, List<MultipartFile> files, List<String> descriptions) {
        // 1. 检查表情包是否存在
        EmojiPack pack = emojiMapper.selectPackById(packId);
        if (pack == null) {
            throw new BusinessException("表情包不存在");
        }

        if (files == null || files.isEmpty()) {
            throw new BusinessException("请选择要上传的图片");
        }

        List<EmojiPackItemDTO> result = new ArrayList<>();

        try {
            for (int i = 0; i < files.size(); i++) {
                MultipartFile file = files.get(i);

                // 文件校验
                if (file.isEmpty()) continue;

                if (file.getSize() > maxImageSize) {
                    throw new BusinessException("图片大小不能超过 " + (maxImageSize / 1024 / 1024) + "MB");
                }

                String contentType = file.getContentType();
                if (contentType == null || !contentType.startsWith("image/")) {
                    throw new BusinessException("请上传图片文件");
                }

                // 生成OSS路径
                String originalFilename = file.getOriginalFilename();
                String extension = getFileExtension(originalFilename);
                String datePath = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
                String uuid = UUID.randomUUID().toString();

                // OSS对象名称：emoji/pack/item/{packId}/{date}/{uuid}.{ext}
                String objectName = String.format("emoji/pack/item/%d/%s/%s.%s",
                        packId, datePath, uuid, extension);

                // 上传到OSS
                String fileUrl = aliOssUtil.uploadFile(objectName, file.getInputStream());

                // 获取描述
                String description = (descriptions != null && descriptions.size() > i)
                        ? descriptions.get(i) : null;

                // 保存到数据库
                EmojiPackItem item = new EmojiPackItem();
                item.setPackId(packId);
                item.setImageUrl(fileUrl);
                item.setDescription(description);
                item.setStatus(1);

                emojiMapper.insertPackItem(item);

                // 构建返回DTO
                EmojiPackItemDTO itemDTO = new EmojiPackItemDTO();
                itemDTO.setId(item.getId());
                itemDTO.setPackId(packId);
                itemDTO.setImageUrl(fileUrl);
                itemDTO.setDescription(description);
                itemDTO.setIsFavorite(false);

                result.add(itemDTO);
            }

            log.info("批量上传表情包图片成功，packId: {}, 数量: {}", packId, result.size());
            emojiCacheService.evictPackItems(packId); // 表情包内容变更
            return result;

        } catch (IOException e) {
            log.error("表情包图片上传失败", e);
            throw new BusinessException("图片上传失败，请稍后重试");
        }
    }

    @Override
    @Transactional
    public void updatePackItem(EmojiPackItemDTO itemDTO) {
        EmojiPackItem item = emojiMapper.selectPackItemById(itemDTO.getId());
        if (item == null) {
            throw new BusinessException("表情包图片不存在");
        }

        EmojiPackItem updateItem = new EmojiPackItem();
        updateItem.setId(itemDTO.getId());
        updateItem.setDescription(itemDTO.getDescription());

        emojiMapper.updatePackItem(updateItem);
        emojiCacheService.evictPackItems(item.getPackId());
    }

    @Override
    @Transactional
    public void deletePackItem(Long itemId) {
        EmojiPackItem item = emojiMapper.selectPackItemById(itemId);
        if (item == null) {
            throw new BusinessException("表情包图片不存在");
        }

        emojiMapper.deletePackItem(itemId);
        emojiCacheService.evictPackItems(item.getPackId()); // 表情包内容变更
    }

    @Override
    @Transactional
    public void batchDeletePackItems(List<Long> itemIds) {
        if (itemIds == null || itemIds.isEmpty()) {
            return;
        }
        String idsStr = StringUtils.join(itemIds, ",");
        emojiMapper.batchDeletePackItems(idsStr);
    }

    /**
     * 获取文件扩展名
     */
    private String getFileExtension(String fileName) {
        if (fileName == null) return "";
        int dotIndex = fileName.lastIndexOf('.');
        return dotIndex == -1 ? "" : fileName.substring(dotIndex + 1);
    }

    @Override
    public Map<String, Object> getFavorites(Integer type, Integer page, Integer pageSize) {
        Integer userId = getCurrentUserId();
        int offset = (page - 1) * pageSize;
        Map<String, Object> result = new HashMap<>();

        if (type == 1) { // Emoji收藏
            List<UserEmojiFavorite> favorites = emojiMapper.selectFavoriteEmojis(userId, offset, pageSize);
            int total = emojiMapper.countFavoriteEmojis(userId);

            List<FavoriteDTO> items = favorites.stream().map(f -> {
                FavoriteDTO dto = new FavoriteDTO();
                dto.setId(f.getId());
                dto.setType(1);
                dto.setEmojiCode(f.getEmojiCode());
                dto.setFavoriteId(f.getId());
                return dto;
            }).collect(Collectors.toList());

            result.put("items", items);
            result.put("total", total);
            result.put("page", page);
            result.put("pageSize", pageSize);
            result.put("totalPages", (total + pageSize - 1) / pageSize);

        } else { // 表情包收藏
            List<Map<String, Object>> favorites = emojiMapper.selectFavoritePackItems(userId, offset, pageSize);
            int total = emojiMapper.countFavoritePackItems(userId);

            List<FavoriteDTO> items = favorites.stream().map(f -> {
                FavoriteDTO dto = new FavoriteDTO();
                dto.setId(((Number) f.get("id")).longValue());
                dto.setType(2);
                dto.setPackItemId(((Number) f.get("pack_item_id")).longValue());
                dto.setImageUrl((String) f.get("image_url"));
                dto.setDescription((String) f.get("description"));
                dto.setFavoriteId(((Number) f.get("id")).longValue());
                return dto;
            }).collect(Collectors.toList());

            result.put("items", items);
            result.put("total", total);
            result.put("page", page);
            result.put("pageSize", pageSize);
            result.put("totalPages", (total + pageSize - 1) / pageSize);
        }

        return result;
    }

    @Override
    @Transactional
    public void addFavorite(Integer userId, Integer type, String emojiCode, String emojiName, Long packItemId) {
        UserEmojiFavorite favorite = new UserEmojiFavorite();
        favorite.setUserId(userId);
        favorite.setFavoriteType(type);

        if (type == 1) {
            if (emojiCode == null || emojiCode.isEmpty()) {
                throw new BusinessException("Emoji代码不能为空");
            }
            favorite.setEmojiCode(emojiCode);
            favorite.setEmojiName(emojiName);
            // 检查是否已收藏
            int count = emojiMapper.checkEmojiFavorite(userId, emojiName);
            if (count > 0) {
                throw new BusinessException("已经收藏过了");
            }
        } else {
            if (packItemId == null) {
                throw new BusinessException("表情包项ID不能为空");
            }
            favorite.setPackItemId(packItemId);
            int count = emojiMapper.checkPackItemFavorite(userId, packItemId);
            if (count > 0) {
                throw new BusinessException("已经收藏过了");
            }
        }

        emojiMapper.insertFavorite(favorite);
    }

    @Override
    @Transactional
    public void removeFavorite(Integer userId, Long itemId) {
        emojiMapper.deleteFavorite(userId, itemId);
    }

    @Override
    public void removeFavoriteByEmoji(Integer userId, Long emojiId) {
        emojiMapper.deleteFavoriteByEmoji(userId, emojiId);
    }

    @Override
    public Map<String, Object> getRecentEmojis(Integer limit) {
        Integer userId = getCurrentUserId();
        Map<String, Object> result = new HashMap<>();

        // 获取最近使用的Emoji
        List<UserRecentEmoji> recentEmojis = emojiMapper.selectRecentEmojis(userId, limit);
        List<RecentEmojiDTO> emojiItems = recentEmojis.stream().map(r -> {
            RecentEmojiDTO dto = new RecentEmojiDTO();
            dto.setId(r.getId());
            dto.setType(1);
            dto.setEmojiCode(r.getEmojiCode());
            dto.setEmojiName(r.getEmojiName());
            dto.setUseCount(r.getUseCount());
            dto.setLastUseTime(r.getLastUseTime() != null ? r.getLastUseTime().toString() : null);
            return dto;
        }).collect(Collectors.toList());

        // 获取最近使用的表情包
        List<RecentEmojiDTO> packItems = emojiMapper.selectRecentPackItems(userId, limit);

        result.put("emojis", emojiItems);
        result.put("packs", packItems);
        return result;
    }

    @Override
    @Transactional
    public void recordUsage(Integer userId, Integer type, String emojiCode, String emojiName, Long packItemId) {
        if (type == 1) { // 单个Emoji
            // 先尝试更新
            int updated = emojiMapper.updateCountByEmojiName(userId, emojiName);

            // 如果没有更新到记录，说明是第一次使用，插入新记录
            if (updated == 0) {
                UserRecentEmoji recent = new UserRecentEmoji();
                recent.setUserId(userId);
                recent.setEmojiCode(emojiCode);
                recent.setEmojiName(emojiName);
                recent.setUseType(type);
                recent.setUseCount(1);
                // packItemId 设置为 null
                emojiMapper.insert(recent);
            }
        } else { // 表情包项
            // 先尝试更新
            int updated = emojiMapper.updateCountByPackItemId(userId, packItemId);

            // 如果没有更新到记录，插入新记录
            if (updated == 0) {
                UserRecentEmoji recent = new UserRecentEmoji();
                recent.setUserId(userId);
                recent.setPackItemId(packItemId);
                recent.setUseType(type);
                recent.setUseCount(1);
                // emojiCode 设置为 null
                emojiMapper.insert(recent);
            }
        }
    }

    @Override
    @Transactional
    public void clearRecent(Integer userId, Integer type) {
        emojiMapper.clearRecent(userId, type);
    }

    // 获取当前用户ID
    private Integer getCurrentUserId() {
        Map<String, Object> claims = ThreadLocalUtil.get();
        return (Integer) claims.get("id");
    }
}