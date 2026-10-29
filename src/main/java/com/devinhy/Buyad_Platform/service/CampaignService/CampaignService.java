package com.devinhy.Buyad_Platform.service.CampaignService;

import com.devinhy.Buyad_Platform.repository.campaign.CampaignRepository;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class CampaignService {
   private final CampaignRepository campaignRepository;
   public CampaignService(CampaignRepository campaignRepository) {
       this.campaignRepository = campaignRepository;
   }

}
