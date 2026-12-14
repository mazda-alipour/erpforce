// StoredObjectRepository: persistence for object metadata.
package com.erp.file.repository;

import com.erp.file.model.StoredObject;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StoredObjectRepository extends JpaRepository<StoredObject, String> {
}
