package com.zby.api.common.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SignUtilsTest {

    @Test
    void testSignAndVerifySuccess() {
        String content = SignUtils.buildSignContent("get", "/open/hello", "name=zby", "ak_123");
        assertEquals("GET\n/open/hello\nname=zby\nak_123", content);

        String sign = SignUtils.sign("sk_secret", content);
        assertNotNull(sign);
        assertEquals(64, sign.length());
        assertTrue(SignUtils.verify("sk_secret", content, sign));
        assertTrue(SignUtils.verify("sk_secret", content, sign.toUpperCase()));
    }

    @Test
    void testVerifyFailsWhenTampered() {
        String content = SignUtils.buildSignContent("GET", "/open/hello", "name=zby", "ak_123");
        String sign = SignUtils.sign("sk_secret", content);

        String tampered = SignUtils.buildSignContent("GET", "/open/hello", "name=other", "ak_123");
        assertFalse(SignUtils.verify("sk_secret", tampered, sign));
        assertFalse(SignUtils.verify("sk_wrong", content, sign));
        assertFalse(SignUtils.verify("sk_secret", content, ""));
    }
}
