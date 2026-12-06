package com.bulldozer_collective.modules.crm.api;

import org.jspecify.annotations.NonNull;

/**
 * A file in the CRM's file manager.
 *
 * @param url its public address, to use in a landing page's content.
 */
public record CrmFile(@NonNull String id, @NonNull String name, @NonNull String url) {
}
