package com.devinhy.Buyad_Platform.service.CampaignService;

import com.devinhy.Buyad_Platform.auth.dto.campaign.CampaignCreateRequest;
import com.devinhy.Buyad_Platform.auth.dto.campaign.CampaignResponse;
import com.devinhy.Buyad_Platform.auth.dto.campaign.CampaignUpdateRequest;
import com.devinhy.Buyad_Platform.model.Campaign;
import com.devinhy.Buyad_Platform.model.CampaignStatus;
import com.devinhy.Buyad_Platform.model.Role;
import com.devinhy.Buyad_Platform.model.User;
import com.devinhy.Buyad_Platform.repository.campaign.CampaignRepository;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.List;

@Service
public class CampaignService {
   private final CampaignRepository campaignRepository;
   public CampaignService(CampaignRepository campaignRepository) {
       this.campaignRepository = campaignRepository;
   }
   private final LocalDate now = LocalDate.now();
   @Transactional
    public CampaignResponse createCampaign (CampaignCreateRequest request, User dsp) {
       if (dsp.getRole() != Role.ADVERTISER) {
           throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Only DSP user can upload Campaign");
       }
       if(request.getEndDate().isBefore(request.getStartDate()) && request.getStartDate().isBefore(now)) {
           throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End date should be before start date");
       }
       Campaign campaign = new Campaign();

       campaign.setDsp(dsp);
       campaign.setCampaignDescription(request.getDescription());
       campaign.setStartDate(request.getStartDate());
       campaign.setBudget(request.getBudget());
       campaign.setEndDate(request.getEndDate());

       Campaign savedCampaign = campaignRepository.save(campaign);
       return CampaignResponse.fromEntity(savedCampaign);
    }

    @Transactional(readOnly = true)
    public List<CampaignResponse> getCampaigns(User dsp) {
       return campaignRepository.findByDspId(dsp.getId()).stream()
                                                            .map(CampaignResponse::fromEntity)
                                                                .toList();
    }
    @Transactional(readOnly = true)
    public CampaignResponse getCampaignById(Long campaignId, User dsp) {
       Campaign campaign= campaignRepository.findById(campaignId).orElseThrow(
               () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found"));
       return CampaignResponse.fromEntity(campaign);
    }
    @Transactional
    public CampaignResponse updateCampaign(Long campaignId, CampaignUpdateRequest request, User dsp) {
       Campaign campaign = campaignRepository.findById(campaignId).orElseThrow(
               () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found")
       );
       if(campaign.getCampaignStatus() != CampaignStatus.DRAFT) {
           throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Only draft campaigns can be update.");
       }
       if(request.getEndDate().isBefore(request.getStartDate()) && request.getStartDate().isBefore(now)) {
           throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End date should be before start date");
       }
       campaign.setCampaignName(request.getCampaignName());
       campaign.setBudget(request.getBudget());
       campaign.setEndDate(request.getEndDate());
       campaign.setCampaignDescription(request.getDescription());
       campaign.setStartDate(request.getStartDate());
       campaign.setDsp(dsp);
       Campaign updatedCampaign = campaignRepository.save(campaign);

       return CampaignResponse.fromEntity(updatedCampaign);
    }
    @Transactional
    public void deleteCampaign(Long campaignId, User dsp) {
       Campaign campaign = campaignRepository.findById(campaignId).orElseThrow(
               () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found"));

       if(campaign.getCampaignStatus() != CampaignStatus.DRAFT) {
           throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Only draft campaigns can be delete.");

       }
       campaignRepository.delete(campaign);
    }
    public CampaignResponse submitCampaign(Long campaignId, User dsp) {
       Campaign campaign = campaignRepository.findByIdAndDspId(campaignId, dsp.getId()).orElseThrow(
               ()-> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found"));

       if(campaign.getCampaignStatus() != CampaignStatus.DRAFT) {
           throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Only draft campaigns can be submitted.");
       }
       if(campaign.getEndDate().isBefore(campaign.getStartDate())) {
           throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Campaign end date has already passed");
       }
//       if(campaign.getBudget().compareTo(campaign.))
        campaign.setCampaignStatus(CampaignStatus.PENDING);
       Campaign updatedCampaign = campaignRepository.save(campaign);
       return CampaignResponse.fromEntity(updatedCampaign);
    }

}
