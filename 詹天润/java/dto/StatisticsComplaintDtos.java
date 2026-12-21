package com.hotel.statisticscomplaint.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class StatisticsComplaintDtos {

    private StatisticsComplaintDtos() {
    }

    public record ComplaintRequest(
            @NotNull Long customerId,
            Long checkInId,
            Long roomId,
            @NotBlank @Size(max = 1000) String content) {
    }

    public record HandleRequest(
            @NotNull Long handlerId,
            @NotBlank String status,
            @Size(max = 1000) String result) {
    }
}
