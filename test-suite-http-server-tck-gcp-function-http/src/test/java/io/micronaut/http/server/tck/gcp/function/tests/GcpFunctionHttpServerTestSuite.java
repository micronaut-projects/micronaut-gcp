package io.micronaut.http.server.tck.gcp.function.tests;

import org.junit.platform.suite.api.ExcludeClassNamePatterns;
import org.junit.platform.suite.api.ExcludeTags;
import org.junit.platform.suite.api.SelectPackages;
import org.junit.platform.suite.api.Suite;
import org.junit.platform.suite.api.SuiteDisplayName;

@Suite
@ExcludeTags("max-request-size")
@SelectPackages({
    "io.micronaut.http.server.tck.tests",
    "io.micronaut.http.server.tck.gcp.function.tests"
})
@ExcludeClassNamePatterns({
    "io.micronaut.http.server.tck.tests.BodyTest",
    "io.micronaut.http.server.tck.tests.cors.CorsStaticResourceTest",
    "io.micronaut.http.server.tck.tests.FilterProxyTest",
    "io.micronaut.http.server.tck.tests.forms.FormBindingDeadlockTest",
    "io.micronaut.http.server.tck.tests.forms.FormsJacksonAnnotationsTest",
    "io.micronaut.http.server.tck.tests.ErrorHandlerFluxTest",
    "io.micronaut.http.server.tck.tests.filter.CacheControlTest",
    // The in-process Functions Framework adapter cannot preserve the mutable request body/form semantics
    // exercised by this TCK. Exclude the untagged class by its fully qualified name.
    "io.micronaut.http.server.tck.tests.filter.FilterMutatedRequestTest",
    "io.micronaut.http.server.tck.tests.forms.UploadTest",
    // Added to the TCK in Micronaut Core 5.3, which the servlet adapter (micronaut-servlet 6.2.x,
    // built against Core 5.2) does not support yet: these fail, run out of memory or hang, so
    // remove them from here once it does.
    "io.micronaut.http.server.tck.tests.fuzz.HttpServerFuzzTest",
    "io.micronaut.http.server.tck.tests.NamedBodyAsyncTest",
    "io.micronaut.http.server.tck.tests.ReadableBodyTest",
    "io.micronaut.http.server.tck.tests.UnconsumedStreamingBodyTest",
    "io.micronaut.http.server.tck.tests.body.AsyncRequestBodyTest",
    "io.micronaut.http.server.tck.tests.exceptions.BodyWriterExceptionTest",
    "io.micronaut.http.server.tck.tests.filter.AsyncRequestBodyOfTest",
    "io.micronaut.http.server.tck.tests.filter.ControllerFilterInPlaceUriChangeTest",
    "io.micronaut.http.server.tck.tests.filter.ControllerFilterMutatedBodyTest",
    "io.micronaut.http.server.tck.tests.filter.PreMatchingUriFilterTest",
    "io.micronaut.http.server.tck.tests.forms.FormArgumentsTest",
    "io.micronaut.http.server.tck.tests.forms.FormFilterTest",
    "io.micronaut.http.server.tck.tests.forms.UploadArrivalOrderTest",
    "io.micronaut.http.server.tck.tests.staticresources.PreCompressedStaticResourcesTest",
    "io.micronaut.http.server.tck.tests.raw.RawProxyTest",
    "io.micronaut.http.server.tck.tests.raw.TrailersRelayTest",
    "io.micronaut.http.server.tck.tests.raw.UpgradeRelayTest",
    "io.micronaut.http.server.tck.tests.routing.AsyncRequestBodyTest",
    "io.micronaut.http.server.tck.tests.routing.FilterInPlaceUriChangeTest",
    "io.micronaut.http.server.tck.tests.routing.FilterMutatedBodyTest",
    "io.micronaut.http.server.tck.tests.routing.FilterRequestChangesTest",
    "io.micronaut.http.server.tck.tests.routing.HandlerRouteAnyMethodMediaTypesTest",
    "io.micronaut.http.server.tck.tests.routing.HandlerRouteAnyMethodTest",
    "io.micronaut.http.server.tck.tests.routing.HandlerRouteBodyConditionsTest",
    "io.micronaut.http.server.tck.tests.routing.HandlerRouteBodyElementsTest",
    "io.micronaut.http.server.tck.tests.routing.HandlerRouteBodyStagesTest",
    "io.micronaut.http.server.tck.tests.routing.HandlerRouteConditionCombinationsTest",
    // connects to the server's port, which this in-process adapter does not open
    "io.micronaut.http.server.tck.tests.routing.HandlerRouteConsumesAllTest",
    "io.micronaut.http.server.tck.tests.routing.HandlerRouteGroupSettingsTest",
    "io.micronaut.http.server.tck.tests.routing.HandlerRouteLocatorMatchingTest",
    "io.micronaut.http.server.tck.tests.routing.HandlerRoutePathlessTest",
    "io.micronaut.http.server.tck.tests.routing.HandlerRoutePortPropertyTest",
    "io.micronaut.http.server.tck.tests.routing.HandlerRoutePortTest",
    "io.micronaut.http.server.tck.tests.routing.HandlerRouteResponseTypeTest",
    "io.micronaut.http.server.tck.tests.routing.HandlerRouteServerSentEventsTest",
    "io.micronaut.http.server.tck.tests.routing.HandlerRouteTypedLocatorTest",
    "io.micronaut.http.server.tck.tests.routing.HandlerRoutesDocsParityTest",
    "io.micronaut.http.server.tck.tests.routing.HandlerRoutesTest",
    "io.micronaut.http.server.tck.tests.routing.PropagatedContextParityTest",
    "io.micronaut.http.server.tck.tests.routing.StaticResourcesRoutesTest",
    "io.micronaut.http.server.tck.tests.websocket.FunctionalWebSocketRouteTest",
    "io.micronaut.http.server.tck.tests.websocket.ServerWebSocketTest"
})
@SuiteDisplayName("HTTP Server TCK for for GCP Function HTTP")
class GcpFunctionHttpServerTestSuite {
}
