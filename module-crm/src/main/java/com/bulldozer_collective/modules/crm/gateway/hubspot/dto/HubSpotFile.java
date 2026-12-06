package com.bulldozer_collective.modules.crm.gateway.hubspot.dto;

import org.jspecify.annotations.Nullable;

/** A file of HubSpot's file manager, as its upload answers it. */
public record HubSpotFile(@Nullable String id,
                          @Nullable String name,
                          @Nullable String extension,
                          @Nullable String url) {
}
