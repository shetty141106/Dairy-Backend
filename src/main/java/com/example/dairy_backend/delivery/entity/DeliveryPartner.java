package com.example.dairy_backend.delivery.entity;

import com.example.dairy_backend.branch.entity.Branch;
import com.example.dairy_backend.branch.entity.DeliveryArea;
import com.example.dairy_backend.user.entity.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "delivery_partners")
@Getter
@Setter
public class DeliveryPartner {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @Column(name = "vehicle_no", length = 30)
    private String vehicleNo;

    @Column(name = "license_no", length = 50)
    private String licenseNo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DeliveryPartnerStatus status = DeliveryPartnerStatus.ACTIVE;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "delivery_partner_areas",
            joinColumns = @JoinColumn(name = "partner_id", referencedColumnName = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "area_id")
    )
    private Set<DeliveryArea> areas = new HashSet<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
