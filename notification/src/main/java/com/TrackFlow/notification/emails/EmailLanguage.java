package com.TrackFlow.notification.emails;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Locale;

/** In the order of the emails. */
@Getter
@RequiredArgsConstructor
public enum EmailLanguage {
    FRENCH(Locale.FRENCH, "ltr"),
    /** Of Morocco, for the names of the months. */
    ARABIC(Locale.of("ar", "MA"), "rtl");

    private final Locale locale;
    private final String direction;

    public String getCode() {
        return locale.getLanguage();
    }
}
