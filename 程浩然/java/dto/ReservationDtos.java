package com.hotel.reservation.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDateTime;

public final class ReservationDtos {

    private ReservationDtos() {
    }

    public record CreateRequest(
            @NotNull Long customerId,
            @NotNull Long roomTypeId,
            @NotNull @Positive Integer roomCount,
            @NotNull LocalDateTime plannedCheckIn,
            @NotNull LocalDateTime plannedCheckOut) {
    }
}
