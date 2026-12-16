package com.epam.gymcrm.web;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.context.request.ServletWebRequest;
import com.epam.gymcrm.services.Credentials;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class WebComponentsTest {

    @Test
    void transactionIdFilter_generatesUuidAndClearsMdc() throws Exception {
        TransactionIdFilter filter = new TransactionIdFilter();
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/v1/training-types");
        MockHttpServletResponse res = new MockHttpServletResponse();

        String[] observedInChain = new String[1];
        FilterChain chain = (r, s) -> observedInChain[0] = MDC.get(TransactionIdFilter.MDC_KEY);

        filter.doFilter(req, res, chain);

        assertNotNull(observedInChain[0]);
        assertEquals(observedInChain[0], res.getHeader(TransactionIdFilter.HEADER));
        assertNull(MDC.get(TransactionIdFilter.MDC_KEY));
    }

    @Test
    void transactionIdFilter_reusesValidIncomingUuid() throws Exception {
        TransactionIdFilter filter = new TransactionIdFilter();
        String incoming = UUID.randomUUID().toString();
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/v1/training-types");
        req.addHeader(TransactionIdFilter.HEADER, incoming);
        MockHttpServletResponse res = new MockHttpServletResponse();

        filter.doFilter(req, res, (r, s) -> {
        });

        assertEquals(incoming, res.getHeader(TransactionIdFilter.HEADER));
    }

    @Test
    void restCallLoggingInterceptor_handlesSuccessAndError() {
        RestCallLoggingInterceptor interceptor = new RestCallLoggingInterceptor();
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/v1/trainees/Juanes.Gomez");
        req.setQueryString("periodFrom=2026-01-01");
        MockHttpServletResponse res = new MockHttpServletResponse();
        res.setStatus(200);

        assertTrue(interceptor.preHandle(req, res, new Object()));
        assertDoesNotThrow(() -> interceptor.afterCompletion(req, res, new Object(), null));
        req.setAttribute(RestCallLoggingInterceptor.ERROR_MESSAGE_ATTR, "Not found");
        res.setStatus(404);
        assertDoesNotThrow(() -> interceptor.afterCompletion(req, res, new Object(), null));
        assertDoesNotThrow(() -> interceptor.afterCompletion(req, res, new Object(), new RuntimeException("boom")));
    }

    @Test
    void credentialsArgumentResolver_decodesBasicAuthAndRejectsInvalid() throws Exception {
        CredentialsArgumentResolver resolver = new CredentialsArgumentResolver();
        MethodParameter param = new MethodParameter(
                WebComponentsTest.class.getDeclaredMethod("dummy", Credentials.class), 0);
        assertTrue(resolver.supportsParameter(param));

        String token = Base64.getEncoder().encodeToString("Juanes.Gomez:secret123".getBytes(StandardCharsets.UTF_8));
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.addHeader(HttpHeaders.AUTHORIZATION, "Basic " + token);

        Credentials resolved = (Credentials) resolver.resolveArgument(param, null, new ServletWebRequest(req), null);
        assertEquals("Juanes.Gomez", resolved.userName());
        assertEquals("secret123", resolved.password());

        MockHttpServletRequest missing = new MockHttpServletRequest();
        assertThrows(SecurityException.class,
                () -> resolver.resolveArgument(param, null, new ServletWebRequest(missing), null));

        MockHttpServletRequest badBase64 = new MockHttpServletRequest();
        badBase64.addHeader(HttpHeaders.AUTHORIZATION, "Basic !!!not-base64!!!");
        assertThrows(SecurityException.class,
                () -> resolver.resolveArgument(param, null, new ServletWebRequest(badBase64), null));

        MockHttpServletRequest noColon = new MockHttpServletRequest();
        noColon.addHeader(HttpHeaders.AUTHORIZATION,
                "Basic " + Base64.getEncoder().encodeToString("onlyuser".getBytes(StandardCharsets.UTF_8)));
        assertThrows(SecurityException.class,
                () -> resolver.resolveArgument(param, null, new ServletWebRequest(noColon), null));
    }

    @Test
    void accessGuard_allowsSelfAndRejectsOther() {
        Credentials creds = new Credentials("Juanes.Gomez", "pass");
        assertDoesNotThrow(() -> AccessGuard.requireSelf(creds, "Juanes.Gomez"));
        assertThrows(ForbiddenException.class, () -> AccessGuard.requireSelf(creds, "Sebastian.Bejarano"));
        assertThrows(ForbiddenException.class, () -> AccessGuard.requireSelf(null, "Juanes.Gomez"));
    }

    @SuppressWarnings("unused")
    private void dummy(Credentials credentials) {
    }
}
