package com.TrackFlow.shipment;

import com.TrackFlow.shipment.entities.Price;
import com.TrackFlow.shipment.entities.enums.DeliveryMode;
import com.TrackFlow.shipment.pricing.PriceCalculator;
import com.TrackFlow.shipment.pricing.PricingProperties;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class PriceCalculatorTest {

    private final PriceCalculator calculator = new PriceCalculator(new PricingProperties(
            new BigDecimal("25"), new BigDecimal("5"), new BigDecimal("3"), new BigDecimal("10"), 300, new BigDecimal("20"),
            new BigDecimal("20"), new BigDecimal("20")));

    @ParameterizedTest(name = "{0} km, {1} kg, {2} = {6} MAD")
    @CsvSource({
            // km, kg, mode, distance, extra weight, home delivery, total
            "285, 12, HOME, 10, 21, 20, 76",
            "285, 5, AGENCY, 10, 0, 0, 35",
            "285, 5.5, AGENCY, 10, 3, 0, 38",
            "285, 6.01, AGENCY, 10, 6, 0, 41",
            "0, 0.01, AGENCY, 0, 0, 0, 25",
            "300, 5, AGENCY, 10, 0, 0, 35",
            "301, 5, AGENCY, 20, 0, 0, 45",
            "1535, 5, AGENCY, 60, 0, 0, 85"
    })
    void price_isTheSumOfItsParts(int km, BigDecimal kg, DeliveryMode mode, BigDecimal distance,
                                  BigDecimal extraWeight, BigDecimal homeDelivery, BigDecimal total) {
        Price price = calculator.calculate(km, kg, mode, false);

        assertThat(price.base()).isEqualByComparingTo("25");
        assertThat(price.distance()).isEqualByComparingTo(distance);
        assertThat(price.extraWeight()).isEqualByComparingTo(extraWeight);
        assertThat(price.homeDelivery()).isEqualByComparingTo(homeDelivery);
        assertThat(price.homeCollection()).isEqualByComparingTo("0");
        assertThat(price.total()).isEqualByComparingTo(total);
    }

    @ParameterizedTest(name = "delivery {0}, collected at home {1}: {4} MAD")
    @CsvSource({
            "AGENCY, false, 0, 0, 56",
            "HOME, false, 20, 0, 76",
            "AGENCY, true, 0, 20, 76",
            "HOME, true, 20, 20, 96"
    })
    void homeDeliveryAndHomeCollection_areTwoAmounts(DeliveryMode mode, boolean collectedAtHome, BigDecimal homeDelivery,
                                                     BigDecimal homeCollection, BigDecimal total) {
        Price price = calculator.calculate(285, new BigDecimal("12"), mode, collectedAtHome);

        assertThat(price.homeDelivery()).isEqualByComparingTo(homeDelivery);
        assertThat(price.homeCollection()).isEqualByComparingTo(homeCollection);
        assertThat(price.total()).isEqualByComparingTo(total);
    }
}
