package com.devinhy.Buyad_Platform.auth.dto.campaign;

import com.devinhy.Buyad_Platform.model.CampaignStatus;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class CampaignCreateRequest {
    @NotBlank(message = "Campaign name is required")
    @Size(max = 150)
    private String campaignName;

    @Size(max = 1000)
    private String description;
    @NotNull(message = "Budget must be greater than zero")
    private BigDecimal budget;
//    @NotNull(message = "Status must be selected.")
//    private CampaignStatus campaignStatus;
    @NotNull(message = "Start date is required")
    @FutureOrPresent(message = "Start date cannot be in the past")
    private LocalDate startDate;
    @NotNull(message = "End date is required")
    private LocalDate endDate;
}
