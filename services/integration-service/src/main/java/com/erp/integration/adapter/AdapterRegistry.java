// AdapterRegistry: resolves import adapters - named product profiles first, then generic fallbacks.
package com.erp.integration.adapter;

import com.erp.integration.parse.ParsedSheet;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class AdapterRegistry {

    private final List<ImportAdapter> genericAdapters;
    private final ProfileAdapterLoader profileLoader;

    public AdapterRegistry(List<ImportAdapter> genericAdapters, ProfileAdapterLoader profileLoader) {
        this.genericAdapters = genericAdapters;
        this.profileLoader = profileLoader;
    }

    public AdapterRegistry(List<ImportAdapter> genericAdapters) {
        this(genericAdapters, emptyProfileLoader());
    }

    private static ProfileAdapterLoader emptyProfileLoader() {
        try {
            return new ProfileAdapterLoader(
                    new org.springframework.core.io.support.PathMatchingResourcePatternResolver(),
                    new com.fasterxml.jackson.databind.ObjectMapper());
        } catch (java.io.IOException exc) {
            throw new IllegalStateException(exc);
        }
    }

    public List<ImportAdapter> all() {
        List<ImportAdapter> combined = new ArrayList<>(profileLoader.adapters());
        combined.addAll(genericAdapters);
        return combined;
    }

    public Optional<ImportAdapter> byCode(String code) {
        return all().stream().filter(adapter -> adapter.code().equals(code)).findFirst();
    }

    public Optional<ImportAdapter> detect(String filename, ParsedSheet sheet) {
        for (ImportAdapter adapter : profileLoader.adapters()) {
            if (adapter.detect(filename, sheet)) {
                return Optional.of(adapter);
            }
        }
        for (ImportAdapter adapter : genericAdapters) {
            if (adapter.detect(filename, sheet)) {
                return Optional.of(adapter);
            }
        }
        return Optional.empty();
    }
}
