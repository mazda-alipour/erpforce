// ProfileAdapterLoader: discovers every classpath profile JSON and builds its adapter at boot.
package com.erp.integration.adapter;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Component;

@Component
public class ProfileAdapterLoader {

    private final List<ProfileBasedFileAdapter> adapters = new ArrayList<>();

    public ProfileAdapterLoader(ResourcePatternResolver resolver, ObjectMapper mapper) throws IOException {
        Resource[] resources = resolver.getResources(ResourcePatternResolver.CLASSPATH_ALL_URL_PREFIX + "profiles/*.json");
        for (Resource resource : resources) {
            ImportProfile profile = mapper.readValue(resource.getInputStream(), ImportProfile.class);
            adapters.add(new ProfileBasedFileAdapter(profile));
        }
    }

    public List<ProfileBasedFileAdapter> adapters() {
        return List.copyOf(adapters);
    }
}
