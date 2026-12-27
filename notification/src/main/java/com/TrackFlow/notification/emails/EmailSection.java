package com.TrackFlow.notification.emails;

import java.util.List;

/** The content of an email in one language. */
public record EmailSection(
        EmailLanguage language,
        String title,
        String greeting,
        List<String> paragraphs,
        List<Line> lines,
        String button,
        String notice
) {

    public record Line(String label, String value) {
    }
}
