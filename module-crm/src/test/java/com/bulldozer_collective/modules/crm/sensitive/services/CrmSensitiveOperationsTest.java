package com.bulldozer_collective.modules.crm.sensitive.services;

import com.bulldozer_collective.logging.BulldozerLogger;
import com.bulldozer_collective.modules.crm.api.CrmLandingPage;
import com.bulldozer_collective.modules.crm.api.CrmLandingPageState;
import com.bulldozer_collective.modules.crm.forms.services.CrmFormDeleter;
import com.bulldozer_collective.modules.crm.forms.services.CrmFormUpdater;
import com.bulldozer_collective.modules.crm.gateway.NoTokenException;
import com.bulldozer_collective.modules.crm.landingpages.services.CrmLandingPageDeleter;
import com.bulldozer_collective.modules.crm.landingpages.services.CrmLandingPageSearcher;
import com.bulldozer_collective.modules.crm.landingpages.services.CrmLandingPageUpdater;
import com.bulldozer_collective.sensitive_operation.SensitiveOperation;
import com.bulldozer_collective.shared.IntegrationPlatform;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.expression.MethodBasedEvaluationContext;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.expression.spel.standard.SpelExpressionParser;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The landing page's state is read live from the CRM through the caller's connection; only a draft is free. */
class CrmSensitiveOperationsTest {

    private static final UUID CUSTOMER = UUID.randomUUID();
    private static final UUID PROJECT = UUID.randomUUID();
    private static final UUID CONNECTION = UUID.randomUUID();
    private static final String PAGE = "190293844";

    private final CrmLandingPageSearcher landingPages = mock(CrmLandingPageSearcher.class);

    private final CrmSensitiveOperations operations = new CrmSensitiveOperations(this.landingPages,
            mock(BulldozerLogger.class));

    private void live(CrmLandingPageState state) throws NoTokenException {
        when(this.landingPages.get(any(), any(), any(), anyString())).thenReturn(CrmLandingPage.builder()
                .id(PAGE).name("Offre Q1").state(state).build());
    }

    @Test
    @DisplayName("A draft page is free")
    void draftIsFree() throws Exception {
        this.live(CrmLandingPageState.CRM_LANDING_PAGE_STATE_DRAFT);

        assertThat(this.operations.landingPageLive(CUSTOMER, PROJECT, CONNECTION, PAGE)).isFalse();
        verify(this.landingPages).get(CUSTOMER, PROJECT, CONNECTION, PAGE);
    }

    @Test
    @DisplayName("A published or scheduled page is sensitive")
    void liveOrScheduledIsSensitive() throws Exception {
        this.live(CrmLandingPageState.CRM_LANDING_PAGE_STATE_PUBLISHED);
        assertThat(this.operations.landingPageLive(CUSTOMER, PROJECT, CONNECTION, PAGE)).isTrue();

        this.live(CrmLandingPageState.CRM_LANDING_PAGE_STATE_SCHEDULED);
        assertThat(this.operations.landingPageLive(CUSTOMER, PROJECT, CONNECTION, PAGE)).isTrue();
    }

    @Test
    @DisplayName("A failed read is sensitive: no token, a CRM error, a page the CRM does not return")
    void failedReadIsSensitive() throws Exception {
        doThrow(new NoTokenException(CUSTOMER, PROJECT, IntegrationPlatform.INTEGRATION_PLATFORM_HUBSPOT))
                .when(this.landingPages).get(any(), any(), any(), anyString());
        assertThat(this.operations.landingPageLive(CUSTOMER, PROJECT, CONNECTION, PAGE)).isTrue();

        doThrow(new IllegalStateException("502")).when(this.landingPages).get(any(), any(), any(), anyString());
        assertThat(this.operations.landingPageLive(CUSTOMER, PROJECT, CONNECTION, PAGE)).isTrue();

        doReturn(null).when(this.landingPages).get(any(), any(), any(), anyString());
        assertThat(this.operations.landingPageLive(CUSTOMER, PROJECT, CONNECTION, PAGE)).isTrue();
    }

    // ---- Annotations ----

    @Test
    @DisplayName("Every annotation's SpEL evaluates against its method's parameters and the condition bean")
    void everyAnnotationEvaluates() throws Exception {
        this.live(CrmLandingPageState.CRM_LANDING_PAGE_STATE_PUBLISHED);
        var parser = new SpelExpressionParser();
        var names = new DefaultParameterNameDiscoverer();
        var describer = new CrmSensitiveOperationDescriber(null, null);
        var annotated = new ArrayList<String>();
        for (var type : List.of(CrmLandingPageUpdater.class, CrmLandingPageDeleter.class, CrmFormUpdater.class,
                CrmFormDeleter.class)) {
            for (var method : type.getDeclaredMethods()) {
                var operation = method.getAnnotation(SensitiveOperation.class);
                if (operation == null) {
                    continue;
                }
                annotated.add(operation.type());
                assertThat(describer.supports(operation.type())).as(operation.type()).isTrue();
                var context = new MethodBasedEvaluationContext(null, method, arguments(method), names);
                context.setBeanResolver((ctx, name) -> {
                    assertThat(name).isEqualTo("crmSensitiveOperations");
                    return this.operations;
                });
                if (!operation.when().isBlank()) {
                    assertThat(parser.parseExpression(operation.when()).getValue(context, Boolean.class))
                            .as(operation.type()).isTrue();
                }
                assertThat(String.valueOf(parser.parseExpression(operation.target()).getValue(context)))
                        .as(operation.type()).contains(":" + CONNECTION + ":" + PAGE);
            }
        }
        assertThat(annotated).containsExactlyInAnyOrderElementsOf(CrmSensitiveOperationDescriber.TYPES);
        verify(this.landingPages, times(2)).get(CUSTOMER, PROJECT, CONNECTION, PAGE);
    }

    /** Arguments for every parameter: ids from the fixtures, the parameter records filled the same way. */
    private static Object[] arguments(Method method) throws ReflectiveOperationException {
        var names = new DefaultParameterNameDiscoverer().getParameterNames(method);
        var types = method.getParameterTypes();
        var args = new Object[types.length];
        for (var i = 0; i < types.length; i++) {
            args[i] = sample(types[i], names == null ? "" : names[i]);
        }
        return args;
    }

    private static Object sample(Class<?> type, String name) throws ReflectiveOperationException {
        if (type == UUID.class) {
            return switch (name) {
                case "customerId" -> CUSTOMER;
                case "projectId" -> PROJECT;
                case "connectionId" -> CONNECTION;
                default -> UUID.randomUUID();
            };
        }
        if (type == String.class) {
            return "id".equals(name) ? PAGE : "s_" + name;
        }
        if (type == boolean.class || type == Boolean.class) {
            return false;
        }
        if (type == int.class) {
            return 0;
        }
        if (type.isEnum()) {
            return type.getEnumConstants()[0];
        }
        if (List.class.isAssignableFrom(type) || Collection.class.isAssignableFrom(type)) {
            return List.of();
        }
        if (Map.class.isAssignableFrom(type)) {
            return Map.of();
        }
        if (type.isRecord()) {
            var components = type.getRecordComponents();
            var componentTypes = new Class<?>[components.length];
            var values = new Object[components.length];
            for (var i = 0; i < components.length; i++) {
                componentTypes[i] = components[i].getType();
                values[i] = sample(componentTypes[i], components[i].getName());
            }
            return type.getDeclaredConstructor(componentTypes).newInstance(values);
        }
        return null;
    }
}
