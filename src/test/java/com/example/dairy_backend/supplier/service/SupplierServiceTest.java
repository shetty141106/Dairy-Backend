package com.example.dairy_backend.supplier.service;

import com.example.dairy_backend.branch.entity.ActiveStatus;
import com.example.dairy_backend.common.exception.BusinessException;
import com.example.dairy_backend.supplier.dto.SupplierDtos.SupplierRequest;
import com.example.dairy_backend.supplier.entity.Supplier;
import com.example.dairy_backend.supplier.entity.Supplier.SupplierType;
import com.example.dairy_backend.supplier.repository.SupplierRepository;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SupplierServiceTest {
    private final SupplierRepository repository=mock(SupplierRepository.class);
    private final SupplierService service=new SupplierService(repository);

    @Test void createsSupplierWithNormalizedNameAndActorAudit() {
        when(repository.existsByPhone("9876543210")).thenReturn(false);
        when(repository.save(any(Supplier.class))).thenAnswer(invocation->{
            Supplier supplier=invocation.getArgument(0); supplier.setId(12L); return supplier;
        });
        var response=service.create(new SupplierRequest(" Fresh Farms ","9876543210",null,
            "Mumbai",null,SupplierType.PRODUCTS),7L);
        assertEquals(12L,response.id());
        assertEquals("Fresh Farms",response.name());
        assertEquals(ActiveStatus.ACTIVE,response.status());
        var captor=org.mockito.ArgumentCaptor.forClass(Supplier.class);
        verify(repository).save(captor.capture());
        assertEquals(7L,captor.getValue().getCreatedBy());
    }

    @Test void rejectsDuplicatePhone() {
        when(repository.existsByPhone("9876543210")).thenReturn(true);
        assertThrows(BusinessException.class,()->service.create(new SupplierRequest(
            "Fresh Farms","9876543210",null,null,null,SupplierType.PRODUCTS),7L));
        verify(repository,never()).save(any());
    }

    @Test void updatesStatus() {
        Supplier supplier=new Supplier(); supplier.setId(4L);
        when(repository.findById(4L)).thenReturn(Optional.of(supplier));
        when(repository.save(any(Supplier.class))).thenAnswer(invocation->invocation.getArgument(0));
        var response=service.changeStatus(4L,ActiveStatus.INACTIVE,9L);
        assertEquals(ActiveStatus.INACTIVE,response.status());
        assertEquals(9L,supplier.getUpdatedBy());
    }
}