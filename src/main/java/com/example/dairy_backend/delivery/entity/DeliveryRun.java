package com.example.dairy_backend.delivery.entity;

import com.example.dairy_backend.branch.entity.Branch;
import com.example.dairy_backend.branch.entity.DeliveryArea;
import com.example.dairy_backend.branch.entity.DeliverySlot;
import com.example.dairy_backend.common.entity.BaseEntity;
import com.example.dairy_backend.user.entity.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "delivery_runs")
@Getter
@Setter
public class DeliveryRun extends BaseEntity {

    @Column(name = "run_no", nullable = false, unique = true, length = 40)
    private String runNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "delivery_area_id", nullable = false)
    private DeliveryArea deliveryArea;

    @Column(name = "delivery_date", nullable = false)
    private LocalDate deliveryDate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "slot_id", nullable = false)
    private DeliverySlot slot;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "delivery_partner_id")
    private User deliveryPartner;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DeliveryRunStatus status = DeliveryRunStatus.PLANNED;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Column(name = "cash_expected", nullable = false, precision = 12, scale = 2)
    private BigDecimal cashExpected = BigDecimal.ZERO;

    @Column(name = "cash_deposited", nullable = false, precision = 12, scale = 2)
    private BigDecimal cashDeposited = BigDecimal.ZERO;

    @OneToMany(mappedBy = "run", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sequenceNo ASC")
    private List<DeliveryStop> stops = new ArrayList<>();
}