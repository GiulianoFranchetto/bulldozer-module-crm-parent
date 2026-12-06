package com.bulldozer_collective.modules.crm.api;

import lombok.Builder;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.Map;

/**
 * A contact as read from the CRM. {@code id} is the CRM's own id. {@code lastVisitAt}, {@code lastEmailOpenAt} and
 * {@code lastEmailClickAt} are the CRM's own tracking of the website and of its marketing e-mails: read only.
 * {@code properties} holds the CRM properties the caller named, by internal name: one the contact leaves empty is
 * absent from the JSON (the module writes no {@code null}), and the map is empty when none was named.
 */
@Builder
public record CrmContact(@NonNull String id,
                         @Nullable String firstName,
                         @Nullable String lastName,
                         @Nullable String email,
                         @Nullable String phone,
                         @Nullable String jobTitle,
                         @Nullable Instant lastVisitAt,
                         @Nullable Instant lastEmailOpenAt,
                         @Nullable Instant lastEmailClickAt,
                         @Nullable Instant createdAt,
                         @Nullable Instant updatedAt,
                         @NonNull Map<String, @Nullable String> properties) {

    public CrmContact {
        properties = properties == null ? Map.of() : properties;
    }
}
