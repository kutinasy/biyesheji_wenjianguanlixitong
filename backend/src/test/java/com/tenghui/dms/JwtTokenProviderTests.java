package com.tenghui.dms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tenghui.dms.security.JwtProperties;
import com.tenghui.dms.security.JwtTokenProvider;
import com.tenghui.dms.security.JwtUserPrincipal;
import java.util.List;
import org.junit.jupiter.api.Test;

class JwtTokenProviderTests {

    @Test
    void shouldGenerateAndParseAccessToken() {
        JwtProperties properties = new JwtProperties();
        properties.setIssuer("test");
        properties.setSecret("1234567890123456789012345678901234567890123456789012345678901234");
        properties.setAccessExpireMinutes(30);
        properties.setRefreshExpireDays(3);

        JwtTokenProvider provider = new JwtTokenProvider(properties);
        String token = provider.generateAccessToken(1L, "tester", List.of("SYS_ADMIN"), List.of("file:upload"));

        assertTrue(provider.isAccessToken(token));
        JwtUserPrincipal principal = provider.toPrincipal(token);
        assertEquals("tester", principal.username());
        assertEquals(1L, principal.userId());
        assertEquals(1, principal.permissions().size());
    }
}
