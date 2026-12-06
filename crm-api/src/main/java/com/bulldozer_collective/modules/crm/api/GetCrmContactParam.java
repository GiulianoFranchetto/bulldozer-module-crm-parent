package com.bulldozer_collective.modules.crm.api;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * @param properties CRM properties to read on top of the contact's own fields, as {@code bdzListCrmProperties} gives
 *                   them: they come back in its {@code properties}.
 */
public record GetCrmContactParam(@Nullable @Size(max = CrmConstraints.MAX_READ_PROPERTIES)
                               List<@Pattern(regexp = CrmConstraints.PROPERTY_NAME,
                                       message = CrmConstraints.PROPERTY_NAME_MESSAGE) String> properties) {
}
