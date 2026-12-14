// DirectConnector: pulls rows from a source system through its documented API.
package com.erp.integration.adapter;

import java.util.List;
import java.util.Map;

public interface DirectConnector {

    String code();

    List<Map<String, Object>> fetchRows(String bearerToken);
}
