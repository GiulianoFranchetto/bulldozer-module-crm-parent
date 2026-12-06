package com.bulldozer_collective.modules.crm.landingpages.services;

import com.bulldozer_collective.modules.crm.api.CrmContentOperationType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.bulldozer_collective.modules.crm.api.CrmContentOperationType.CRM_CONTENT_OPERATION_TYPE_ADD;
import static com.bulldozer_collective.modules.crm.api.CrmContentOperationType.CRM_CONTENT_OPERATION_TYPE_REMOVE;
import static com.bulldozer_collective.modules.crm.api.CrmContentOperationType.CRM_CONTENT_OPERATION_TYPE_REPLACE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** One block changes, the rest of the page is kept, and a failure leaves the page as it was. */
class CrmContentPatcherTest {

    @Test
    @DisplayName("a replace in a widget changes that value only")
    void replaceInWidget() {
        var result = CrmContentPatcher.apply(content(),
                List.of(op(CRM_CONTENT_OPERATION_TYPE_REPLACE, "/widgets/hero/body/title", "Nouveau")));

        assertThat(path(result, "widgets", "hero", "body")).isEqualTo(Map.of("title", "Nouveau", "cta", "Go"));
        assertThat(result.get("layoutSections")).isEqualTo(content().get("layoutSections"));
    }

    @Test
    @DisplayName("an array is reached by index, and '-' adds at its end")
    void arrays() {
        var result = CrmContentPatcher.apply(content(), List.of(
                op(CRM_CONTENT_OPERATION_TYPE_REPLACE, "/layoutSections/dnd/rows/0/text", "B"),
                op(CRM_CONTENT_OPERATION_TYPE_ADD, "/layoutSections/dnd/rows/-", Map.of("text", "C"))));

        assertThat(path(result, "layoutSections", "dnd", "rows"))
                .isEqualTo(List.of(Map.of("text", "B"), Map.of("text", "C")));
    }

    @Test
    @DisplayName("a remove drops the key; a '~1' in the path stands for a '/'")
    void removeAndEscape() {
        var result = CrmContentPatcher.apply(content(), List.of(
                op(CRM_CONTENT_OPERATION_TYPE_ADD, "/widgets/a~1b", "x"),
                op(CRM_CONTENT_OPERATION_TYPE_REMOVE, "/widgets/hero/body/cta", null)));

        assertThat(((Map<?, ?>) path(result, "widgets")).containsKey("a/b")).isTrue();
        assertThat(path(result, "widgets", "hero", "body")).isEqualTo(Map.of("title", "Old"));
    }

    @Test
    @DisplayName("an add into a part the page lacks creates it")
    void missingPart() {
        var result = CrmContentPatcher.apply(Map.of("layoutSections", Map.of()),
                List.of(op(CRM_CONTENT_OPERATION_TYPE_ADD, "/widgets/hero", Map.of("body", Map.of()))));

        assertThat(((Map<?, ?>) path(result, "widgets")).containsKey("hero")).isTrue();
    }

    @Test
    @DisplayName("an unknown path is refused, naming the operation, and the content given is untouched")
    void unknownPath() {
        var content = content();

        assertThatThrownBy(() -> CrmContentPatcher.apply(content, List.of(
                op(CRM_CONTENT_OPERATION_TYPE_REPLACE, "/widgets/hero/body/title", "Nouveau"),
                op(CRM_CONTENT_OPERATION_TYPE_REPLACE, "/widgets/footer/body/text", "x"))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("contentOperations[1]")
                .hasMessageContaining("'footer'");
        assertThat(content).isEqualTo(content());
    }

    @Test
    @DisplayName("an index outside the array and a path without a part are refused")
    void badPaths() {
        assertThatThrownBy(() -> CrmContentPatcher.apply(content(),
                List.of(op(CRM_CONTENT_OPERATION_TYPE_REPLACE, "/layoutSections/dnd/rows/3/text", "x"))))
                .hasMessageContaining("outside an array of 1");
        assertThatThrownBy(() -> CrmContentPatcher.apply(content(),
                List.of(op(CRM_CONTENT_OPERATION_TYPE_REPLACE, "/widgets", Map.of()))))
                .hasMessageContaining("inside a part");
    }

    private static SaveCrmLandingPageBuilder.ContentOperation op(CrmContentOperationType type, String path, Object value) {
        return new SaveCrmLandingPageBuilder.ContentOperation(type, path, value);
    }

    /** Mutable, as Jackson builds it. */
    private static Map<String, Object> content() {
        var body = new LinkedHashMap<String, Object>(Map.of("title", "Old", "cta", "Go"));
        var rows = new ArrayList<Object>(List.of(new LinkedHashMap<>(Map.of("text", "A"))));
        var content = new LinkedHashMap<String, Object>();
        content.put("widgets", new LinkedHashMap<>(Map.of("hero", new LinkedHashMap<>(Map.of("body", body)))));
        content.put("layoutSections", new LinkedHashMap<>(Map.of("dnd", new LinkedHashMap<>(Map.of("rows", rows)))));
        return content;
    }

    private static Object path(Map<String, Object> content, String... keys) {
        Object current = content;
        for (var key : keys) {
            current = ((Map<?, ?>) current).get(key);
        }
        return current;
    }
}
