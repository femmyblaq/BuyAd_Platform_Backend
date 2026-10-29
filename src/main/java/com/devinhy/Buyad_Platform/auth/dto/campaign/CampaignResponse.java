package com.devinhy.Buyad_Platform.auth.dto.campaign;

import com.devinhy.Buyad_Platform.model.Campaign;
import com.devinhy.Buyad_Platform.model.CampaignStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CampaignResponse {

    private Long id;
    private String CampaignName;
    private String CampaignDescription;
    private BigDecimal budget;
    private LocalDate startDate;
    private LocalDate endDate;
    private CampaignStatus campaignStatus;
    private Long dspId;
//    private LocalDateTime createdAt;
//    private LocalDateTime updatedAt;

    public static CampaignResponse fromEntity(Campaign campaign){
        return new CampaignResponse(
                campaign.getId(),
                campaign.getCampaignName(),
                campaign.getCampaignDescription(),
                campaign.getBudget(),
                campaign.getStartDate(),
                campaign.getEndDate(),
                campaign.getCampaignStatus(),
                campaign.getDsp().getId()
        );
    }
}
