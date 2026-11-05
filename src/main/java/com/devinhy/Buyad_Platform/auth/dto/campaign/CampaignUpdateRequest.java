package com.devinhy.Buyad_Platform.auth.dto.campaign;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class CampaignUpdateRequest {
    @NotBlank(message = "Campaign name is required")
    private String campaignName;
    @Size(max = 1000)
    private String description;
    @NotNull(message = "Budget must be greater than zero")
    @DecimalMin(value ="0.01")
    private BigDecimal budget;
    @NotNull(message = "Start date is required")
    @FutureOrPresent(message = "Start date cannot be in the past")
    private LocalDate startDate;
    @NotNull(message = "End date is required")
    private LocalDate endDate;
}
