package com.bulldozer_collective.modules.crm.api;

import lombok.Builder;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.Map;

/**
 * A company as read from the CRM. {@code id} is the CRM's own id. {@code properties} holds the CRM properties the
 * caller named, by internal name: one the company leaves empty is absent from the JSON (the module writes no
 * {@code null}), and the map is empty when none was named.
 */
@Builder
public record CrmCompany(@NonNull String id,
                         @Nullable String name,
                         @Nullable String domain,
                         @Nullable String industry,
                         @Nullable String phone,
                         @Nullable String city,
                         @Nullable String country,
                         @Nullable Instant createdAt,
                         @Nullable Instant updatedAt,
                         @NonNull Map<String, @Nullable String> properties) {

    public CrmCompany {
        properties = properties == null ? Map.of() : properties;
    }
}
