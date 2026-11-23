package com.template.spring_service_template.infrastructureShared.cache.key;

import java.lang.reflect.Array;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collection;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

public final class CacheKey {

    private CacheKey() {
    }

    public static String of(Object... values) {

        StringBuilder canonical = new StringBuilder();

        if (values == null || values.length == 0) {
            canonical.append("NO_ARGS");
        } else {
            for (Object value : values) {
                appendValue(canonical, value);
            }
        }

        return "v1:" + sha256(canonical.toString());
    }

    private static void appendValue(
            StringBuilder builder,
            Object value
    ) {

        if (value == null) {
            builder.append("NULL;");
            return;
        }

        if (value instanceof String
                || value instanceof Number
                || value instanceof Boolean
                || value instanceof Character
                || value instanceof UUID
                || value instanceof Enum<?>
                || value instanceof java.time.temporal.TemporalAccessor) {

            String encoded =
                    value.getClass().getName() + ":" + value;

            builder.append(encoded.length())
                    .append(":")
                    .append(encoded);

            return;
        }

        if (value instanceof Collection<?> collection) {

            builder.append("COLLECTION[");

            for (Object item : collection) {
                appendValue(builder, item);
            }

            builder.append("];");
            return;
        }

        if (value instanceof Map<?, ?> map) {

            builder.append("MAP[");

            map.entrySet().stream()
                    .sorted((a, b) ->
                            String.valueOf(a.getKey())
                                    .compareTo(String.valueOf(b.getKey())))
                    .forEach(entry -> {
                        appendValue(builder, entry.getKey());
                        appendValue(builder, entry.getValue());
                    });

            builder.append("];");
            return;
        }

        if (value.getClass().isArray()) {

            builder.append("ARRAY[");

            int length = Array.getLength(value);

            for (int i = 0; i < length; i++) {
                appendValue(builder, Array.get(value, i));
            }

            builder.append("];");
            return;
        }

        throw new IllegalArgumentException(
                "Unsupported cache key type: "
                        + value.getClass().getName()
                        + ". Use stable scalar identifiers or supported collections."
        );
    }

    private static String sha256(String input) {

        try {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    input.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException(
                    "SHA-256 algorithm is unavailable",
                    exception
            );
        }
    }
}