// TabularParser: reads a file into sheets of normalized string cells.
package com.erp.integration.parse;

import java.io.InputStream;
import java.util.List;

public interface TabularParser {

    boolean supports(String filename);

    List<ParsedSheet> parse(InputStream content, String filename);
}
