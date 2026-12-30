package com.example.dairy_backend.supplier.service;

import com.example.dairy_backend.branch.entity.ActiveStatus;
import com.example.dairy_backend.common.exception.*;
import com.example.dairy_backend.supplier.dto.SupplierDtos.*;
import com.example.dairy_backend.supplier.entity.Supplier;
import com.example.dairy_backend.supplier.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service @RequiredArgsConstructor
public class SupplierService {
    private final SupplierRepository repository;

    @Transactional(readOnly=true)
    public List<SupplierResponse> list(String q, ActiveStatus status) {
        List<Supplier> rows = (q == null || q.isBlank()) ? repository.findAll()
            : repository.findByNameContainingIgnoreCaseOrPhoneContaining(q.trim(),q.trim());
        return rows.stream().filter(s -> status == null || s.getStatus()==status).map(this::toResponse).toList();
    }
    @Transactional(readOnly=true)
    public SupplierResponse get(Long id) { return toResponse(find(id)); }
    @Transactional
    public SupplierResponse create(SupplierRequest req, Long actor) {
        String phone=req.phone().trim();
        if(repository.existsByPhone(phone)) throw new BusinessException(ErrorCode.CONFLICT,"Supplier phone already exists");
        Supplier s=new Supplier(); apply(s,req); s.setCreatedBy(actor); s.setUpdatedBy(actor);
        return toResponse(repository.save(s));
    }
    @Transactional
    public SupplierResponse update(Long id,SupplierRequest req,Long actor) {
        Supplier s=find(id);
        String phone=req.phone().trim();
        if(!s.getPhone().equals(phone) && repository.existsByPhone(phone))
            throw new BusinessException(ErrorCode.CONFLICT,"Supplier phone already exists");
        apply(s,req); s.setUpdatedBy(actor); return toResponse(repository.save(s));
    }
    @Transactional
    public SupplierResponse changeStatus(Long id,ActiveStatus status,Long actor) {
        Supplier s=find(id); s.setStatus(status); s.setUpdatedBy(actor); return toResponse(repository.save(s));
    }
    public Supplier find(Long id) {
        return repository.findById(id).orElseThrow(()->new ResourceNotFoundException("Supplier not found"));
    }
    private void apply(Supplier s,SupplierRequest r) {
        s.setName(r.name().trim()); s.setPhone(r.phone().trim()); s.setEmail(r.email());
        s.setAddress(r.address()); s.setGstNo(r.gstNo()); s.setSupplierType(r.supplierType());
    }
    private SupplierResponse toResponse(Supplier s) {
        return new SupplierResponse(s.getId(),s.getName(),s.getPhone(),s.getEmail(),s.getAddress(),
            s.getGstNo(),s.getSupplierType(),s.getStatus());
    }
}