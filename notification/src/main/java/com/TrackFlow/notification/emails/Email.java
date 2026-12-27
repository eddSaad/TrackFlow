package com.TrackFlow.notification.emails;

/** The same content twice: some programs only show the plain text. */
public record Email(String subject, String text, String html) {
}
