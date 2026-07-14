package com.flowora.hr.modules.employee.crypto;

public final class SensitiveMasker {
    private SensitiveMasker() {}
    public static String phone(String value) { return value == null || value.length() < 7 ? null : value.substring(0, 3) + "****" + value.substring(value.length() - 4); }
    public static String idCard(String value) { return value == null || value.length() < 8 ? null : value.substring(0, 4) + "**********" + value.substring(value.length() - 4); }
    public static String bankCard(String value) { return value == null || value.length() < 4 ? null : "****" + value.substring(value.length() - 4); }
}
