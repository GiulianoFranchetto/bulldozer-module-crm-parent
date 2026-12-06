package com.bulldozer_collective.modules.crm.gateway.hubspot;

import com.bulldozer_collective.modules.crm.activities.services.CreateCrmActivityBuilder;
import com.bulldozer_collective.modules.crm.api.CrmActivityType;
import com.bulldozer_collective.modules.crm.api.CrmLeadStage;
import com.bulldozer_collective.modules.crm.api.CrmObjectType;
import com.bulldozer_collective.modules.crm.api.CrmPropertyFieldType;
import com.bulldozer_collective.modules.crm.contacts.services.SaveCrmContactBuilder;
import com.bulldozer_collective.modules.crm.containers.services.CreateCrmPropertyBuilder;
import com.bulldozer_collective.modules.crm.deals.services.SaveCrmDealBuilder;
import com.bulldozer_collective.modules.crm.gateway.CrmStageWrite;
import com.bulldozer_collective.modules.crm.gateway.hubspot.dto.HubSpotObject;
import com.bulldozer_collective.modules.crm.leads.services.CreateCrmLeadBuilder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HubSpotMapperTest {

    @Test
    @DisplayName("a deal carries its pipeline and every property read with it, null values included")
    void dealKeepsPipelineAndRawProperties() {
        var properties = new HashMap<String, String>();
        properties.put("dealname", "Acme");
        properties.put("amount", "1200.50");
        properties.put("closedate", "2026-11-30T00:00:00Z");
        properties.put("pipeline", "default");
        properties.put("bdz_stage", "signed");
        properties.put("deal_currency_code", null);

        var record = HubSpotMapper.deal(new HubSpotObject("7", properties, null, null));

        assertThat(record.containerRemoteId()).isEqualTo("default");
        assertThat(record.item().amount()).isEqualByComparingTo(new BigDecimal("1200.50"));
        assertThat(record.item().closeDate()).isEqualTo(Instant.parse("2026-11-30T00:00:00Z"));
        assertThat(record.item().stage()).isNull();
        assertThat(record.item().containerId()).isNull();
        assertThat(record.properties()).containsEntry("bdz_stage", "signed");
    }

    @Test
    @DisplayName("a company carries exactly the properties the caller named, in its order, null when left empty")
    void companyRequestedProperties() {
        var properties = new HashMap<String, String>();
        properties.put("name", "Acme");
        properties.put("lifecyclestage", "customer");
        properties.put("hs_lead_status", null);

        var company = HubSpotMapper.company(new HubSpotObject("9", properties, null, null),
                List.of("hs_lead_status", "lifecyclestage", "bdz_segment"));

        assertThat(company.name()).isEqualTo("Acme");
        assertThat(company.properties().keySet())
                .containsExactly("hs_lead_status", "lifecyclestage", "bdz_segment");
        assertThat(company.properties()).containsEntry("lifecyclestage", "customer")
                .containsEntry("hs_lead_status", null).containsEntry("bdz_segment", null);
    }

    @Test
    @DisplayName("a record read without named properties carries an empty map")
    void noRequestedProperties() {
        var contact = HubSpotMapper.contact(new HubSpotObject("51", Map.of("lifecyclestage", "lead"), null, null));

        assertThat(contact.properties()).isEmpty();
    }

    @Test
    @DisplayName("a contact carries its last website visit and last marketing e-mail open and click, null when absent")
    void contactEngagement() {
        var properties = new HashMap<String, String>();
        properties.put(HubSpotMapper.CONTACT_LAST_VISIT, "2026-11-15T14:37:00Z");
        properties.put(HubSpotMapper.CONTACT_LAST_EMAIL_OPEN, "1763227680000");

        var contact = HubSpotMapper.contact(new HubSpotObject("51", properties, null, null));

        assertThat(contact.lastVisitAt()).isEqualTo(Instant.parse("2026-11-15T14:37:00Z"));
        assertThat(contact.lastEmailOpenAt()).isEqualTo(Instant.ofEpochMilli(1763227680000L));
        assertThat(contact.lastEmailClickAt()).isNull();
        assertThat(HubSpotMapper.CONTACT_PROPERTIES).contains(HubSpotMapper.CONTACT_LAST_VISIT,
                HubSpotMapper.CONTACT_LAST_EMAIL_OPEN, HubSpotMapper.CONTACT_LAST_EMAIL_CLICK);
    }

    @Test
    @DisplayName("a contact's legal basis is written to hs_legal_basis, and nothing when absent")
    void contactLegalBasis() {
        var withBasis = HubSpotMapper.contact(SaveCrmContactBuilder.builder()
                .email("a@b.c").legalBasis("Legitimate interest – prospect/lead").build());
        var without = HubSpotMapper.contact(SaveCrmContactBuilder.builder().email("a@b.c").build());

        assertThat(withBasis).containsEntry("hs_legal_basis", "Legitimate interest – prospect/lead");
        assertThat(without).doesNotContainKey("hs_legal_basis");
        assertThat(SaveCrmContactBuilder.builder().legalBasis("x").build().isEmpty()).isTrue();
    }

    @Test
    @DisplayName("an unparsable amount or date reads as null rather than failing the whole listing")
    void lenientParsing() {
        var properties = new HashMap<String, String>();
        properties.put("amount", "n/a");
        properties.put("closedate", "1764460800000");

        var deal = HubSpotMapper.deal(new HubSpotObject("7", properties, null, null)).item();

        assertThat(deal.amount()).isNull();
        assertThat(deal.closeDate()).isEqualTo(Instant.ofEpochMilli(1764460800000L));
        assertThat(HubSpotMapper.instant("yesterday")).isNull();
    }

    @Test
    @DisplayName("a deal is created in its container's pipeline with every stage value; an update never touches the pipeline")
    void dealWrite() {
        var deal = SaveCrmDealBuilder.builder().name("Acme").amount(new BigDecimal("10")).build();
        var stages = List.of(new CrmStageWrite("bdz_stage", "signed"), new CrmStageWrite("dealstage", "123"));

        assertThat(HubSpotMapper.deal(deal, "default", stages))
                .containsOnlyKeys("dealname", "amount", "pipeline", "bdz_stage", "dealstage")
                .containsEntry("pipeline", "default")
                .containsEntry("dealstage", "123");
        assertThat(HubSpotMapper.deal(deal, null, List.of())).containsOnlyKeys("dealname", "amount");
    }

    @Test
    @DisplayName("a lead carries its pipeline and its name, type and stage source")
    void leadReadAndWrite() {
        var record = HubSpotMapper.lead(new HubSpotObject("9",
                Map.of("hs_lead_name", "Jane", "hs_lead_type", "NEW_BUSINESS", "hs_pipeline", "lead-pipeline"),
                null, null));
        assertThat(record.containerRemoteId()).isEqualTo("lead-pipeline");
        assertThat(record.item().name()).isEqualTo("Jane");
        assertThat(record.item().type()).isEqualTo("NEW_BUSINESS");

        var lead = CreateCrmLeadBuilder.builder()
                .name("Jane").contactId("42").stage(CrmLeadStage.CRM_LEAD_STAGE_NEW).build();
        assertThat(HubSpotMapper.lead(lead, "lead-pipeline", List.of(new CrmStageWrite("hs_pipeline_stage", "new"))))
                .containsOnlyKeys("hs_lead_name", "hs_pipeline", "hs_pipeline_stage");
    }

    @Test
    @DisplayName("a note has neither title nor status in HubSpot: sending one is refused")
    void noteRejectsTitle() {
        var note = CreateCrmActivityBuilder.builder()
                .type(CrmActivityType.CRM_ACTIVITY_TYPE_NOTE)
                .timestamp(Instant.parse("2026-10-09T10:00:00Z"))
                .title("Call recap")
                .associations(List.of())
                .build();

        assertThatThrownBy(() -> HubSpotMapper.activity(note)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("an activity write always carries hs_timestamp, the only property HubSpot requires")
    void activityWrite() {
        var task = CreateCrmActivityBuilder.builder()
                .type(CrmActivityType.CRM_ACTIVITY_TYPE_TASK)
                .timestamp(Instant.parse("2026-10-09T10:00:00Z"))
                .title("Send the quote")
                .status("NOT_STARTED")
                .associations(List.of())
                .build();

        assertThat(HubSpotMapper.activity(task))
                .containsEntry("hs_timestamp", "2026-10-09T10:00:00Z")
                .containsEntry("hs_task_subject", "Send the quote")
                .containsEntry("hs_task_status", "NOT_STARTED");
    }

    @Test
    @DisplayName("a dropdown property is created as an enumeration, its options numbered in the order given")
    void selectPropertyBody() {
        var body = HubSpotMapper.property(propertyBuilder(CrmPropertyFieldType.CRM_PROPERTY_FIELD_TYPE_SELECT, List.of(
                new CreateCrmPropertyBuilder.Option("Lemlist", "lemlist"),
                new CreateCrmPropertyBuilder.Option("Instantly", "instantly"))));

        assertThat(body).containsEntry("name", "bdz_lead_source")
                .containsEntry("groupName", "contactinformation")
                .containsEntry("type", "enumeration")
                .containsEntry("fieldType", "select")
                .doesNotContainKey("description");
        assertThat(body.get("options")).isEqualTo(List.of(
                Map.of("label", "Lemlist", "value", "lemlist", "displayOrder", 0, "hidden", false),
                Map.of("label", "Instantly", "value", "instantly", "displayOrder", 1, "hidden", false)));
    }

    @Test
    @DisplayName("a checkbox property is a HubSpot bool, sent without options")
    void checkboxPropertyBody() {
        var body = HubSpotMapper.property(propertyBuilder(CrmPropertyFieldType.CRM_PROPERTY_FIELD_TYPE_CHECKBOX, List.of()));

        assertThat(body).containsEntry("type", "bool")
                .containsEntry("fieldType", "booleancheckbox")
                .doesNotContainKey("options");
    }

    private static CreateCrmPropertyBuilder propertyBuilder(CrmPropertyFieldType fieldType,
                                                            List<CreateCrmPropertyBuilder.Option> options) {
        return CreateCrmPropertyBuilder.builder()
                .objectType(CrmObjectType.CRM_OBJECT_TYPE_CONTACT)
                .name("bdz_lead_source")
                .label("Lead source")
                .groupName("contactinformation")
                .fieldType(fieldType)
                .options(options)
                .build();
    }
}
