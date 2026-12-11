package com.bulldozer_collective.modules.crm.sensitive.services;

import com.bulldozer_collective.modules.crm.api.CrmForm;
import com.bulldozer_collective.modules.crm.api.CrmLandingPage;
import com.bulldozer_collective.modules.crm.api.CrmLandingPageState;
import com.bulldozer_collective.modules.crm.forms.services.CrmFormSearcher;
import com.bulldozer_collective.modules.crm.landingpages.services.CrmLandingPageSearcher;
import com.bulldozer_collective.sensitive_operation.SensitiveOperationDescriber;
import com.bulldozer_collective.sensitive_operation.SensitiveOperationInvocation;
import com.bulldozer_collective.signatures.api.SignatureConstraints;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static java.util.Map.entry;

/**
 * What the signer reads for a CRM write. The server's facts come first, one per line: the action and the object as the
 * CRM returns it, read <b>live</b> through the caller's connection (a landing page's name, domain, slug and state; a
 * form's name), then which fields the call changes and the publish date. What the caller typed (a new name, a slug, a
 * title, the CRM id) comes last, quoted and passed through {@link #sanitize(String)}, so it can neither break a line
 * nor pass for a server fact, and cut at {@value #QUOTED_VALUE_MAX_LENGTH} characters.
 *
 * <p><b>No person's data</b>: a page's content and a form's fields are only counted, never quoted; a form's
 * submissions and the contacts they created are never read.
 */
@Component
@RequiredArgsConstructor
public class CrmSensitiveOperationDescriber implements SensitiveOperationDescriber {

    public static final String PUBLISH_LANDING_PAGE = "CRM_PUBLISH_LANDING_PAGE";
    public static final String UPDATE_LANDING_PAGE = "CRM_UPDATE_LANDING_PAGE";
    public static final String DELETE_LANDING_PAGE = "CRM_DELETE_LANDING_PAGE";
    public static final String UPDATE_FORM = "CRM_UPDATE_FORM";
    public static final String DELETE_FORM = "CRM_DELETE_FORM";

    /** Every type the CRM services use, the list copied to the MCP and the front. */
    public static final Set<String> TYPES = Set.of(PUBLISH_LANDING_PAGE, UPDATE_LANDING_PAGE, DELETE_LANDING_PAGE,
            UPDATE_FORM, DELETE_FORM);

    /** Longest value quoted in the summary, in characters, ellipsis included. */
    static final int QUOTED_VALUE_MAX_LENGTH = 80;

    /** Landing page fields, by component of {@code SaveCrmLandingPageBuilder}, in the order shown. */
    private static final List<Map.Entry<String, String>> PAGE_FIELDS = List.of(
            entry("name", "nom"),
            entry("slug", "slug"),
            entry("domain", "domaine"),
            entry("htmlTitle", "titre HTML"),
            entry("metaDescription", "méta-description"),
            entry("language", "langue"),
            entry("content", "contenu"),
            entry("contentOperations", "contenu"));

    /** Typed landing page values quoted last, by component. */
    private static final List<Map.Entry<String, String>> PAGE_TYPED = List.of(
            entry("name", "Nouveau nom"),
            entry("slug", "Nouveau slug"),
            entry("domain", "Nouveau domaine"),
            entry("htmlTitle", "Nouveau titre HTML"),
            entry("metaDescription", "Nouvelle méta-description"),
            entry("language", "Nouvelle langue"));

    /** Form parts, by component of {@code SaveCrmFormBuilder}, in the order shown. */
    private static final List<Map.Entry<String, String>> FORM_FIELDS = List.of(
            entry("name", "nom"),
            entry("fields", "champs"),
            entry("submitButtonText", "texte du bouton"),
            entry("thankYouMessage", "message de remerciement"),
            entry("redirectUrl", "redirection"),
            entry("language", "langue"),
            entry("legalConsent", "consentement"));

    /** Typed form values quoted last, by component. */
    private static final List<Map.Entry<String, String>> FORM_TYPED = List.of(
            entry("name", "Nouveau nom"),
            entry("submitButtonText", "Nouveau texte du bouton"),
            entry("thankYouMessage", "Nouveau message de remerciement"),
            entry("redirectUrl", "Nouvelle redirection"),
            entry("language", "Nouvelle langue"));

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'")
            .withZone(ZoneOffset.UTC);

    private final CrmLandingPageSearcher landingPages;
    private final CrmFormSearcher forms;

