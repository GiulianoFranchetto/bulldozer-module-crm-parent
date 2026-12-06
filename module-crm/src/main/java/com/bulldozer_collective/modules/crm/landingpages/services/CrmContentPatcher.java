package com.bulldozer_collective.modules.crm.landingpages.services;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Applies JSON Patch (RFC 6902) operations to a landing page's content, so a caller changes one block without sending
 * the whole page back. Works on a copy: the content given is never modified, and a failing operation leaves nothing
 * half-applied. Which parts a page's content may hold is the gateway's to check, when it writes the result.
 */
final class CrmContentPatcher {

    private CrmContentPatcher() {
    }

    static @NonNull Map<String, Object> apply(@NonNull Map<String, Object> content,
                                              @NonNull List<SaveCrmLandingPageBuilder.ContentOperation> operations) {
        @SuppressWarnings("unchecked")
        var copy = (Map<String, Object>) deepCopy(content);
        for (int i = 0; i < operations.size(); i++) {
            var operation = operations.get(i);
            try {
                apply(copy, operation);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("contentOperations[%d] (%s %s): %s"
                        .formatted(i, operation.op(), operation.path(), e.getMessage()));
            }
        }
        return copy;
    }

    private static void apply(@NonNull Map<String, Object> content,
                              SaveCrmLandingPageBuilder.@NonNull ContentOperation operation) {
        var tokens = tokens(operation.path());
        if (tokens.size() < 2) {
            throw new IllegalArgumentException("the path must point inside a part of the content, e.g. /widgets/<name>");
        }
        // A part HubSpot left out of the page (no widgets on a drag-and-drop page) is an empty object to add into.
        var parent = content.computeIfAbsent(tokens.get(0), key -> new LinkedHashMap<String, Object>());
        for (var token : tokens.subList(1, tokens.size() - 1)) {
            parent = child(parent, token);
        }
        var last = tokens.get(tokens.size() - 1);
        switch (operation.op()) {
            case CRM_CONTENT_OPERATION_TYPE_ADD -> add(parent, last, deepCopy(operation.value()));
            case CRM_CONTENT_OPERATION_TYPE_REPLACE -> replace(parent, last, deepCopy(operation.value()));
            case CRM_CONTENT_OPERATION_TYPE_REMOVE -> remove(parent, last);
        }
    }

    /** RFC 6901: split on {@code /}, then {@code ~1} is a {@code /} and {@code ~0} a {@code ~}. */
    private static List<String> tokens(@NonNull String path) {
        if (!path.startsWith("/")) {
            throw new IllegalArgumentException("the path must start with '/'");
        }
        var tokens = new ArrayList<String>();
        for (var token : path.substring(1).split("/", -1)) {
            tokens.add(token.replace("~1", "/").replace("~0", "~"));
        }
        return tokens;
    }

    private static Object child(@Nullable Object parent, @NonNull String token) {
        if (parent instanceof Map<?, ?> map) {
            if (!map.containsKey(token)) {
                throw new IllegalArgumentException("no '%s' in the content".formatted(token));
            }
            return map.get(token);
        }
        if (parent instanceof List<?> list) {
            return list.get(index(list, token, false));
        }
        throw new IllegalArgumentException("'%s' is under a value that is neither an object nor an array".formatted(token));
    }

    @SuppressWarnings("unchecked")
    private static void add(@Nullable Object parent, @NonNull String token, @Nullable Object value) {
        if (parent instanceof Map<?, ?> map) {
            ((Map<String, Object>) map).put(token, value);
        } else if (parent instanceof List<?> list) {
            var index = "-".equals(token) ? list.size() : index(list, token, true);
            ((List<Object>) list).add(index, value);
        } else {
            throw new IllegalArgumentException("'%s' is under a value that is neither an object nor an array".formatted(token));
        }
    }

    @SuppressWarnings("unchecked")
    private static void replace(@Nullable Object parent, @NonNull String token, @Nullable Object value) {
        if (parent instanceof Map<?, ?> map) {
            if (!map.containsKey(token)) {
                throw new IllegalArgumentException("no '%s' to replace; use an add".formatted(token));
            }
            ((Map<String, Object>) map).put(token, value);
        } else if (parent instanceof List<?> list) {
            ((List<Object>) list).set(index(list, token, false), value);
        } else {
            throw new IllegalArgumentException("'%s' is under a value that is neither an object nor an array".formatted(token));
        }
    }

    private static void remove(@Nullable Object parent, @NonNull String token) {
        if (parent instanceof Map<?, ?> map) {
            if (!map.containsKey(token)) {
                throw new IllegalArgumentException("no '%s' to remove".formatted(token));
            }
            map.remove(token);
        } else if (parent instanceof List<?> list) {
            list.remove(index(list, token, false));
        } else {
            throw new IllegalArgumentException("'%s' is under a value that is neither an object nor an array".formatted(token));
        }
    }

    /** @param insert whether the index may be the array's size (an add at the end). */
    private static int index(@NonNull List<?> list, @NonNull String token, boolean insert) {
        int index;
        try {
            index = Integer.parseInt(token);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("'%s' is not an index of an array".formatted(token));
        }
        var max = insert ? list.size() : list.size() - 1;
        if (index < 0 || index > max) {
            throw new IllegalArgumentException("index %d is outside an array of %d".formatted(index, list.size()));
        }
        return index;
    }

    private static @Nullable Object deepCopy(@Nullable Object value) {
        if (value instanceof Map<?, ?> map) {
            var copy = new LinkedHashMap<String, Object>();
            map.forEach((key, item) -> copy.put(String.valueOf(key), deepCopy(item)));
            return copy;
        }
        if (value instanceof List<?> list) {
            var copy = new ArrayList<Object>(list.size());
            list.forEach(item -> copy.add(deepCopy(item)));
            return copy;
        }
        return value;
    }
}
