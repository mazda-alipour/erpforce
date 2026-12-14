// PartiesController: customer and supplier endpoints plus import row sinks.
package com.erp.trade.api;

import com.erp.trade.model.Customer;
import com.erp.trade.model.Supplier;
import com.erp.trade.service.PartyService;
import com.erp.shared.security.AuthContext;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class PartiesController {

    private final PartyService parties;

    public PartiesController(PartyService parties) {
        this.parties = parties;
    }

    public record PartyRequest(String name, String phone, String email, String nationalId, String address) {
    }

    public record PartyView(String id, String name, String phone, String email, String nationalId) {
        static PartyView ofCustomer(Customer customer) {
            return new PartyView(customer.getId(), customer.getName(), customer.getPhone(),
                    customer.getEmail(), customer.getNationalId());
        }

        static PartyView ofSupplier(Supplier supplier) {
            return new PartyView(supplier.getId(), supplier.getName(), supplier.getPhone(),
                    supplier.getEmail(), supplier.getNationalId());
        }
    }

    @PostMapping("/customers")
    @ResponseStatus(HttpStatus.CREATED)
    public PartyView createCustomer(@RequestBody PartyRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return PartyView.ofCustomer(parties.createCustomer(context.tenantId(), request.name(), request.phone(),
                request.email(), request.nationalId(), request.address()));
    }

    @GetMapping("/customers")
    public List<PartyView> customers() {
        AuthContext context = AuthContext.current().orElseThrow();
        return parties.customers(context.tenantId()).stream().map(PartyView::ofCustomer).toList();
    }

    @PostMapping("/suppliers")
    @ResponseStatus(HttpStatus.CREATED)
    public PartyView createSupplier(@RequestBody PartyRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return PartyView.ofSupplier(parties.createSupplier(context.tenantId(), request.name(), request.phone(),
                request.email(), request.nationalId(), request.address()));
    }

    @GetMapping("/suppliers")
    public List<PartyView> suppliers() {
        AuthContext context = AuthContext.current().orElseThrow();
        return parties.suppliers(context.tenantId()).stream().map(PartyView::ofSupplier).toList();
    }

    @PostMapping("/customers/import-row")
    @ResponseStatus(HttpStatus.CREATED)
    public PartyView importCustomer(@RequestBody PartyRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return PartyView.ofCustomer(parties.createCustomer(context.tenantId(), request.name(), request.phone(),
                request.email(), request.nationalId(), request.address()));
    }

    @PostMapping("/suppliers/import-row")
    @ResponseStatus(HttpStatus.CREATED)
    public PartyView importSupplier(@RequestBody PartyRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return PartyView.ofSupplier(parties.createSupplier(context.tenantId(), request.name(), request.phone(),
                request.email(), request.nationalId(), request.address()));
    }
}
