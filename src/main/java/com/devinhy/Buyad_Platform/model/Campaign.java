package com.devinhy.Buyad_Platform.model;


import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name="campaigns")
@NoArgsConstructor
@AllArgsConstructor
@Data
public class Campaign {
    @Id
    @GeneratedValue(strategy= GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 150)
    private String campaignName;
    @Column(length = 1000)
    private String campaignDescription;
    @Column(precision = 12, scale = 2)
    private BigDecimal budget;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CampaignStatus  campaignStatus = CampaignStatus.DRAFT;
    @Column(nullable = false)
    private LocalDate startDate;
    @Column(nullable = false)
    private LocalDate endDate;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dsp-id", nullable = false)
    private User dsp;

//    public Object getCreatedAt() {
//    }
}
