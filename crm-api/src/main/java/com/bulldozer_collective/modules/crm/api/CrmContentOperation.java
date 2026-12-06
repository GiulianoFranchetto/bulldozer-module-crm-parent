package com.bulldozer_collective.modules.crm.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * One change to a landing page's content, as in JSON Patch (RFC 6902).
 *
 * @param path  a JSON Pointer (RFC 6901) into the page's content, starting with {@code /layoutSections} or
 *              {@code /widgets}, e.g. {@code /widgets/hero/body/title}.
 * @param value the value to add or replace with; ignored by a removal.
 */
public record CrmContentOperation(@NonNull @NotNull CrmContentOperationType op,
                                  @NonNull @NotBlank @Size(max = CrmConstraints.SHORT_TEXT) String path,
                                  @Nullable Object value) {
}
