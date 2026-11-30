package com.fonseca.algashop.product.catalog.presentation;

import com.fonseca.algashop.product.catalog.TestcontainerMongDBConfig;
import com.fonseca.algashop.product.catalog.infrastructure.config.SpringDataAuditingConfig;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@Import({TestcontainerMongDBConfig.class, SpringDataAuditingConfig.class})
public abstract class AbstractPresentationIT {

    protected static final String ROLE_CUSTOMER = "ROLE_CUSTOMER";
    protected static final String ROLE_MANAGER  = "ROLE_MANAGER";
    protected static final String ROLE_OPERATOR = "ROLE_OPERATOR";

    protected static final String SCOPE_PRODUCTS_READ        = "SCOPE_products:read";
    protected static final String SCOPE_PRODUCTS_WRITE       = "SCOPE_products:write";
    protected static final String SCOPE_PRODUCTS_STOCK_WRITE = "SCOPE_products:stock:write";

    protected static final String SCOPE_CATEGORIES_READ      = "SCOPE_categories:read";
    protected static final String SCOPE_CATEGORIES_WRITE     = "SCOPE_categories:write";

    @MockitoBean
    private JwtDecoder jwtDecoder;

    protected RequestPostProcessor authenticatedAs(UUID userId, String... authorities) {
        return jwt()
            .jwt(token -> token
                .subject(userId.toString())
                .claim("aud", List.of("algashop-web-app"))
            )
            .authorities(
                Arrays.stream(authorities)
                    .map(SimpleGrantedAuthority::new)
                    .map(authority -> (GrantedAuthority) authority)
                    .toList()
            );
    }

    protected RequestPostProcessor authenticatedAsMachine(String clientId, String... authorities) {
        return jwt()
            .jwt(token -> token
                .subject(clientId)
                .claim("aud", List.of("algashop-web-app"))
            )
            .authorities(
                Arrays.stream(authorities)
                    .map(SimpleGrantedAuthority::new)
                    .map(authority -> (GrantedAuthority) authority)
                    .toList()
            );
    }
}
