package com.bulldozer_collective.modules.crm.gateway;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CrmPropertyFilterTest {

    @Test
    @DisplayName("IN and NOT_IN split their values on commas")
    void listOperators() {
        var filter = CrmPropertyFilter.parse("lifecyclestage:NOT_IN:customer,evangelist");

        assertThat(filter.property()).isEqualTo("lifecyclestage");
        assertThat(filter.operator()).isEqualTo(CrmPropertyFilter.Operator.NOT_IN);
        assertThat(filter.values()).containsExactly("customer", "evangelist");
    }

    @Test
    @DisplayName("EQ keeps its value whole, colons and commas included")
    void singleValue() {
        assertThat(CrmPropertyFilter.parse("website:EQ:https://acme.com/a,b").values())
                .containsExactly("https://acme.com/a,b");
    }

    @Test
    @DisplayName("HAS_PROPERTY takes no value")
    void presence() {
        var filter = CrmPropertyFilter.parse("hs_lead_status:HAS_PROPERTY");

        assertThat(filter.operator()).isEqualTo(CrmPropertyFilter.Operator.HAS_PROPERTY);
        assertThat(filter.values()).isEmpty();
    }

    @Test
    @DisplayName("the raw filter values are parsed whole, at most four")
    void parseAll() {
        assertThat(CrmPropertyFilter.parseAll(null)).isEmpty();
        assertThat(CrmPropertyFilter.parseAll(new String[]{"lifecyclestage:IN:lead,customer", "country:EQ:France"}))
                .extracting(CrmPropertyFilter::property).containsExactly("lifecyclestage", "country");
        assertThatThrownBy(() -> CrmPropertyFilter.parseAll(new String[]{"a:HAS_PROPERTY", "b:HAS_PROPERTY",
                "c:HAS_PROPERTY", "d:HAS_PROPERTY", "e:HAS_PROPERTY"}))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at most 4");
    }

    @ParameterizedTest
    @ValueSource(strings = {"lifecyclestage", "lifecyclestage:LIKE:customer", "life-cycle:EQ:customer",
            ":EQ:customer", "lifecyclestage:EQ", "lifecyclestage:IN:", "lifecyclestage:IN:customer,,lead",
            "hs_lead_status:HAS_PROPERTY:open", "lifecyclestage:eq:customer"})
    @DisplayName("a malformed filter is refused")
    void malformed(String filter) {
        assertThatThrownBy(() -> CrmPropertyFilter.parse(filter)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("the refusal names the property, never a value: the message is logged")
    void refusalKeepsValuesOut() {
        assertThatThrownBy(() -> CrmPropertyFilter.parse("email:HAS_PROPERTY:jean@acme.com"))
                .hasMessageContaining("email")
                .hasMessageNotContaining("jean@acme.com");
    }
}
