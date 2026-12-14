// GenericCsvAdapter: universal adapter for any CSV file using a user-provided mapping profile.
package com.erp.integration.adapter;

import com.erp.integration.parse.ParsedSheet;
import org.springframework.stereotype.Component;

@Component
public class GenericCsvAdapter implements ImportAdapter {

    @Override
    public String code() {
        return "generic_csv";
    }

    @Override
    public String displayName() {
        return "Generic CSV (any layout with a mapping profile)";
    }

    @Override
    public boolean detect(String filename, ParsedSheet sheet) {
        return filename != null && filename.toLowerCase().endsWith(".csv");
    }
}
