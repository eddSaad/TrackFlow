package com.TrackFlow.identity.utils;

import java.util.Locale;

/** Accounts are found by email, so every email is written in one single way. */
public final class Emails {

    private Emails() {
    }

    /** Trimmed and in lower case, or null when there is no email. */
    public static String normalize(String email) {
        return email == null || email.isBlank() ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
