package com.example.dairy_backend.purchase.service;

import com.example.dairy_backend.billing.entity.PaymentMethod;
import com.example.dairy_backend.branch.service.BranchService;
import com.example.dairy_backend.common.exception.*;
import com.example.dairy_backend.common.security.BranchAccessService;
import com.example.dairy_backend.common.security.CurrentUser;
import com.example.dairy_backend.inventory.entity.InventoryTxnType;
import com.example.dairy_backend.inventory.service.InventoryService;
import com.example.dairy_backend.product.entity.ProductVariant;
import com.example.dairy_backend.product.service.ProductService;
import com.example.dairy_backend.purchase.dto.PurchaseDtos.*;
import com.example.dairy_backend.purchase.entity.*;
import com.example.dairy_backend.purchase.repository.*;
import com.example.dairy_backend.supplier.entity.Supplier;
import com.example.dairy_backend.supplier.entity.Supplier.SupplierType;
import com.example.dairy_backend.supplier.service.SupplierService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;
import java.time.LocalDate;
import java.util.*;

@Service @RequiredArgsConstructor
public class PurchaseService {
    private static final BigDecimal HUNDRED=new BigDecimal("100");
    private final PurchaseRepository purchaseRepo;
    private final SupplierPaymentRepository paymentRepo;
    private final SupplierService supplierService;
    private final BranchService branchService;
    private final ProductService productService;
    private final InventoryService inventoryService;
    private final BranchAccessService branchAccess;

