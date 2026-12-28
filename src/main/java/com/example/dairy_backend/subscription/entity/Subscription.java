package com.example.dairy_backend.subscription.entity;

import com.example.dairy_backend.branch.entity.DeliverySlot;
import com.example.dairy_backend.common.entity.BaseEntity;
import com.example.dairy_backend.customer.entity.Customer;
import com.example.dairy_backend.customer.entity.CustomerAddress;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "subscriptions")
@Getter
@Setter
public class Subscription extends BaseEntity {

    @Column(name = "subscription_no", nullable = false, unique = true, length = 40)
    private String subscriptionNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "address_id", nullable = false)
    private CustomerAddress address;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "slot_id", nullable = false)
    private DeliverySlot slot;

    @Enumerated(EnumType.STRING)
    @Column(name = "schedule_type", nullable = false, length = 30)
    private ScheduleType scheduleType;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "weekdays", columnDefinition = "smallint[]", nullable = false)
    private Short[] weekdays = new Short[0];

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SubscriptionStatus status = SubscriptionStatus.ACTIVE;

    @Column(name = "paused_from")
    private LocalDate pausedFrom;

    @Column(name = "paused_until")
    private LocalDate pausedUntil;

    @Column(name = "last_generated_date")
    private LocalDate lastGeneratedDate;

    @Version
    private Long version;

    @OneToMany(mappedBy = "subscription", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SubscriptionItem> items = new ArrayList<>();
}