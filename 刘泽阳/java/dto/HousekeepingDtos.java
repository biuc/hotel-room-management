package com.hotel.housekeeping.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public final class HousekeepingDtos {

    private HousekeepingDtos() {
    }

    public record CreateRequest(@NotNull Long roomId, @NotBlank String taskType, Long assigneeId) {
    }

    public record AssignRequest(@NotNull Long assigneeId) {
    }
}
