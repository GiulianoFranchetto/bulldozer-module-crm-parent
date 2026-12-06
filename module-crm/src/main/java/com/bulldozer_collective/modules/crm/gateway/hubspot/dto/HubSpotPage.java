package com.bulldozer_collective.modules.crm.gateway.hubspot.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import org.jspecify.annotations.Nullable;

import java.util.Map;

/**
 * A landing page of HubSpot's pages API. Dates are ISO-8601 strings.
 *
 * <p>The {@code 2026-09} reference names {@code created}, {@code updated} and {@code currentlyPublished}, but HubSpot
 * answers {@code createdAt}, {@code updatedAt} and {@code published} (checked on a live portal, 2026-12-06): both are
 * read.
 */
public record HubSpotPage(@Nullable String id,
                          @Nullable String name,
                          @Nullable String slug,
                          @Nullable String domain,
                          @Nullable String url,
                          @Nullable String htmlTitle,
                          @Nullable String metaDescription,
                          @Nullable String language,
                          @Nullable String templatePath,
                          @Nullable String currentState,
                          @JsonAlias("published") @Nullable Boolean currentlyPublished,
                          @Nullable String publishDate,
                          @JsonAlias("createdAt") @Nullable String created,
                          @JsonAlias("updatedAt") @Nullable String updated,
                          @Nullable Map<String, Object> layoutSections,
                          @Nullable Map<String, Object> widgets) {
}
