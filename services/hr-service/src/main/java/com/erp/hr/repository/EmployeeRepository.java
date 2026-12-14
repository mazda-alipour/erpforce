// EmployeeRepository: persistence for employees.
package com.erp.hr.repository;

import com.erp.hr.model.Employee;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeRepository extends JpaRepository<Employee, String> {

    List<Employee> findByTenantId(String tenantId);

    Optional<Employee> findByTenantIdAndId(String tenantId, String id);
}