    @Transactional(readOnly=true)
    public List<PurchaseResponse> list(Long requestedBranch,CurrentUser user) {
        Long branchId=branchAccess.resolveBranchId(user,requestedBranch);
        List<Purchase> rows=branchId==null?purchaseRepo.findAll():purchaseRepo.findByBranchIdOrderByPurchaseDateDesc(branchId);
        return rows.stream().map(this::toResponse).toList();
    }
    @Transactional(readOnly=true)
    public PurchaseResponse get(Long id,CurrentUser user) {
        Purchase p=purchaseRepo.findById(id).orElseThrow(()->new ResourceNotFoundException("Purchase not found"));
        branchAccess.assertCanAccessBranch(user,p.getBranch().getId()); return toResponse(p);
    }
    @Transactional
    public PurchaseResponse create(PurchaseRequest req,CurrentUser user) {
        branchAccess.assertCanAccessBranch(user,req.branchId());
        Supplier supplier=supplierService.find(req.supplierId());
        if(supplier.getStatus()!=com.example.dairy_backend.branch.entity.ActiveStatus.ACTIVE)
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,"Inactive supplier cannot receive a new purchase");
        Purchase p=new Purchase(); p.setPurchaseNo("PUR-"+UUID.randomUUID().toString().substring(0,8).toUpperCase());
        p.setBranch(branchService.findBranch(req.branchId())); p.setSupplier(supplier);
        p.setInvoiceNo(req.invoiceNo()); p.setPurchaseDate(req.purchaseDate()); p.setNotes(req.notes());
        p.setCreatedBy(user.userId()); p.setUpdatedBy(user.userId());
        BigDecimal subtotal=BigDecimal.ZERO,taxTotal=BigDecimal.ZERO;
        for(PurchaseItemRequest itemReq:req.items()) {
            ProductVariant variant=productService.findVariant(itemReq.variantId());
            if(supplier.getSupplierType()==SupplierType.RAW_MILK &&
                !variant.getProduct().getProductType().name().contains("MILK"))
                throw new BusinessException(ErrorCode.VALIDATION_ERROR,"RAW_MILK supplier can only supply milk products");
            PurchaseItem item=new PurchaseItem(); item.setPurchase(p); item.setVariant(variant);
            item.setQuantity(itemReq.quantity()); item.setPurchaseRate(itemReq.purchaseRate());
            BigDecimal tax=itemReq.quantity().multiply(itemReq.purchaseRate())
                .multiply(itemReq.taxPercent()).divide(HUNDRED,2,RoundingMode.HALF_UP);
            BigDecimal net=itemReq.quantity().multiply(itemReq.purchaseRate()).setScale(2,RoundingMode.HALF_UP);
            item.setTaxPercent(itemReq.taxPercent()); item.setLineTotal(net.add(tax));
            item.setBatchNo(itemReq.batchNo()); item.setExpiryDate(itemReq.expiryDate());
            p.getItems().add(item); subtotal=subtotal.add(net); taxTotal=taxTotal.add(tax);
        }
        p.setSubtotal(subtotal); p.setTaxAmount(taxTotal); p.setTotalAmount(subtotal.add(taxTotal));
        return toResponse(purchaseRepo.save(p));
    }
    @Transactional
    public PurchaseResponse receive(Long id,CurrentUser user) {
        Purchase p=purchaseRepo.findById(id).orElseThrow(()->new ResourceNotFoundException("Purchase not found"));
        branchAccess.assertCanAccessBranch(user,p.getBranch().getId());
        if(p.getStatus()!=PurchaseStatus.DRAFT) throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,"Only draft purchases can be received");
        for(PurchaseItem item:p.getItems()) {
            inventoryService.addIncomingStock(p.getBranch().getId(),item.getVariant().getId(),item.getQuantity(),
                item.getBatchNo(),item.getExpiryDate(),item.getId(),InventoryTxnType.PURCHASE_RECEIPT,
                "PURCHASE",p.getId(),"Purchase receipt "+p.getPurchaseNo(),user.userId());
        }
        p.setStatus(PurchaseStatus.RECEIVED); p.setUpdatedBy(user.userId());
        return toResponse(purchaseRepo.save(p));
    }
    @Transactional
    public PurchaseResponse cancel(Long id,CurrentUser user) {
        Purchase p=purchaseRepo.findById(id).orElseThrow(()->new ResourceNotFoundException("Purchase not found"));
        branchAccess.assertCanAccessBranch(user,p.getBranch().getId());
        if(p.getStatus()!=PurchaseStatus.DRAFT) throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,"Only draft purchases can be cancelled");
        p.setStatus(PurchaseStatus.CANCELLED); p.setUpdatedBy(user.userId()); return toResponse(purchaseRepo.save(p));
    }
    @Transactional
    public SupplierPaymentResponse recordPayment(SupplierPaymentRequest req,CurrentUser user) {
        Supplier supplier=supplierService.find(req.supplierId());
        Purchase purchase=null;
        if(req.purchaseId()!=null) {
            purchase=purchaseRepo.findById(req.purchaseId()).orElseThrow(()->new ResourceNotFoundException("Purchase not found"));
            branchAccess.assertCanAccessBranch(user,purchase.getBranch().getId());
            if(!purchase.getSupplier().getId().equals(supplier.getId()))
                throw new BusinessException(ErrorCode.VALIDATION_ERROR,"Purchase does not belong to this supplier");
            if(purchase.getStatus()!=PurchaseStatus.RECEIVED)
                throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,"Payment can only be allocated to a received purchase");
            if(purchase.getPaidAmount().add(req.amount()).compareTo(purchase.getTotalAmount())>0)
                throw new BusinessException(ErrorCode.VALIDATION_ERROR,"Payment exceeds purchase outstanding amount");
        }
        SupplierPayment payment=new SupplierPayment(); payment.setSupplier(supplier); payment.setPurchase(purchase);
        payment.setAmount(req.amount()); payment.setMethod(req.method()); payment.setPaidOn(req.paidOn());
        payment.setReference(req.reference()); payment.setCreatedBy(user.userId());
        payment=paymentRepo.save(payment);
        if(purchase!=null) { purchase.setPaidAmount(purchase.getPaidAmount().add(req.amount())); purchase.setUpdatedBy(user.userId()); purchaseRepo.save(purchase); }
        return new SupplierPaymentResponse(payment.getId(),supplier.getId(),purchase==null?null:purchase.getId(),
            payment.getAmount(),payment.getMethod(),payment.getPaidOn(),payment.getReference());
    }
    @Transactional(readOnly=true)
    public List<SupplierPaymentResponse> payments(Long supplierId) {
        return paymentRepo.findBySupplierIdOrderByPaidOnDesc(supplierId).stream().map(p->
            new SupplierPaymentResponse(p.getId(),p.getSupplier().getId(),p.getPurchase()==null?null:p.getPurchase().getId(),
                p.getAmount(),p.getMethod(),p.getPaidOn(),p.getReference())).toList();
    }
    private PurchaseResponse toResponse(Purchase p) {
        List<PurchaseItemResponse> items=p.getItems().stream().map(i->new PurchaseItemResponse(
            i.getId(),i.getVariant().getId(),i.getVariant().getSku(),i.getQuantity(),i.getPurchaseRate(),
            i.getTaxPercent(),i.getLineTotal(),i.getBatchNo(),i.getExpiryDate())).toList();
        return new PurchaseResponse(p.getId(),p.getPurchaseNo(),p.getBranch().getId(),p.getSupplier().getId(),
            p.getSupplier().getName(),p.getInvoiceNo(),p.getPurchaseDate(),p.getStatus(),p.getSubtotal(),
            p.getTaxAmount(),p.getTotalAmount(),p.getPaidAmount(),p.getTotalAmount().subtract(p.getPaidAmount()),
            p.getNotes(),items);
    }
}