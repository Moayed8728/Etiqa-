package com.etiqa.emoney.common;

import java.util.Locale;
import java.util.UUID;

public final class References {
    private References() {
    }

    public static String next(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT);
    }
}
