package com.defulo.api.infrastructure.config;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Atalho para o Swagger, que só existe no profile dev. */
@Controller
@Profile("dev")
public class HomeController {

    @GetMapping("/")
    public String home() {
        return "redirect:/swagger-ui.html";
    }
}
