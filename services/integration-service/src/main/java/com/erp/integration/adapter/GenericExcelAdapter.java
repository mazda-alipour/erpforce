// GenericExcelAdapter: universal adapter for any Excel file using a user-provided mapping profile.
package com.erp.integration.adapter;

import com.erp.integration.parse.ParsedSheet;
import org.springframework.stereotype.Component;

@Component
public class GenericExcelAdapter implements ImportAdapter {

    @Override
    public String code() {
        return "generic_excel";
    }

    @Override
    public String displayName() {
        return "Generic Excel (any layout with a mapping profile)";
    }

    @Override
    public boolean detect(String filename, ParsedSheet sheet) {
        if (filename == null) {
            return false;
        }
        String lower = filename.toLowerCase();
        return lower.endsWith(".xlsx") || lower.endsWith(".xls");
    }
}
