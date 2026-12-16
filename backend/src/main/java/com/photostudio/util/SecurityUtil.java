package com.photostudio.util;

import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

/** 输入清洗与敏感信息脱敏（PRD 9.3） */
public final class SecurityUtil {

    private static final Pattern HTML_TAG = Pattern.compile("<[^>]*>");
    private static final Pattern PWD_CHARS = Pattern.compile("[A-Za-z0-9]");

    private SecurityUtil() {
    }

    /** 过滤 HTML 标签，前端一律用插值渲染，不使用 v-html */
    public static String clean(String input) {
        if (input == null) {
            return null;
        }
        String s = HTML_TAG.matcher(input).replaceAll("");
        s = s.replace("javascript:", "").replace("Javascript:", "").replace("JAVASCRIPT:", "");
        return s.trim();
    }

    /** 客户名脱敏：姓氏 + ** */
    public static String maskName(String name) {
        if (name == null || name.isEmpty()) {
            return "";
        }
        return name.charAt(0) + "**";
    }

    /** 手机号脱敏：138****0000 */
    public static String maskPhone(String phone) {
        if (phone == null || phone.length() != 11) {
            return "";
        }
        return phone.substring(0, 3) + "****" + phone.substring(7);
    }

    public static String randomDigits(int len) {
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append(ThreadLocalRandom.current().nextInt(10));
        }
        return sb.toString();
    }

    /** 随机 8 位临时密码，保证同时含字母和数字（PRD BR-USR-05） */
    public static String randomTempPassword() {
        String letters = "abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ";
        StringBuilder sb = new StringBuilder(8);
        sb.append(letters.charAt(ThreadLocalRandom.current().nextInt(letters.length())));
        sb.append(ThreadLocalRandom.current().nextInt(10));
        for (int i = 0; i < 6; i++) {
            if (ThreadLocalRandom.current().nextBoolean()) {
                sb.append(letters.charAt(ThreadLocalRandom.current().nextInt(letters.length())));
            } else {
                sb.append(ThreadLocalRandom.current().nextInt(10));
            }
        }
        char[] chars = sb.toString().toCharArray();
        for (int i = chars.length - 1; i > 0; i--) {
            int j = ThreadLocalRandom.current().nextInt(i + 1);
            char t = chars[i];
            chars[i] = chars[j];
            chars[j] = t;
        }
        return new String(chars);
    }

    static {
        // 仅为让 PWD_CHARS 参与编译期检查，避免被误删
        assert PWD_CHARS != null;
    }
}
