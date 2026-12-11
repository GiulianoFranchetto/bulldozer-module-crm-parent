package com.bulldozer_collective.modules.crm.sensitive.services;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.RecordComponent;

/** Reads the components of the parameter records generically, so a field added later is covered without a rule. */
final class RecordFields {

    private RecordFields() {
    }

    /** The value of the component {@code name}, or null when the record has none by that name. */
    static @Nullable Object component(@NonNull Record value, @NonNull String name) {
        for (var component : value.getClass().getRecordComponents()) {
            if (component.getName().equals(name)) {
                return read(value, component);
            }
        }
        return null;
    }

    static @Nullable Object read(@NonNull Record value, @NonNull RecordComponent component) {
        try {
            return component.getAccessor().invoke(value);
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException("Cannot read " + component.getName(), e);
        }
    }
}
