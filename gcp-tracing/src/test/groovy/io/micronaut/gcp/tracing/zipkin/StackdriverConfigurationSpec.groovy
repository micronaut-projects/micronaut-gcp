package io.micronaut.gcp.tracing.zipkin

import com.google.gson.Gson
import io.micronaut.context.ApplicationContext
import io.micronaut.gcp.credentials.GoogleCredentialsConfiguration
import io.micronaut.gcp.credentials.fixture.ServiceAccountCredentialsTestHelper
import spock.lang.Issue
import spock.lang.Specification
import zipkin2.reporter.Sender

import java.security.PrivateKey

class StackdriverConfigurationSpec extends Specification {

    @Issue("https://github.com/micronaut-projects/micronaut-gcp/issues/761")
    void "native image metadata includes grpc auth jwt service account methods"() {
        given:
        URL metadata = getClass().classLoader.getResource(
                "META-INF/native-image/io.micronaut/gcp-tracing/reflect-config.json")
        Map<String, Map> types = new Gson().fromJson(metadata.text, List).collectEntries { [it.name, it] }

        expect:
        types["com.google.auth.oauth2.ServiceAccountCredentials"].allPublicMethods
        methods(types["com.google.auth.oauth2.GoogleCredentials"]) == ["getQuotaProjectId()"] as Set
        methods(types["com.google.auth.oauth2.ServiceAccountJwtAccessCredentials"]) == ["newBuilder()"] as Set
        methods(types['com.google.auth.oauth2.ServiceAccountJwtAccessCredentials$Builder']) == [
                "build()",
                "setClientId(java.lang.String)",
                "setClientEmail(java.lang.String)",
                "setPrivateKey(java.security.PrivateKey)",
                "setPrivateKeyId(java.lang.String)",
                "setQuotaProjectId(java.lang.String)"
        ] as Set
    }

    private static Set<String> methods(Map type) {
        type.methods.collect { "${it.name}(${it.parameterTypes.join(', ')})".toString() } as Set
    }

    @Issue("https://github.com/micronaut-projects/micronaut-gcp/issues/1045")
    void "application starts successfully with stackdriver and zipkin enabled"() {
        given:
        PrivateKey pk = ServiceAccountCredentialsTestHelper.generatePrivateKey()
        File serviceAccountCredentials = ServiceAccountCredentialsTestHelper.writeServiceCredentialsToTempFile(pk)
        ApplicationContext ctx = ApplicationContext.run([
                "gcp.project-id" : "test-project",
                (GoogleCredentialsConfiguration.PREFIX + ".location"): serviceAccountCredentials.getPath(),
                "tracing.zipkin.enabled": true
        ])

        when:
        Sender sender = ctx.getBean(Sender.class)

        then:
        noExceptionThrown()
        sender
        
        cleanup:
        ctx.close()
    }
}
