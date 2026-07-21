package com.flowora.hr.common.validation;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.Locale;
import java.util.regex.Pattern;

/** 中国大陆18位居民身份证号码的格式、出生日期和校验码校验。 */
public final class ResidentIdentityCard {
    private static final Pattern FORMAT = Pattern.compile("^[1-9]\\d{16}[0-9Xx]$");
    private static final int[] WEIGHTS = {7, 9, 10, 5, 8, 4, 2, 1, 6, 3, 7, 9, 10, 5, 8, 4, 2};
    private static final char[] CHECK_CODES = "10X98765432".toCharArray();

    private ResidentIdentityCard() {}

    public static boolean isValid(String value) {
        if (value == null || !FORMAT.matcher(value).matches()) return false;
        try {
            LocalDate.of(Integer.parseInt(value.substring(6, 10)), Integer.parseInt(value.substring(10, 12)), Integer.parseInt(value.substring(12, 14)));
        } catch (DateTimeException exception) {
            return false;
        }
        int sum = 0;
        for (int index = 0; index < WEIGHTS.length; index++) sum += (value.charAt(index) - '0') * WEIGHTS[index];
        return CHECK_CODES[sum % 11] == Character.toUpperCase(value.charAt(17));
    }

    public static String normalize(String value) {
        if (!isValid(value)) throw new IllegalArgumentException("身份证号必须为有效的18位居民身份证号");
        return value.toUpperCase(Locale.ROOT);
    }
}
