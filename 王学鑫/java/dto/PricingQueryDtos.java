package com.hotel.pricingquery.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class PricingQueryDtos {

    private PricingQueryDtos() {
    }

    public record PriceRuleRequest(
            @NotNull Long roomTypeId,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate,
            String memberLevel,
            @NotNull @DecimalMin("0") BigDecimal nightlyPrice,
            Integer priority) {
    }
}
