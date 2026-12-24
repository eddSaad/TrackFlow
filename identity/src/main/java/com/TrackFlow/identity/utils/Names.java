package com.TrackFlow.identity.utils;

import java.text.Normalizer;
import java.util.Locale;

public final class Names {

    private Names() {
    }

    /** Compares two names without capitals, accents and extra spaces. */
    public static boolean areSame(String first, String second) {
        return simplify(first).equals(simplify(second));
    }

    private static String simplify(String name) {
        return Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .strip()
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);
    }
}
