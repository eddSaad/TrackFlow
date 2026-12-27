package com.TrackFlow.notification.emails;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** The version of an email without HTML. */
final class PlainText {

    private static final String BLANK_LINE = "\n\n";
    private static final String BETWEEN_LANGUAGES = BLANK_LINE + "----------" + BLANK_LINE;

    private PlainText() {
    }

    static String of(List<EmailSection> sections, String url) {
        return sections.stream()
                .map(section -> write(section, url))
                .collect(Collectors.joining(BETWEEN_LANGUAGES, "", "\n"));
    }

    private static String write(EmailSection section, String url) {
        String lines = section.lines().stream()
                .map(line -> line.label() + " : " + line.value())
                .collect(Collectors.joining("\n"));
        Stream<String> blocks = Stream.of(
                Stream.of(section.title(), section.greeting()),
                section.paragraphs().stream(),
                Stream.of(lines, section.button() + " : " + url, section.notice())).flatMap(block -> block);
        return blocks.collect(Collectors.joining(BLANK_LINE));
    }
}
