package com.devinhy.Buyad_Platform.repository.campaign;

import com.devinhy.Buyad_Platform.model.Campaign;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CampaignRepository extends JpaRepository<Campaign, Long> {
    List<Campaign> findByDspId(Long dspId);

    Optional<Campaign> findByIdAndDspId(Long campaignId, Long dspId);
}
