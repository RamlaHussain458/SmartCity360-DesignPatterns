package com.urbantech.smartcity360.common;

/// Converts between database ids and the readable references used in the API (for example "C-12")
public final class Refs {

    private Refs() {
    }

    public static String format(String prefix, long id) {
        return prefix + "-" + id;
    }

    public static long parse(String prefix, String ref) {
        if (ref != null && ref.startsWith(prefix + "-")) {
            try {
                return Long.parseLong(ref.substring(prefix.length() + 1));
            } catch (NumberFormatException ignored) {
                throw new NotFoundException("Not found: " + ref);
            }
        }
        throw new NotFoundException("Not found: " + ref);
    }
}
