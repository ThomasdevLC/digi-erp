package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.config.JwtAuthenticationEntryPoint;
import com.digicheese.digi_v2.config.RestAccessDeniedHandler;
import com.digicheese.digi_v2.config.SecurityConfiguration;
import com.digicheese.digi_v2.services.IJwtService;
import com.digicheese.digi_v2.services.ITokenRevocationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.aop.AopAutoConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

// Same class-based proxies as the real application, needed by controllers implementing an interface
@ImportAutoConfiguration(AopAutoConfiguration.class)
@Import({SecurityConfiguration.class, JwtAuthenticationEntryPoint.class, RestAccessDeniedHandler.class})
@MockitoBean(
        types = {
            IJwtService.class,
            ITokenRevocationService.class,
            UserDetailsService.class,
            AuthenticationProvider.class
        })
abstract class ControllerTest {

    @Autowired
    private MockMvc mockMvc;

    protected MockMvc mockMvc() {
        return mockMvc;
    }
}
