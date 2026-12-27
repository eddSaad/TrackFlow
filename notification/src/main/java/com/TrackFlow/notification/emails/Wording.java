package com.TrackFlow.notification.emails;

import com.TrackFlow.notification.dtos.clients.ShipmentEmailData.Agency;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** Texts, dates, amounts and cities in one language. */
@RequiredArgsConstructor
class Wording {

    private final MessageSource messages;
    private final EmailLanguage language;
    private final ZoneId timeZone;

    String text(String key, Object... values) {
        return messages.getMessage(key, values, language.getLocale());
    }

    String date(LocalDate date) {
        return DateTimeFormatter.ofPattern("d MMMM yyyy", language.getLocale()).format(date);
    }

    String dateTime(Instant instant) {
        var moment = instant.atZone(timeZone);
        return text("date-time", date(moment.toLocalDate()), DateTimeFormatter.ofPattern("HH:mm").format(moment));
    }

    /** The decimals only when there are some. */
    String amount(BigDecimal amount) {
        BigDecimal shown = amount.stripTrailingZeros();
        String number = shown.setScale(shown.scale() > 0 ? 2 : 0).toPlainString().replace('.', ',');
        return text("amount", number);
    }

    String city(Agency agency) {
        return switch (language) {
            case FRENCH -> agency.cityNameFr();
            case ARABIC -> agency.cityNameAr();
        };
    }
}
