package com.example.dairy_backend.branch.entity;

import com.example.dairy_backend.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "failure_reasons")
@Getter
@Setter
public class FailureReason extends BaseEntity {

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 150)
    private String label;

    @Column(name = "requires_photo", nullable = false)
    private boolean requiresPhoto = false;

    @Column(name = "reschedule_allowed", nullable = false)
    private boolean rescheduleAllowed = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ActiveStatus status = ActiveStatus.ACTIVE;
}