package com.funagent.core.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * UUID 生成工具，与 JS 实现（基于 js-md5、js-sha1 的 hashToUuid）行为一致。
 * 用于根据字符串生成确定性 UUID（如 UUID v5：SHA1 后取前 16 字节再格式化为 UUID）。
 */
public final class UuidHashUtil {

    private static final char[] HEX_DIGITS = "0123456789abcdef".toCharArray();
    private static final int UUID_LENGTH = 36;
    private static final Pattern UUID_REGEXP = Pattern.compile(
            "^[0-9a-f]{8}-[0-9a-f]{4}-[0-5][0-9a-f]{3}-[089ab][0-9a-f]{3}-[0-9a-f]{12}$",
            Pattern.CASE_INSENSITIVE);

    private static final Map<String, Integer> HEX_TO_BYTE_MAP = new HashMap<>();

    static {
        for (int i = 0; i < 256; i++) {
            String hex = Integer.toHexString(i);
            HEX_TO_BYTE_MAP.put(hex.length() == 1 ? "0" + hex : hex, i);
        }
    }

    private UuidHashUtil() {}

    /**
     * 无符号字节转两位十六进制字符串
     */
    public static String uint8ToHex(int ubyte) {
        int b = ubyte & 0xFF;
        int first = b >> 4;
        int second = b - (first << 4);
        return String.valueOf(HEX_DIGITS[first]) + HEX_DIGITS[second];
    }

    /**
     * 字节数组转十六进制字符串
     */
    public static String uint8ArrayToHex(byte[] buf) {
        if (buf == null) {
            return "";
        }
        StringBuilder out = new StringBuilder(buf.length * 2);
        for (byte b : buf) {
            out.append(uint8ToHex(b));
        }
        return out.toString();
    }

    /**
     * 字符串转 UTF-8 字节数组（与 JS 中 unescape(encodeURIComponent(str)) 等价）
     */
    public static byte[] stringToCharBuffer(String str) {
        if (str == null) {
            return new byte[0];
        }
        return str.getBytes(StandardCharsets.UTF_8);
    }

    /**
     * 计算 MD5，返回 16 字节
     */
    public static byte[] md5Hash(byte[] buf) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            return md.digest(buf);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("MD5 not available", e);
        }
    }

    /**
     * 计算 SHA-1，返回 20 字节
     */
    public static byte[] sha1Hash(byte[] buf) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            return md.digest(buf);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-1 not available", e);
        }
    }

    /**
     * 拼接两个字节数组
     */
    public static byte[] concatBuffers(byte[] buf1, byte[] buf2) {
        if (buf1 == null) buf1 = new byte[0];
        if (buf2 == null) buf2 = new byte[0];
        byte[] out = new byte[buf1.length + buf2.length];
        System.arraycopy(buf1, 0, out, 0, buf1.length);
        System.arraycopy(buf2, 0, out, buf1.length, buf2.length);
        return out;
    }

    /**
     * 校验是否为合法 UUID 字符串
     */
    public static boolean validateUuid(String uuid) {
        return uuid != null && uuid.length() == UUID_LENGTH && UUID_REGEXP.matcher(uuid).matches();
    }

    /**
     * 将 UUID 字符串解析为 16 字节（去掉连字符，按十六进制解析）
     */
    public static byte[] parseUuid(String uuid) {
        if (!validateUuid(uuid)) {
            throw new IllegalArgumentException("Invalid UUID: " + uuid);
        }
        byte[] buf = new byte[16];
        int strIndex = 0;
        int bufIndex = 0;
        while (strIndex < uuid.length()) {
            if (uuid.charAt(strIndex) == '-') {
                strIndex++;
                continue;
            }
            String oct = (uuid.substring(strIndex, strIndex + 2)).toLowerCase();
            buf[bufIndex] = HEX_TO_BYTE_MAP.get(oct).byteValue();
            bufIndex++;
            strIndex += 2;
        }
        return buf;
    }

    /**
     * 将 16 字节 hash 转为 UUID 字符串（版本 3 或 5）
     *
     * @param hashBuffer 至少 16 字节的 hash（若为 SHA1 的 20 字节则取前 16 字节）
     * @param version    3 或 5
     * @return 标准 UUID 字符串
     */
    public static String hashToUuid(byte[] hashBuffer, int version) {
        if (hashBuffer == null || hashBuffer.length < 16) {
            throw new IllegalArgumentException("hashBuffer must have at least 16 bytes");
        }
        return uint8ArrayToHex(copyOf(hashBuffer, 4)) + "-"
                + uint8ArrayToHex(copyOf(hashBuffer, 4, 6)) + "-"
                + uint8ToHex((hashBuffer[6] & 0x0F) | (version * 0x10))
                + uint8ToHex(hashBuffer[7]) + "-"
                + uint8ToHex((hashBuffer[8] & 0x3F) | 0x80)
                + uint8ToHex(hashBuffer[9]) + "-"
                + uint8ArrayToHex(copyOf(hashBuffer, 10, 16));
    }

    private static byte[] copyOf(byte[] src, int to) {
        return copyOf(src, 0, to);
    }

    private static byte[] copyOf(byte[] src, int from, int to) {
        byte[] out = new byte[to - from];
        System.arraycopy(src, from, out, 0, out.length);
        return out;
    }

    /**
     * 使用 SHA-1 从字符串生成 UUID v5（与 JS 实现一致）
     * "Hello world!" -> d3486ae9-136e-5856-bc42-212385ea7970
     * "1760720386195983" -> d2376ba0-6f39-5b7c-8f9a-06f5c0d6680c
     */
    public static String uuidV5FromString(String input) {
        if (input == null) {
            input = "";
        }
        byte[] buf = stringToCharBuffer(input);
        byte[] hash = sha1Hash(buf);
        return hashToUuid(hash, 5);
    }

    /**
     * 使用 MD5 从字符串生成 UUID v3
     */
    public static String uuidV3FromString(String input) {
        if (input == null) {
            input = "";
        }
        byte[] buf = stringToCharBuffer(input);
        byte[] hash = md5Hash(buf);
        return hashToUuid(hash, 3);
    }
}
