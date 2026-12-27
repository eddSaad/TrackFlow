package com.TrackFlow.notification.emails;

import com.TrackFlow.notification.configuration.ShipmentEmailProperties;
import com.TrackFlow.notification.dtos.clients.ShipmentEmailData;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Writes an email about a shipment: French first, then Arabic. */
@Component
public class ShipmentEmailWriter {

    private static final String TEMPLATE = "shipment-email";

    private final MessageSource messages;
    private final ITemplateEngine templateEngine;
    private final ShipmentEmailProperties properties;
    private final String frontUrl;

    public ShipmentEmailWriter(MessageSource messages, ITemplateEngine templateEngine,
                               ShipmentEmailProperties properties, @Value("${front.url}") String frontUrl) {
        this.messages = messages;
        this.templateEngine = templateEngine;
        this.properties = properties;
        this.frontUrl = frontUrl;
    }

    public Email write(EmailType type, ShipmentEmailData shipment) {
        List<EmailSection> sections = Stream.of(EmailLanguage.values())
                .map(language -> section(type, shipment, language))
                .toList();
        // Only the titles: a subject must not contain a name
        String subject = sections.stream().map(EmailSection::title).collect(Collectors.joining(" | "));
        String url = frontUrl + type.path() + shipment.trackingNumber();
        String html = templateEngine.process(TEMPLATE, new Context(EmailLanguage.FRENCH.getLocale(),
                Map.of("subject", subject, "sections", sections, "url", url)));
        return new Email(subject, PlainText.of(sections, url), html);
    }

    private EmailSection section(EmailType type, ShipmentEmailData shipment, EmailLanguage language) {
        Wording wording = new Wording(messages, language, properties.timeZone());
        EmailContent content = new EmailContent(type, shipment, wording);
        return new EmailSection(
                language,
                wording.text(type.key("title")),
                wording.text("greeting"),
                content.paragraphs(),
                content.lines(),
                wording.text(type.buttonKey()),
                wording.text("notice"));
    }
}
