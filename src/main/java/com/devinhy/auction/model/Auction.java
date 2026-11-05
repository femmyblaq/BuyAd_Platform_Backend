package com.devinhy.auction.model;

import com.devinhy.Buyad_Platform.model.Screen;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "auctions")
@AllArgsConstructor
@NoArgsConstructor
@Data
public class Auction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name="screen_id", nullable = false)
    private Screen screen;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal reservePrice;
    private BigDecimal highestBidAmount = BigDecimal.ZERO;

    private Long highestBidId;
    @Column(nullable = false)
    private LocalDateTime advertisingStart;
    @Column(nullable = false)
    private LocalDateTime advertisingEnd;

    @Column(nullable = false)
    private LocalDateTime openAt;
    @Column(nullable = false)
    private LocalDateTime closesAt;

    @Enumerated(EnumType.STRING)
    @ Column(nullable = false)
    private AuctionStatus status = AuctionStatus.SCHEDULED;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if(highestBidAmount == null){
            highestBidAmount = BigDecimal.ZERO;
        }
        if(status == null) {
            status = AuctionStatus.SCHEDULED;
        }
    }

}