    @Override
    public boolean supports(@NonNull String type) {
        return TYPES.contains(type);
    }

    @Override
    public @NonNull String describe(@NonNull SensitiveOperationInvocation invocation) {
        var call = new Call(invocation);
        var lines = new ArrayList<String>();
        var typed = new ArrayList<String>();
        switch (invocation.type()) {
            case PUBLISH_LANDING_PAGE, UPDATE_LANDING_PAGE, DELETE_LANDING_PAGE -> this.landingPage(call, lines, typed);
            case UPDATE_FORM, DELETE_FORM -> this.form(call, lines, typed);
            default -> lines.add("Opération " + invocation.type());
        }
        lines.addAll(typed);
        return fit(String.join("\n", lines));
    }

    // ---- Landing pages ----

    private void landingPage(Call call, List<String> lines, List<String> typed) {
        var id = call.string("id");
        var page = this.readLandingPage(call, id);
        var name = page == null ? "introuvable dans le CRM" : quote(page.name());
        switch (call.type) {
            case PUBLISH_LANDING_PAGE -> lines.add((call.argument("publishAt") instanceof Instant
                    ? "Programmer la publication de la landing page " : "Publier la landing page ") + name);
            case UPDATE_LANDING_PAGE -> lines.add("Modifier la landing page " + name);
            default -> lines.add("Supprimer la landing page " + name);
        }
        if (page == null) {
            lines.add("État dans le CRM : non lu");
        } else {
            lines.add("Domaine : " + quote(page.domain()));
            lines.add("Slug : " + quote(page.slug()));
            lines.add("État dans le CRM : " + shortName(page.state()));
            if (page.publishedAt() != null) {
                lines.add((page.state() == CrmLandingPageState.CRM_LANDING_PAGE_STATE_SCHEDULED
                        ? "Publication prévue : " : "Publiée : ") + DATE.format(page.publishedAt()));
            }
        }
        switch (call.type) {
            case PUBLISH_LANDING_PAGE -> lines.add("Date de publication demandée : "
                    + (call.argument("publishAt") instanceof Instant at ? DATE.format(at)
                    : "immédiate (dans les 2 minutes)"));
            case UPDATE_LANDING_PAGE -> {
                changed(call, PAGE_FIELDS, lines);
                if (call.component("content") != null) {
                    lines.add("Contenu : remplacé en entier");
                }
                var operations = call.collection("contentOperations");
                if (operations != null) {
                    lines.add("Contenu : " + operations.size() + " modification(s)");
                }
                quoted(call, PAGE_TYPED, typed);
            }
            default -> {
            }
        }
        typed.add("Landing page (id CRM) : " + quote(id));
    }

    private @Nullable CrmLandingPage readLandingPage(Call call, @Nullable String id) {
        var connectionId = call.uuid("connectionId");
        if (id == null || connectionId == null) {
            return null;
        }
        try {
            return this.landingPages.get(call.customerId, call.projectId, connectionId, id);
        } catch (Exception e) {
            return null;
        }
    }

    // ---- Forms ----

    private void form(Call call, List<String> lines, List<String> typed) {
        var id = call.string("id");
        var form = this.readForm(call, id);
        var name = form == null ? "introuvable dans le CRM" : quote(form.name());
        lines.add((UPDATE_FORM.equals(call.type) ? "Modifier le formulaire " : "Supprimer le formulaire ") + name);
        if (form != null) {
            lines.add("Champs actuels : " + form.fields().size());
        }
        if (UPDATE_FORM.equals(call.type)) {
            changed(call, FORM_FIELDS, lines);
            var fields = call.collection("fields");
            if (fields != null) {
                lines.add("Champs : tous remplacés par " + fields.size() + " champ(s)");
            }
            quoted(call, FORM_TYPED, typed);
        } else {
            lines.add("Les contacts déjà créés par ses soumissions restent dans le CRM");
        }
        typed.add("Formulaire (id CRM) : " + quote(id));
    }

    private @Nullable CrmForm readForm(Call call, @Nullable String id) {
        var connectionId = call.uuid("connectionId");
        if (id == null || connectionId == null) {
            return null;
        }
        try {
            return this.forms.get(call.customerId, call.projectId, connectionId, id);
        } catch (Exception e) {
            return null;
        }
    }

    // ---- Changes ----

