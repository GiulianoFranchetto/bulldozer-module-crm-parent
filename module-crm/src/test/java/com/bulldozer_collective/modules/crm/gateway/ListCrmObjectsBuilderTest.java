package com.bulldozer_collective.modules.crm.gateway;

import com.bulldozer_collective.modules.crm.api.CrmObjectRef;
import com.bulldozer_collective.modules.crm.api.CrmObjectType;
import com.bulldozer_collective.modules.crm.api.ListCrmCompaniesParam;
import com.bulldozer_collective.modules.crm.api.ListCrmContactsParam;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ListCrmObjectsBuilderTest {

    @Test
    void associationNeedsBothParameters() {
        assertThat(ListCrmObjectsBuilder.association(null, null)).isNull();
        assertThat(ListCrmObjectsBuilder.association(CrmObjectType.CRM_OBJECT_TYPE_DEAL, "12"))
                .isEqualTo(new CrmObjectRef(CrmObjectType.CRM_OBJECT_TYPE_DEAL, "12"));
        assertThatThrownBy(() -> ListCrmObjectsBuilder.association(CrmObjectType.CRM_OBJECT_TYPE_DEAL, " "))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ListCrmObjectsBuilder.association(null, "12"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /** Bug 227: an absent {@code properties} reached the builder's null-checked setter as null. */
    @Test
    void absentPropertiesReachTheBuilderEmpty() {
        var contacts = new ListCrmContactsParam(null, null, null, null, null, null);
        var companies = new ListCrmCompaniesParam(null, null, null, null, null, null);

        assertThat(ListCrmObjectsBuilder.builder().limit(contacts.limit()).properties(contacts.properties())
                .filters(CrmPropertyFilter.parseAll(null)).build().properties()).isEmpty();
        assertThat(ListCrmObjectsBuilder.builder().limit(companies.limit()).properties(companies.properties())
                .filters(CrmPropertyFilter.parseAll(null)).build().properties()).isEmpty();
    }

    @Test
    void searchOnlyWhenFiltered() {
        assertThat(ListCrmObjectsBuilder.builder().limit(20).build().filtered()).isFalse();
        assertThat(ListCrmObjectsBuilder.builder().q(" ").limit(20).build().filtered()).isFalse();
        assertThat(ListCrmObjectsBuilder.builder().q("acme").limit(20).build().filtered()).isTrue();
    }
}
