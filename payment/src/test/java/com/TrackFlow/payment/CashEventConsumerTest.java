package com.TrackFlow.payment;

import com.TrackFlow.payment.exceptions.InvalidEventException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.math.BigDecimal;
import java.util.UUID;

import static com.TrackFlow.payment.CashEvents.event;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(OutputCaptureExtension.class)
class CashEventConsumerTest extends PaymentIntegrationTest {

    @ParameterizedTest
    @CsvSource({"SHIPMENT_PAID, 76.00", "REFUND, 15.50", "RETURN_FEE, 35.00", "COLLECTED_AT_HOME, 96.00"})
    void eachType_isSaved(String type, BigDecimal amount, CapturedOutput output) {
        UUID eventId = UUID.randomUUID();

        consumer.onShipmentCash(event(eventId, "TF-1", type, amount.toPlainString(), GUELIZ, SARA_ID, "Sara Agent",
                "2026-12-25T10:00:00Z"));

        assertThat(jdbcTemplate.queryForMap("SELECT * FROM cash_movement"))
                .containsEntry("id", eventId)
                .containsEntry("tracking_number", "TF-1")
                .containsEntry("type", type)
                .containsEntry("amount", amount)
                .containsEntry("agency_id", GUELIZ)
                .containsEntry("agent_id", SARA_ID)
                .containsEntry("agent_name", "Sara Agent")
                .containsKey("occurred_at");
        assertThat(output).contains("Cash movement of TF-1: " + type).doesNotContain("Sara Agent");
    }

    @Test
    void duplicate_isIgnored_andTheFirstOneDoesNotChange(CapturedOutput output) {
        UUID eventId = UUID.randomUUID();
        consumer.onShipmentCash(event(eventId, "TF-1", "SHIPMENT_PAID", "76.00"));

        consumer.onShipmentCash(event(eventId, "TF-1", "SHIPMENT_PAID", "99.00"));

        assertThat(jdbcTemplate.queryForList("SELECT amount FROM cash_movement", BigDecimal.class))
                .containsExactly(new BigDecimal("76.00"));
        assertThat(output).contains("Duplicate event ignored: " + eventId);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-76.00", "76.001", "null", "\"cash\""})
    void invalidAmount_isRefused(String amount) {
        assertRefused(event(UUID.randomUUID(), "TF-1", "SHIPMENT_PAID", amount));
    }

    @Test
    void unknownType_isRefused() {
        assertRefused(event(UUID.randomUUID(), "TF-1", "TIP", "76.00"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "eventId", "trackingNumber", "type", "amount", "agencyId", "agentId", "agentName", "occurredAt"})
    void missingField_isRefused(String field) {
        String withoutField = event(UUID.randomUUID(), "TF-1", "REFUND", "76.00")
                .replace("\"" + field + "\"", "\"other\"");

        assertRefused(withoutField);
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "[]", "not json", "{\"agentName\":\"Sara Agent\""})
    void unreadableEvent_isRefused(String json) {
        assertRefused(json);
    }

    private void assertRefused(String json) {
        assertThatThrownBy(() -> consumer.onShipmentCash(json))
                .isInstanceOf(InvalidEventException.class)
                .hasNoCause()
                .hasMessageNotContaining("Sara Agent");
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM cash_movement", Integer.class)).isZero();
    }
}
