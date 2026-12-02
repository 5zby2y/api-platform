package com.zby.api.common.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SignUtilsTest {

    @Test
    void testSixFactorSignAndVerify() {
        String content = SignUtils.buildSignContent("get", "/open/hello", "name=zby", "ak_123", "1700000000", "nonce_1");
        assertEquals("GET\n/open/hello\nname=zby\nak_123\n1700000000\nnonce_1", content);

        String sign = SignUtils.sign("sk_secret", content);
        assertEquals(64, sign.length());
        assertTrue(SignUtils.verify("sk_secret", content, sign));

        String tamperedNonce = SignUtils.buildSignContent("GET", "/open/hello", "name=zby", "ak_123", "1700000000", "nonce_2");
        assertFalse(SignUtils.verify("sk_secret", tamperedNonce, sign));
    }
}