    /** {@code Modifié : nom, slug}: the labels of the components the call sets, each once. */
    private static void changed(Call call, List<Map.Entry<String, String>> fields, List<String> lines) {
        var labels = fields.stream()
                .filter(field -> call.component(field.getKey()) != null)
                .map(Map.Entry::getValue)
                .distinct()
                .toList();
        lines.add(labels.isEmpty() ? "Modifié : rien" : "Modifié : " + String.join(", ", labels));
    }

    private static void quoted(Call call, List<Map.Entry<String, String>> fields, List<String> typed) {
        for (var field : fields) {
            if (call.component(field.getKey()) instanceof String value) {
                typed.add(field.getValue() + " : " + quote(value));
            }
        }
    }

    // ---- Text ----

    /**
     * Makes a free value safe to quote in the summary: line breaks and control characters become a space, bidi
     * controls (U+202A–U+202E, U+2066–U+2069, U+200E, U+200F, U+061C) are removed, « and » become ‹ and › so the
     * value cannot close its quotes, runs of spaces collapse, and the result is cut to
     * {@value #QUOTED_VALUE_MAX_LENGTH} characters, the last one « … » when cut.
     */
    static @NonNull String sanitize(@Nullable String value) {
        if (value == null) {
            return "";
        }
        var out = new StringBuilder(value.length());
        value.codePoints().forEach(c -> {
            if (isBidiControl(c)) {
                return;
            }
            if (Character.isISOControl(c) || c == 0x2028 || c == 0x2029) {
                out.append(' ');
            } else if (c == '«') {
                out.append('‹');
            } else if (c == '»') {
                out.append('›');
            } else {
                out.appendCodePoint(c);
            }
        });
        var clean = out.toString().replaceAll(" {2,}", " ").strip();
        if (clean.codePointCount(0, clean.length()) <= QUOTED_VALUE_MAX_LENGTH) {
            return clean;
        }
        return clean.substring(0, clean.offsetByCodePoints(0, QUOTED_VALUE_MAX_LENGTH - 1)) + "…";
    }

    private static boolean isBidiControl(int c) {
        return (c >= 0x202A && c <= 0x202E) || (c >= 0x2066 && c <= 0x2069) || c == 0x200E || c == 0x200F
                || c == 0x061C;
    }

    private static String quote(@Nullable String value) {
        return value == null ? "non renseigné" : "« " + sanitize(value) + " »";
    }

    /** Never longer than the registry stores; the facts come first, so a cut only loses the tail. */
    private static String fit(String text) {
        var max = SignatureConstraints.SUMMARY_MAX_LENGTH;
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }

    /** {@code CRM_LANDING_PAGE_STATE_DRAFT} → {@code DRAFT}: the constant without its type's prefix. */
    private static String shortName(Enum<?> value) {
        var prefix = value.getDeclaringClass().getSimpleName().replaceAll("([a-z0-9])([A-Z])", "$1_$2")
                .toUpperCase(Locale.ROOT) + "_";
        var name = value.name();
        return name.startsWith(prefix) ? name.substring(prefix.length()) : name;
    }

    /**
     * The arguments of the held call: the parameter record when the method takes one ({@code page} or {@code form}),
     * its components then read by name, else the method's own parameters.
     */
    private static final class Call {
        private final String type;
        private final UUID customerId;
        private final UUID projectId;
        private final Map<String, Object> arguments;
        private final @Nullable Record record;

        Call(SensitiveOperationInvocation invocation) {
            this.type = invocation.type();
            this.customerId = invocation.customerId();
            this.projectId = invocation.projectId();
            this.arguments = invocation.arguments();
            Record found = null;
            for (var value : invocation.arguments().values()) {
                if (value instanceof Record r) {
                    found = r;
                    break;
                }
            }
            this.record = found;
        }

        @Nullable Object argument(String name) {
            return this.arguments.get(name);
        }

        /** A component of the parameter record, or the method parameter of that name. */
        @Nullable Object component(String name) {
            if (this.record != null) {
                var value = RecordFields.component(this.record, name);
                if (value != null) {
                    return value;
                }
            }
            return this.arguments.get(name);
        }

        @Nullable String string(String name) {
            return this.component(name) instanceof String s ? s : null;
        }

        @Nullable UUID uuid(String name) {
            return this.component(name) instanceof UUID id ? id : null;
        }

        @Nullable Collection<?> collection(String name) {
            return this.component(name) instanceof Collection<?> c ? c : null;
        }
    }
}
