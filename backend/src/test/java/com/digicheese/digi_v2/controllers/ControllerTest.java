package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.ApiTest;
import com.digicheese.digi_v2.config.SecurityConfiguration;
import com.digicheese.digi_v2.config.SecurityErrorHandler;
import com.digicheese.digi_v2.services.IJwtService;
import com.digicheese.digi_v2.services.ITokenRevocationService;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.aop.AopAutoConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

// Same class-based proxies as the real application, needed by controllers implementing an interface
@ImportAutoConfiguration(AopAutoConfiguration.class)
@Import({SecurityConfiguration.class, SecurityErrorHandler.class})
@MockitoBean(
        types = {
            IJwtService.class,
            ITokenRevocationService.class,
            UserDetailsService.class,
            AuthenticationProvider.class
        })
abstract class ControllerTest extends ApiTest {}
