package com.hotel.frontdesk.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class FrontDeskDtos {

    private FrontDeskDtos() {
    }

    public record CheckInRequest(
            @NotNull Long customerId,
            Long reservationId,
            @NotEmpty List<Long> roomIds,
            List<Long> guestCustomerIds,
            @NotNull LocalDateTime expectedCheckOut) {
    }

    public record PaymentRequest(
            @NotBlank String paymentType,
            @NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal amount,
            @NotBlank String payMethod) {
    }

    public record ConsumptionRequest(
            @NotNull Long goodsId,
            @NotNull @Positive Integer quantity) {
    }

    public record ChangeRoomRequest(
            @NotNull Long fromRoomId,
            @NotNull Long toRoomId) {
    }

    public record ExtendRequest(@NotNull LocalDateTime expectedCheckOut) {
    }

    public record CheckoutRequest(@NotBlank String payMethod) {
    }
}
