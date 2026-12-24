package com.TrackFlow.identity.utils;

import java.util.Locale;

/** Customers are found by ID number, so every ID number is written in one single way. */
public final class IdNumbers {

    private IdNumbers() {
    }

    /** Trimmed and in capitals. */
    public static String normalize(String idNumber) {
        return idNumber == null ? null : idNumber.trim().toUpperCase(Locale.ROOT);
    }
}
