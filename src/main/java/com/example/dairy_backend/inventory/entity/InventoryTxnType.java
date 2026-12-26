package com.example.dairy_backend.inventory.entity;

public enum InventoryTxnType {
    OPENING, PURCHASE_RECEIPT, RESERVE, RELEASE,
    DISPATCH, DELIVERY_RETURN, WASTAGE,
    ADJUSTMENT_IN, ADJUSTMENT_OUT, TRANSFER_IN, TRANSFER_OUT
}