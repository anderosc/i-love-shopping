package com.backend.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RateLimitingFilterTest {

    @Test
    void allowsRequestsWhileTokensRemainAndRejectsWhenBucketIsEmpty() throws Exception {
        RateLimitingFilter filter = new RateLimitingFilter(3, 0.0d);

        for (int attempt = 1; attempt <= 3; attempt++) {
            MockHttpServletResponse response = send(filter, "10.0.0.1");
            assertEquals(200, response.getStatus(), "request " + attempt + " should pass");
        }

        MockHttpServletResponse limited = send(filter, "10.0.0.1");
        assertEquals(429, limited.getStatus());
        assertEquals("60", limited.getHeader("Retry-After"));
        assertTrue(limited.getContentAsString().contains("Rate limit exceeded"));
    }

    @Test
    void rateLimitedRequestsDoNotReachTheDownstreamChain() throws Exception {
        RateLimitingFilter filter = new RateLimitingFilter(1, 0.0d);

        MockFilterChain firstChain = new MockFilterChain();
        filter.doFilter(request("10.0.0.2"), new MockHttpServletResponse(), firstChain);
        assertNotNull(firstChain.getRequest(), "first request should reach the chain");

        MockFilterChain secondChain = new MockFilterChain();
        filter.doFilter(request("10.0.0.2"), new MockHttpServletResponse(), secondChain);
        assertNull(secondChain.getRequest(), "rate limited request must be short-circuited");
    }

    @Test
    void tracksBucketsPerClientAddress() throws Exception {
        RateLimitingFilter filter = new RateLimitingFilter(1, 0.0d);

        assertEquals(200, send(filter, "10.0.0.3").getStatus());
        assertEquals(429, send(filter, "10.0.0.3").getStatus());

        // A different client still has a full bucket.
        assertEquals(200, send(filter, "10.0.0.4").getStatus());
    }

    @Test
    void honoursForwardedForHeaderWhenBehindAProxy() throws Exception {
        RateLimitingFilter filter = new RateLimitingFilter(1, 0.0d);

        MockHttpServletRequest first = request("127.0.0.1");
        first.addHeader("X-Forwarded-For", "203.0.113.10, 10.0.0.1");
        MockHttpServletRequest second = request("127.0.0.1");
        second.addHeader("X-Forwarded-For", "203.0.113.10");
        MockHttpServletRequest third = request("127.0.0.1");
        third.addHeader("X-Forwarded-For", "203.0.113.11");

        MockHttpServletResponse firstResponse = new MockHttpServletResponse();
        MockHttpServletResponse secondResponse = new MockHttpServletResponse();
        MockHttpServletResponse thirdResponse = new MockHttpServletResponse();
        filter.doFilter(first, firstResponse, new MockFilterChain());
        filter.doFilter(second, secondResponse, new MockFilterChain());
        filter.doFilter(third, thirdResponse, new MockFilterChain());

        assertEquals(200, firstResponse.getStatus());
        assertEquals(429, secondResponse.getStatus());
        assertEquals(200, thirdResponse.getStatus());
    }

    @Test
    void refillsTokensOverTime() throws Exception {
        // 1 token capacity, refill 1000 tokens/second -> bucket refills within a few milliseconds.
        RateLimitingFilter filter = new RateLimitingFilter(1, 1000.0d);

        assertEquals(200, send(filter, "10.0.0.5").getStatus());
        Thread.sleep(20);
        assertEquals(200, send(filter, "10.0.0.5").getStatus());
    }

    @Test
    void skipsPreflightAndInfrastructurePaths() {
        RateLimitingFilter filter = new RateLimitingFilter(1, 0.0d);

        MockHttpServletRequest options = new MockHttpServletRequest("OPTIONS", "/api/products");
        MockHttpServletRequest actuator = new MockHttpServletRequest("GET", "/actuator/health");
        MockHttpServletRequest api = new MockHttpServletRequest("GET", "/api/products");

        assertTrue(filter.shouldNotFilter(options));
        assertTrue(filter.shouldNotFilter(actuator));
        assertEquals(false, filter.shouldNotFilter(api));
    }

    private static MockHttpServletResponse send(RateLimitingFilter filter, String remoteAddr) throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request(remoteAddr), response, new MockFilterChain());
        return response;
    }

    private static MockHttpServletRequest request(String remoteAddr) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/products");
        request.setRemoteAddr(remoteAddr);
        return request;
    }
}
