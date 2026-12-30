package com.example.dairy_backend.inventory.entity;

import com.example.dairy_backend.branch.entity.Branch;
import com.example.dairy_backend.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "stock_transfers")
@Getter
@Setter
public class StockTransfer extends BaseEntity {
    @Column(name = "transfer_no", nullable = false, unique = true, length = 40)
    private String transferNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_branch_id", nullable = false)
    private Branch sourceBranch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "destination_branch_id", nullable = false)
    private Branch destinationBranch;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StockTransferStatus status = StockTransferStatus.CREATED;

    @Column(columnDefinition = "text")
    private String notes;
}
