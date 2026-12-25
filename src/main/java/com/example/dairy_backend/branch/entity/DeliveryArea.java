package com.example.dairy_backend.branch.entity;

import com.example.dairy_backend.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "delivery_areas")
@Getter
@Setter
public class DeliveryArea extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @Column(nullable = false, length = 120)
    private String name;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "pincodes", columnDefinition = "text[]", nullable = false)
    private String[] pincodes = new String[0];

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ActiveStatus status = ActiveStatus.ACTIVE;
}