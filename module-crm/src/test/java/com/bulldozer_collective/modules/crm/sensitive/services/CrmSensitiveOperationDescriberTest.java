package com.bulldozer_collective.modules.crm.sensitive.services;

import com.bulldozer_collective.modules.crm.api.CrmContentOperationType;
import com.bulldozer_collective.modules.crm.api.CrmForm;
import com.bulldozer_collective.modules.crm.api.CrmFormField;
import com.bulldozer_collective.modules.crm.api.CrmFormFieldType;
import com.bulldozer_collective.modules.crm.api.CrmFormLegalConsent;
import com.bulldozer_collective.modules.crm.api.CrmFormLegalConsentType;
import com.bulldozer_collective.modules.crm.api.CrmLandingPage;
import com.bulldozer_collective.modules.crm.api.CrmLandingPageState;
import com.bulldozer_collective.modules.crm.api.CrmObjectType;
import com.bulldozer_collective.modules.crm.forms.services.CrmFormSearcher;
import com.bulldozer_collective.modules.crm.forms.services.SaveCrmFormBuilder;
import com.bulldozer_collective.modules.crm.landingpages.services.CrmLandingPageSearcher;
import com.bulldozer_collective.modules.crm.landingpages.services.SaveCrmLandingPageBuilder;
import com.bulldozer_collective.sensitive_operation.SensitiveOperationInvocation;
import com.bulldozer_collective.signatures.api.SignatureConstraints;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.bulldozer_collective.modules.crm.sensitive.services.CrmSensitiveOperationDescriber.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CrmSensitiveOperationDescriberTest {

    private static final UUID CUSTOMER = UUID.randomUUID();
    private static final UUID PROJECT = UUID.randomUUID();
    private static final UUID CONNECTION = UUID.randomUUID();
    private static final String PAGE = "190293844";
    private static final String FORM = "a1b2c3d4-form";

    /** Every piece of a person this test feeds in; none may reach a summary. */
    private static final List<String> PERSON = List.of("Jean", "Dupont", "jean.dupont", "Marie", "Martin",
            "+33 6", "linkedin.com/in/");

    private final CrmLandingPageSearcher landingPages = mock(CrmLandingPageSearcher.class);
    private final CrmFormSearcher forms = mock(CrmFormSearcher.class);

    private final CrmSensitiveOperationDescriber describer = new CrmSensitiveOperationDescriber(this.landingPages,
            this.forms);

    @BeforeEach
    void live() throws Exception {
        when(this.landingPages.get(CUSTOMER, PROJECT, CONNECTION, PAGE)).thenReturn(CrmLandingPage.builder()
                .id(PAGE).name("Offre Q1").domain("www.acme.fr").slug("offre-q1")
                .url("https://www.acme.fr/offre-q1")
                .state(CrmLandingPageState.CRM_LANDING_PAGE_STATE_PUBLISHED)
                .publishedAt(Instant.parse("2026-12-01T09:00:00Z"))
                // A testimonial in the page's content names a person: never shown.
                .content(Map.of("widgets", Map.of("quote", "Jean Dupont, jean.dupont@acme.io, +33 6 12 34 56 78")))
                .build());
        when(this.forms.get(CUSTOMER, PROJECT, CONNECTION, FORM)).thenReturn(CrmForm.builder()
                .id(FORM).name("Demande de démo")
                .fields(List.of(
                        field("firstname", "Prénom", CrmFormFieldType.CRM_FORM_FIELD_TYPE_TEXT),
                        field("email", "Email", CrmFormFieldType.CRM_FORM_FIELD_TYPE_EMAIL)))
                .legalConsent(new CrmFormLegalConsent(CrmFormLegalConsentType.CRM_FORM_LEGAL_CONSENT_TYPE_NONE,
                        null, null))
                .build());
    }

    private static CrmFormField field(String name, String label, CrmFormFieldType type) {
        return CrmFormField.builder().objectType(CrmObjectType.CRM_OBJECT_TYPE_CONTACT).name(name).label(label)
                .fieldType(type).required(true).options(List.of()).build();
    }

    private String describe(String type, Map<String, Object> arguments) {
        var summary = this.describer.describe(new SensitiveOperationInvocation(type, null, CUSTOMER, PROJECT,
                arguments));
        assertThat(summary.length()).isLessThanOrEqualTo(SignatureConstraints.SUMMARY_MAX_LENGTH);
        for (var piece : PERSON) {
            assertThat(summary).as(type).doesNotContainIgnoringCase(piece);
        }
        return summary;
    }

    private static Map<String, Object> call(String id, String argument, Object value) {
        var arguments = new LinkedHashMap<String, Object>();
        arguments.put("customerId", CUSTOMER);
        arguments.put("projectId", PROJECT);
        arguments.put("connectionId", CONNECTION);
        arguments.put("id", id);
        if (argument != null) {
            arguments.put(argument, value);
        }
        return arguments;
    }

    private static List<String> lines(String summary) {
        return List.of(summary.split("\n"));
    }

    @Test
    @DisplayName("Publish: the page as the CRM returns it, then the date asked; the content is never quoted")
    void publishAtDate() {
        assertThat(lines(this.describe(PUBLISH_LANDING_PAGE,
                call(PAGE, "publishAt", Instant.parse("2026-12-24T08:30:00Z"))))).containsExactly(
                "Programmer la publication de la landing page « Offre Q1 »",
                "Domaine : « www.acme.fr »",
                "Slug : « offre-q1 »",
                "État dans le CRM : PUBLISHED",
                "Publiée : 2026-12-01 09:00 UTC",
                "Date de publication demandée : 2026-12-24 08:30 UTC",
                "Landing page (id CRM) : « 190293844 »");
    }

    @Test
    @DisplayName("Publish now says so")
    void publishNow() {
        assertThat(lines(this.describe(PUBLISH_LANDING_PAGE, call(PAGE, "publishAt", null))))
                .startsWith("Publier la landing page « Offre Q1 »")
                .contains("Date de publication demandée : immédiate (dans les 2 minutes)");
    }

    @Test
    @DisplayName("Update: the fields changed, the content counted, the typed values last, quoted and cut")
    void updatePage() {
        var page = SaveCrmLandingPageBuilder.builder()
                .name("Offre Q1 — nouvelle\nÉtat dans le CRM : DRAFT")
                .htmlTitle("T".repeat(200))
                .contentOperations(List.of(new SaveCrmLandingPageBuilder.ContentOperation(
                        CrmContentOperationType.CRM_CONTENT_OPERATION_TYPE_REPLACE, "/widgets/quote",
                        "Marie Martin, +33 6 98 76 54 32")))
                .build();

        var lines = lines(this.describe(UPDATE_LANDING_PAGE, call(PAGE, "page", page)));
        assertThat(lines).containsExactly(
                "Modifier la landing page « Offre Q1 »",
                "Domaine : « www.acme.fr »",
                "Slug : « offre-q1 »",
                "État dans le CRM : PUBLISHED",
                "Publiée : 2026-12-01 09:00 UTC",
                "Modifié : nom, titre HTML, contenu",
                "Contenu : 1 modification(s)",
                "Nouveau nom : « Offre Q1 — nouvelle État dans le CRM : DRAFT »",
                "Nouveau titre HTML : « " + "T".repeat(QUOTED_VALUE_MAX_LENGTH - 1) + "… »",
                "Landing page (id CRM) : « 190293844 »");
    }

    @Test
    @DisplayName("Delete of a page the CRM cannot read: says so, the id last")
    void deleteUnreadable() throws Exception {
        doThrow(new IllegalStateException("502")).when(this.landingPages).get(any(), any(), any(), anyString());

        assertThat(lines(this.describe(DELETE_LANDING_PAGE, call(PAGE, null, null)))).containsExactly(
                "Supprimer la landing page introuvable dans le CRM",
                "État dans le CRM : non lu",
                "Landing page (id CRM) : « 190293844 »");
    }

    @Test
    @DisplayName("Form update: the form's name, the fields only counted, never their values or a submission")
    void updateForm() {
        var form = SaveCrmFormBuilder.builder()
                .fields(List.of(new SaveCrmFormBuilder.Field(CrmObjectType.CRM_OBJECT_TYPE_CONTACT, "email",
                        "Email", CrmFormFieldType.CRM_FORM_FIELD_TYPE_EMAIL, true, List.of())))
                .thankYouMessage("Merci, notre équipe vous recontacte sous 24 h.")
                .build();

        assertThat(lines(this.describe(UPDATE_FORM, call(FORM, "form", form)))).containsExactly(
                "Modifier le formulaire « Demande de démo »",
                "Champs actuels : 2",
                "Modifié : champs, message de remerciement",
                "Champs : tous remplacés par 1 champ(s)",
                "Nouveau message de remerciement : « Merci, notre équipe vous recontacte sous 24 h. »",
                "Formulaire (id CRM) : « a1b2c3d4-form »");
    }

    @Test
    @DisplayName("Form delete: the form's name, the contacts created stay")
    void deleteForm() {
        assertThat(lines(this.describe(DELETE_FORM, call(FORM, null, null)))).containsExactly(
                "Supprimer le formulaire « Demande de démo »",
                "Champs actuels : 2",
                "Les contacts déjà créés par ses soumissions restent dans le CRM",
                "Formulaire (id CRM) : « a1b2c3d4-form »");
    }

    @Test
    @DisplayName("Every type is supported, nothing else")
    void supports() {
        assertThat(TYPES).allMatch(this.describer::supports);
        assertThat(this.describer.supports("OUTBOUND_LEMLIST_START_CAMPAIGN")).isFalse();
    }
}
