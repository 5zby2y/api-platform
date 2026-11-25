package com.zby.api.user.utils;

import java.util.UUID;

public final class KeyUtils {

    private KeyUtils() {
    }

    public static String generateAccessKey() {

        return "ak_" +
                UUID.randomUUID()
                        .toString()
                        .replace("-", "");
    }

    public static String generateSecretKey() {

        return "sk_" +
                UUID.randomUUID()
                        .toString()
                        .replace("-", "");
    }
}