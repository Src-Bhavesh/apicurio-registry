package io.apicurio.registry.operator.resource.consoleplugin;

import io.apicurio.registry.operator.api.v1.ApicurioRegistry3;
import io.apicurio.registry.operator.api.v1.spec.AppSpec;
import io.apicurio.registry.operator.api.v1.spec.InsecureRequests;
import io.apicurio.registry.operator.api.v1.spec.TLSSpec;
import io.apicurio.registry.operator.resource.ResourceFactory;
import org.junit.jupiter.api.Test;

import static io.apicurio.registry.operator.api.v1.ContainerNames.CONSOLE_PLUGIN_CONTAINER_NAME;
import static io.apicurio.registry.operator.resource.app.AppDeploymentResource.getContainerFromDeployment;
import static org.assertj.core.api.Assertions.assertThat;

class ConsolePluginDeploymentResourceTest {

    @Test
    void usesHttpWithoutAppTls() {
        assertRegistryApiUrl(null, "http://example-app-service.default.svc:8080");
    }

    @Test
    void usesHttpsWithAppTls() {
        assertRegistryApiUrl(new TLSSpec(), "https://example-app-service.default.svc:443");
    }

    @Test
    void keepsHttpsWhenInsecureRequestsAreAlsoEnabled() {
        var tls = new TLSSpec();
        tls.setInsecureRequests(InsecureRequests.ENABLED);
        assertRegistryApiUrl(tls, "https://example-app-service.default.svc:443");
    }

    private void assertRegistryApiUrl(TLSSpec tls, String expected) {
        var registry = ResourceFactory.deserialize("k8s/examples/simple.apicurioregistry3.yaml",
                ApicurioRegistry3.class, getClass().getClassLoader());
        registry.getMetadata().setName("example");
        registry.getMetadata().setNamespace("default");
        registry.getSpec().setApp(new AppSpec());
        registry.getSpec().getApp().setTls(tls);

        var deployment = new ConsolePluginDeploymentResource().desired(registry, null);
        var container = getContainerFromDeployment(deployment, CONSOLE_PLUGIN_CONTAINER_NAME);
        assertThat(container.getEnv()).filteredOn(env -> "REGISTRY_API_URL".equals(env.getName()))
                .singleElement().extracting(env -> env.getValue()).isEqualTo(expected);
    }
}
