package com.bulldozer_collective.modules.crm.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * Only the non-null fields are written; at least one is required.
 *
 * @param content           the page's whole content (HubSpot {@code layoutSections} / {@code widgets}), replacing it.
 * @param contentOperations changes applied to the page's current content, in order: the rest of it is kept. Not with
 *                          {@code content}.
 */
public record UpdateCrmLandingPageRequest(@Nullable @Size(max = CrmConstraints.SHORT_TEXT) String name,
                                          @Nullable @Size(max = CrmConstraints.SHORT_TEXT) String slug,
                                          @Nullable @Size(max = CrmConstraints.SHORT_TEXT) String domain,
                                          @Nullable @Size(max = CrmConstraints.SHORT_TEXT) String htmlTitle,
                                          @Nullable @Size(max = CrmConstraints.SHORT_TEXT) String metaDescription,
                                          @Nullable @Size(max = CrmConstraints.LANGUAGE) String language,
                                          @Nullable Map<String, Object> content,
                                          @Nullable @Size(min = 1, max = CrmConstraints.MAX_CONTENT_OPERATIONS)
                                          List<@Valid CrmContentOperation> contentOperations) {
}
