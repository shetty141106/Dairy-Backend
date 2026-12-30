package com.example.dairy_backend.supplier.entity;

import com.example.dairy_backend.branch.entity.ActiveStatus;
import com.example.dairy_backend.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "suppliers")
@Getter @Setter
public class Supplier extends BaseEntity {
    @Column(name="user_id") private Long userId;
    @Column(nullable=false, length=150) private String name;
    @Column(nullable=false, length=20) private String phone;
    @Column(length=150) private String email;
    @Column(columnDefinition="text") private String address;
    @Column(name="gst_no", length=30) private String gstNo;
    @Enumerated(EnumType.STRING) @Column(name="supplier_type", nullable=false, length=30) private SupplierType supplierType;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) private ActiveStatus status = ActiveStatus.ACTIVE;
    public enum SupplierType { RAW_MILK, PRODUCTS }
}