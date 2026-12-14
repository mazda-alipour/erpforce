// PartyService: customer and supplier records.
package com.erp.trade.service;

import com.erp.trade.model.Customer;
import com.erp.trade.model.Supplier;
import com.erp.trade.repository.CustomerRepository;
import com.erp.trade.repository.SupplierRepository;
import com.erp.shared.exception.NotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class PartyService {

    private final CustomerRepository customers;
    private final SupplierRepository suppliers;

    public PartyService(CustomerRepository customers, SupplierRepository suppliers) {
        this.customers = customers;
        this.suppliers = suppliers;
    }

    public Customer createCustomer(String tenantId, String name, String phone, String email,
                                   String nationalId, String address) {
        return customers.save(new Customer(tenantId, name, phone, email, nationalId, address));
    }

    public Supplier createSupplier(String tenantId, String name, String phone, String email,
                                   String nationalId, String address) {
        return suppliers.save(new Supplier(tenantId, name, phone, email, nationalId, address));
    }

    public Customer requireCustomer(String tenantId, String id) {
        return customers.findByTenantIdAndId(tenantId, id)
                .orElseThrow(() -> new NotFoundException("customer not found"));
    }

    public Supplier requireSupplier(String tenantId, String id) {
        return suppliers.findByTenantIdAndId(tenantId, id)
                .orElseThrow(() -> new NotFoundException("supplier not found"));
    }

    public List<Customer> customers(String tenantId) {
        return customers.findByTenantId(tenantId);
    }

    public List<Supplier> suppliers(String tenantId) {
        return suppliers.findByTenantId(tenantId);
    }
}
