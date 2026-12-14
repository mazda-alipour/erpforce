// ParsedSheet: one parsed worksheet with its header row and raw string rows.
package com.erp.integration.parse;

import java.util.List;

public record ParsedSheet(String name, List<String> headers, List<List<String>> rows) {
}
