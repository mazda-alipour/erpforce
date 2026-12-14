// ProfileBasedFileAdapter: generic-file adapter bound to one named product's mapping profile.
package com.erp.integration.adapter;

import com.erp.integration.canonical.CanonicalSchema;
import com.erp.integration.canonical.CanonicalSchemas;
import com.erp.integration.mapping.MappingApplier;
import com.erp.integration.mapping.MappingProfile;
import com.erp.integration.normalize.TextNormalizer;
import com.erp.integration.parse.ParsedSheet;

public class ProfileBasedFileAdapter implements com.erp.integration.adapter.ImportAdapter {

    private final ImportProfile profile;
    private final MappingApplier applier = new MappingApplier();

    public ProfileBasedFileAdapter(ImportProfile profile) {
        this.profile = profile;
    }

    @Override
    public String code() {
        return profile.code();
    }

    @Override
    public String displayName() {
        return profile.displayName();
    }

    @Override
    public boolean detect(String filename, ParsedSheet sheet) {
        if (filename != null) {
            String lower = filename.toLowerCase();
            for (String hint : profile.filenameHints()) {
                if (lower.contains(hint.toLowerCase())) {
                    return true;
                }
            }
        }
        if (sheet != null && sheet.headers() != null) {
            var normalizedHeaders = sheet.headers().stream().map(TextNormalizer::normalize).toList();
            return profile.headerHints().stream()
                    .allMatch(hint -> normalizedHeaders.contains(TextNormalizer.normalize(hint)));
        }
        return false;
    }

    @Override
    public MappingApplier.MappingReport mapAndValidate(MappingApplier.ParsedTable table,
                                                       MappingProfile ignoredProfile,
                                                       CanonicalSchema ignoredSchema) {
        MappingProfile profileMapping = profile.toMappingProfile();
        CanonicalSchema schema = CanonicalSchemas.forType(profileMapping.entityType());
        return applier.apply(table, profileMapping, schema);
    }

    public ImportProfile profile() {
        return profile;
    }
}
