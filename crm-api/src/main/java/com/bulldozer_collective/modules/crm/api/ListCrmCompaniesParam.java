package com.bulldozer_collective.modules.crm.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * {@code q} is a full-text search on the CRM's searchable properties; {@code associatedType} + {@code associatedId}
 * restrict the listing to the records associated with that one. Both go through the CRM's search, which indexes
 * a write with a few seconds' delay. {@code limit} is nullable and defaulted: an absent parameter must give the
 * first page, not a {@code 400}.
 *
 * <p>{@code properties} names CRM properties to read on top of the record's own fields, as
 * {@code bdzListCrmProperties} gives them ({@code lifecyclestage}, {@code hs_lead_status}): they come back in the
 * record's {@code properties}.
 *
 * <p>The repeatable {@code filter} parameter is not a field: bound into a list, a single value would be split on
 * its commas, the very separator of an {@code IN}'s values. The controller reads it raw — see
 * {@code CrmPropertyFilter}.
 */
public record ListCrmCompaniesParam(@Nullable @Size(max = 3000) String q,
        @Nullable CrmObjectType associatedType,
        @Nullable @Size(max = CrmConstraints.SHORT_TEXT) String associatedId,
        @Nullable @Size(max = 4096) String cursor,
        @Nullable @Min(1) @Max(CrmConstraints.MAX_LIMIT) Integer limit,
        @Nullable @Size(max = CrmConstraints.MAX_READ_PROPERTIES) List<@Pattern(regexp = CrmConstraints.PROPERTY_NAME,
                message = CrmConstraints.PROPERTY_NAME_MESSAGE) String> properties) {

    public ListCrmCompaniesParam {
        limit = limit == null ? CrmConstraints.DEFAULT_LIMIT : limit;
        properties = properties == null ? List.of() : properties;
    }
}
