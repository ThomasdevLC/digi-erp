package com.digicheese.digi_v2.controllers;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller answering on the root address.
 */
@RestController
public class HomeController implements HomeControllerSwaggerDoc {

    /**
     * Tells that the API is up.
     *
     * @return a fixed text
     */
    @Override
    @GetMapping("/")
    public String home() {
        return "test OK 2";
    }
}
