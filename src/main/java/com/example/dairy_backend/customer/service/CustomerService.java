package com.example.dairy_backend.customer.service;

import com.example.dairy_backend.branch.entity.ActiveStatus;
import com.example.dairy_backend.branch.entity.Branch;
import com.example.dairy_backend.branch.entity.DeliveryArea;
import com.example.dairy_backend.branch.repository.DeliveryAreaRepository;
import com.example.dairy_backend.branch.service.BranchService;
import com.example.dairy_backend.common.exception.BusinessException;
import com.example.dairy_backend.common.exception.ErrorCode;
import com.example.dairy_backend.common.exception.ResourceNotFoundException;
import com.example.dairy_backend.customer.dto.CustomerDtos.*;
import com.example.dairy_backend.customer.entity.BillingMode;
import com.example.dairy_backend.customer.entity.Customer;
import com.example.dairy_backend.customer.entity.CustomerAddress;
import com.example.dairy_backend.customer.entity.CustomerStatus;
import com.example.dairy_backend.customer.repository.CustomerAddressRepository;
import com.example.dairy_backend.customer.repository.CustomerRepository;
import com.example.dairy_backend.user.entity.Role;
import com.example.dairy_backend.user.entity.User;
import com.example.dairy_backend.user.entity.UserStatus;
import com.example.dairy_backend.user.entity.UserType;
import com.example.dairy_backend.user.repository.RoleRepository;
import com.example.dairy_backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepo;
    private final CustomerAddressRepository addressRepo;
    private final UserRepository userRepo;
    private final RoleRepository roleRepo;
    private final BranchService branchService;
    private final DeliveryAreaRepository areaRepo;

    // --- Customers (Admin) ---
    @Transactional(readOnly = true)
    public List<CustomerResponse> listCustomers(Long branchId) {
        List<Customer> list = branchId != null ? customerRepo.findByBranchId(branchId) : customerRepo.findAll();
        return list.stream().map(this::toCustomerResponse).toList();
    }

    @Transactional(readOnly = true)
    public CustomerResponse getCustomer(Long userId) {
        return toCustomerResponse(findCustomer(userId));
    }

    @Transactional
    public CustomerResponse createCustomer(CreateCustomerRequest req) {
        String phone = req.phone().trim();
        if (userRepo.existsByPhone(phone)) {
            throw new BusinessException(ErrorCode.CONFLICT, "Phone number already registered");
        }
        Role role = roleRepo.findByCode("CUSTOMER")
                .orElseThrow(() -> new BusinessException(ErrorCode.INTERNAL_ERROR, "CUSTOMER role missing"));

        User user = new User();
        user.setUserType(UserType.CUSTOMER);
        user.setFullName(req.fullName().trim());
        user.setPhone(phone);
        user.setEmail(req.email());
        user.setStatus(UserStatus.ACTIVE);
        user.getRoles().add(role);
        user = userRepo.save(user);

        Branch branch = branchService.findBranch(req.branchId());
        Customer c = new Customer();
        c.setUser(user);
        c.setCustomerCode("CUST-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        c.setBranch(branch);
        c.setEmail(req.email());
        c.setBillingMode(req.billingMode() != null ? req.billingMode() : BillingMode.POSTPAID);
        c.setNotes(req.notes());
        return toCustomerResponse(customerRepo.save(c));
    }

    @Transactional
    public CustomerResponse updateCustomer(Long userId, UpdateCustomerRequest req) {
        Customer c = findCustomer(userId);
        c.getUser().setFullName(req.fullName().trim());
        c.setEmail(req.email());
        if (req.billingMode() != null) {
            c.setBillingMode(req.billingMode());
        }
        c.setNotes(req.notes());
        return toCustomerResponse(customerRepo.save(c));
    }

    @Transactional
    public CustomerResponse updateCustomerStatus(Long userId, CustomerStatus status) {
        Customer c = findCustomer(userId);
        c.setStatus(status);
        return toCustomerResponse(customerRepo.save(c));
    }

    // --- Self Profile (Customer App) ---
    @Transactional
    public CustomerResponse updateSelfProfile(Long userId, UpdateSelfProfileRequest req) {
        Customer c = findCustomer(userId);
        c.getUser().setFullName(req.fullName().trim());
        c.setEmail(req.email());
        return toCustomerResponse(customerRepo.save(c));
    }

    // --- Addresses ---
    @Transactional(readOnly = true)
    public List<AddressResponse> listAddresses(Long customerId) {
        return addressRepo.findByCustomerUserIdAndStatus(customerId, ActiveStatus.ACTIVE).stream()
                .map(this::toAddressResponse)
                .toList();
    }

    @Transactional
    public AddressResponse addAddress(Long customerId, AddressRequest req) {
        Customer c = findCustomer(customerId);
        if (req.isDefault()) {
            clearDefaultAddresses(customerId);
        }
        CustomerAddress a = new CustomerAddress();
        a.setCustomer(c);
        applyAddressFields(a, req);
        return toAddressResponse(addressRepo.save(a));
    }

    @Transactional
    public AddressResponse updateAddress(Long customerId, Long addressId, AddressRequest req) {
        CustomerAddress a = addressRepo.findByIdAndCustomerUserId(addressId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found"));
        if (req.isDefault()) {
            clearDefaultAddresses(customerId);
        }
        applyAddressFields(a, req);
        return toAddressResponse(addressRepo.save(a));
    }

    @Transactional
    public AddressResponse setDefaultAddress(Long customerId, Long addressId) {
        CustomerAddress a = addressRepo.findByIdAndCustomerUserId(addressId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found"));
        clearDefaultAddresses(customerId);
        a.setDefault(true);
        return toAddressResponse(addressRepo.save(a));
    }

    @Transactional
    public void deactivateAddress(Long customerId, Long addressId) {
        CustomerAddress a = addressRepo.findByIdAndCustomerUserId(addressId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found"));
        a.setStatus(ActiveStatus.INACTIVE);
        a.setDefault(false);
        addressRepo.save(a);
    }

    // --- Helpers ---
    public Customer findCustomer(Long userId) {
        return customerRepo.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
    }

    public CustomerAddress findAddress(Long addressId, Long customerId) {
        return addressRepo.findByIdAndCustomerUserId(addressId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found"));
    }

    private void clearDefaultAddresses(Long customerId) {
        addressRepo.findByCustomerUserIdAndStatus(customerId, ActiveStatus.ACTIVE)
                .forEach(addr -> {
                    if (addr.isDefault()) {
                        addr.setDefault(false);
                        addressRepo.save(addr);
                    }
                });
    }

    private void applyAddressFields(CustomerAddress a, AddressRequest req) {
        a.setLabel(req.label().trim());
        a.setLine1(req.line1().trim());
        a.setLine2(req.line2());
        a.setLandmark(req.landmark());
        a.setCity(req.city().trim());
        a.setPincode(req.pincode().trim());
        a.setLatitude(req.latitude());
        a.setLongitude(req.longitude());
        if (req.deliveryAreaId() != null) {
            DeliveryArea area = areaRepo.findById(req.deliveryAreaId())
                    .orElseThrow(() -> new ResourceNotFoundException("Delivery area not found"));
            if (!area.getBranch().getId().equals(a.getCustomer().getBranch().getId())) {
                throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                        "Delivery area must belong to the customer's branch");
            }
            a.setDeliveryArea(area);
        } else {
            a.setDeliveryArea(null);
        }
        a.setContactName(req.contactName());
        a.setContactPhone(req.contactPhone());
        a.setDefault(req.isDefault());
    }

    private CustomerResponse toCustomerResponse(Customer c) {
        return new CustomerResponse(
                c.getUserId(),
                c.getCustomerCode(),
                c.getUser().getFullName(),
                c.getUser().getPhone(),
                c.getEmail(),
                c.getBranch().getId(),
                c.getBillingMode(),
                c.getStatus(),
                c.getNotes(),
                c.getJoinedOn()
        );
    }

    private AddressResponse toAddressResponse(CustomerAddress a) {
        return new AddressResponse(
                a.getId(),
                a.getCustomer().getUserId(),
                a.getLabel(),
                a.getLine1(),
                a.getLine2(),
                a.getLandmark(),
                a.getCity(),
                a.getPincode(),
                a.getLatitude(),
                a.getLongitude(),
                a.getDeliveryArea() != null ? a.getDeliveryArea().getId() : null,
                a.getContactName(),
                a.getContactPhone(),
                a.isDefault(),
                a.getStatus()
        );
    }
}