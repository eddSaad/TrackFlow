package com.TrackFlow.notification.emails;

import com.TrackFlow.notification.dtos.clients.ShipmentEmailData;
import com.TrackFlow.notification.dtos.clients.ShipmentEmailData.Agency;
import com.TrackFlow.notification.emails.EmailSection.Line;
import com.TrackFlow.notification.entities.DeliveryMode;
import com.TrackFlow.notification.entities.ReturnReason;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.stream.Stream;

/** What an email says about a shipment, in the language of its wording. */
@RequiredArgsConstructor
class EmailContent {

    private final EmailType type;
    private final ShipmentEmailData shipment;
    private final Wording wording;

    List<String> paragraphs() {
        return switch (type) {
            case IN_TRANSIT -> texts("text", isHome() ? "home" : "agency");
            case OUT_FOR_DELIVERY -> texts("text", "nothing-to-pay");
            case RETURNING -> texts(isRefused() ? "refused" : "not-collected", "text");
            case CANCELED -> shipment.atOriginAgency() ? texts("text") : texts("at-warehouse", "text");
            case READY_TO_COLLECT, DELIVERED, RETURNED -> texts("text");
        };
    }

    List<Line> lines() {
        Line number = line("tracking-number", shipment.trackingNumber());
        return Stream.concat(Stream.of(number), ownLines()).toList();
    }

    private Stream<Line> ownLines() {
        return switch (type) {
            case IN_TRANSIT -> Stream.of(
                    sender(),
                    line("from", wording.city(shipment.origin())),
                    line("to", wording.city(shipment.destination())),
                    line("expected-date", wording.date(shipment.expectedDeliveryDate())),
                    line("delivery", isHome()
                            ? wording.text("delivery.home")
                            : wording.text("delivery.agency", shipment.destination().agencyName())));
            case OUT_FOR_DELIVERY -> Stream.of(sender());
            case READY_TO_COLLECT -> Stream.concat(
                    Stream.concat(Stream.of(sender()), fullAgency(shipment.destination())),
                    Stream.of(line("last-day", wording.date(shipment.lastDayToCollect()))));
            case DELIVERED -> Stream.of(
                    line("recipient", shipment.recipient().name()),
                    line("delivered-at", wording.dateTime(shipment.statusChangedAt())),
                    line("city", wording.city(shipment.destination())));
            case RETURNING -> Stream.concat(agency(shipment.origin()), Stream.of(settlement("return-fee")));
            case RETURNED -> Stream.concat(fullAgency(shipment.origin()), Stream.of(settlement("return-fee")));
            case CANCELED -> Stream.concat(agency(shipment.origin()), Stream.of(settlement("refund")));
        };
    }

    private Line sender() {
        return line("sender", shipment.sender().name());
    }

    private Stream<Line> agency(Agency agency) {
        return Stream.of(line("agency", agency.agencyName()), line("city", wording.city(agency)));
    }

    private Stream<Line> fullAgency(Agency agency) {
        return Stream.concat(agency(agency),
                Stream.of(line("address", agency.address()), line("phone", agency.phone())));
    }

    private Line settlement(String label) {
        return line(label, wording.amount(shipment.settlement().amount()));
    }

    private Line line(String label, String value) {
        return new Line(wording.text("label." + label), value);
    }

    private List<String> texts(String... names) {
        return Stream.of(names).map(name -> wording.text(type.key(name))).toList();
    }

    private boolean isHome() {
        return shipment.deliveryMode() == DeliveryMode.HOME;
    }

    private boolean isRefused() {
        return shipment.returnReason() == ReturnReason.REFUSED;
    }
}
