package com.devinhy.Buyad_Platform.controller;

import com.devinhy.Buyad_Platform.auth.dto.campaign.CampaignCreateRequest;
import com.devinhy.Buyad_Platform.auth.dto.campaign.CampaignResponse;
import com.devinhy.Buyad_Platform.auth.dto.campaign.CampaignUpdateRequest;
import com.devinhy.Buyad_Platform.model.User;
import com.devinhy.Buyad_Platform.service.CampaignService.CampaignService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/api/dsp/campaign")
public class DspController {
    private final CampaignService campaignService;

    public DspController(CampaignService campaignService) {
        this.campaignService = campaignService;
    }
    @PostMapping
    @PreAuthorize("hasRole('DSP')")
    public ResponseEntity<CampaignResponse> createCampaign(
            @Valid @RequestBody CampaignCreateRequest request, Authentication authentication)  {
        User dsp = getAuthenticatedDsp(authentication);
        CampaignResponse campaignResponse = campaignService.createCampaign(request, dsp);
        return ResponseEntity.status(HttpStatus.CREATED).body(campaignResponse);
    }

    @GetMapping
    @PreAuthorize("hasRole('DSP')")
    public ResponseEntity<List<CampaignResponse>> getMyCampaign(
            Authentication authentication) {
        User dsp = getAuthenticatedDsp(authentication);
        return ResponseEntity.ok(campaignService.getCampaigns(dsp));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('DSP')")
    public ResponseEntity<CampaignResponse> getCampaignById(Authentication authentication, @PathVariable Long id) {
        User dsp = getAuthenticatedDsp(authentication);
        return ResponseEntity.ok(campaignService.getCampaignById(id, dsp));
    }

    private User getAuthenticatedDsp(Authentication authentication) {
        if (authentication == null  || !(authentication.getPrincipal() instanceof User user)) {
            throw new IllegalStateException("Authenticated principal is a User entity");
        }
        return user;
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('DSP'")
    public ResponseEntity<CampaignResponse> updateCampaign(@PathVariable Long id, Authentication authentication, @Valid @RequestBody CampaignUpdateRequest request) {
        User dsp = getAuthenticatedDsp(authentication);

        return ResponseEntity.ok(campaignService.updateCampaign(id, request, dsp));

    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('DSP')")
    public ResponseEntity<CampaignResponse> deleteCampaign(@PathVariable Long id, Authentication authentication) {
        User dsp = getAuthenticatedDsp(authentication);
        campaignService.deleteCampaign(id, dsp);
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/{id}/submit")
    @PreAuthorize("hasRole('DSP')")
    public ResponseEntity<List<CampaignResponse>> submitCampaigns(@PathVariable Long id, Authentication authentication) {
        User dsp = getAuthenticatedDsp(authentication);
        return ResponseEntity.ok(Collections.singletonList(campaignService.submitCampaign(id, dsp)));
    }
}
