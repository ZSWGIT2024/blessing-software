package com.itheima.utils;

import net.sourceforge.pinyin4j.PinyinHelper;
import net.sourceforge.pinyin4j.format.HanyuPinyinCaseType;
import net.sourceforge.pinyin4j.format.HanyuPinyinOutputFormat;
import net.sourceforge.pinyin4j.format.HanyuPinyinToneType;
import net.sourceforge.pinyin4j.format.exception.BadHanyuPinyinOutputFormatCombination;

/**
 * 拼音工具类 — 提取字符串首字母（中文自动转拼音首字母）
 */
public class PinyinUtil {

    private static final HanyuPinyinOutputFormat FORMAT = new HanyuPinyinOutputFormat();

    static {
        FORMAT.setCaseType(HanyuPinyinCaseType.LOWERCASE);
        FORMAT.setToneType(HanyuPinyinToneType.WITHOUT_TONE);
    }

    /**
     * 获取字符串的首字母（A-Z）
     * 中文 → 转拼音取首字母  英文 → 直接取首字母  数字/符号 → "#"
     */
    public static String getFirstLetter(String str) {
        if (str == null || str.trim().isEmpty()) return "#";
        char first = str.trim().charAt(0);

        // 英文字母直接返回大写
        if ((first >= 'A' && first <= 'Z') || (first >= 'a' && first <= 'z')) {
            return String.valueOf(first).toUpperCase();
        }

        // 数字
        if (first >= '0' && first <= '9') {
            return String.valueOf(first);
        }

        // 中文字符转拼音
        if (Character.toString(first).matches("[\\u4e00-\\u9fa5]")) {
            try {
                String[] pinyin = PinyinHelper.toHanyuPinyinStringArray(first, FORMAT);
                if (pinyin != null && pinyin.length > 0 && pinyin[0].length() > 0) {
                    return pinyin[0].substring(0, 1).toUpperCase();
                }
            } catch (BadHanyuPinyinOutputFormatCombination ignored) {
            }
        }

        // 日文假名/韩文等其他字符
        return "#";
    }
}
