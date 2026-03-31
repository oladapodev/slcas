package utils;

import java.util.Locale;
import java.util.UUID;

public final class IDGenerator {
    private IDGenerator() {
    }

    public static String next(String prefix) {
        String cleanPrefix = prefix == null ? "ID" : prefix.trim().toUpperCase(Locale.ROOT);
        String token = UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        return cleanPrefix + "-" + token;
    }
}
