package com.bulldozer_collective.modules.crm.gateway;

import com.bulldozer_collective.modules.crm.api.CrmConstraints;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/**
 * A condition on one CRM property, as a listing's {@code filter} parameter writes it:
 * {@code property:OPERATOR[:value1,value2]} — e.g. {@code lifecyclestage:NOT_IN:customer,evangelist}. Only the first
 * two colons separate, so a value may hold one; commas separate the values of {@code IN} / {@code NOT_IN}.
 *
 * @param values one for {@code EQ} / {@code NEQ}, one or more for {@code IN} / {@code NOT_IN}, none otherwise.
 */
public record CrmPropertyFilter(@NonNull String property, @NonNull Operator operator, @NonNull List<String> values) {

    private static final int MAX_LENGTH = 3000;
    private static final Pattern PROPERTY_NAME = Pattern.compile(CrmConstraints.PROPERTY_NAME);

    /** HubSpot's search operators, under their HubSpot names. */
    public enum Operator {
        EQ, NEQ, IN, NOT_IN, HAS_PROPERTY, NOT_HAS_PROPERTY;

        boolean single() {
            return this == EQ || this == NEQ;
        }

        boolean valueless() {
            return this == HAS_PROPERTY || this == NOT_HAS_PROPERTY;
        }
    }

    public CrmPropertyFilter {
        values = List.copyOf(values);
    }

    /**
     * @param filters the raw values of the repeatable {@code filter} query parameter, as the request holds them.
     * @throws IllegalArgumentException when there are too many, or one is malformed: a {@code 400}.
     */
    public static @NonNull List<CrmPropertyFilter> parseAll(@Nullable String[] filters) {
        if (filters == null) {
            return List.of();
        }
        if (filters.length > CrmConstraints.MAX_PROPERTY_FILTERS) {
            throw new IllegalArgumentException(
                    "at most %d filters, got %d".formatted(CrmConstraints.MAX_PROPERTY_FILTERS, filters.length));
        }
        return Arrays.stream(filters).map(CrmPropertyFilter::parse).toList();
    }

    /**
     * @throws IllegalArgumentException when the filter is malformed: a {@code 400} naming its property, never its
     *                                  values — the message is logged, and a value may be an e-mail or a name.
     */
    public static @NonNull CrmPropertyFilter parse(@NonNull String filter) {
        if (filter.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("a filter is longer than " + MAX_LENGTH + " characters");
        }
        var parts = filter.split(":", 3);
        if (parts.length < 2 || !PROPERTY_NAME.matcher(parts[0]).matches()) {
            throw new IllegalArgumentException(
                    "a filter must read property:OPERATOR[:values], the property as its internal name");
        }
        var property = parts[0];
        Operator operator;
        try {
            operator = Operator.valueOf(parts[1]);
        } catch (IllegalArgumentException e) {
            throw invalid(property, "the operator must be one of " + Arrays.toString(Operator.values()));
        }

        var values = parts.length == 3 && !parts[2].isEmpty()
                ? (operator.single() ? List.of(parts[2]) : List.of(parts[2].split(",", -1)))
                : List.<String>of();
        if (values.stream().anyMatch(String::isBlank)) {
            throw invalid(property, "a value is empty");
        }
        if (operator.valueless() && !values.isEmpty()) {
            throw invalid(property, operator + " takes no value");
        }
        if (!operator.valueless() && values.isEmpty()) {
            throw invalid(property, operator + " needs a value");
        }
        return new CrmPropertyFilter(property, operator, values);
    }

    private static IllegalArgumentException invalid(@NonNull String property, @NonNull String reason) {
        return new IllegalArgumentException("filter on '%s': %s".formatted(property, reason));
    }
}
