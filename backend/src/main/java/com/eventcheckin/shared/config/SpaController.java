package com.eventcheckin.shared.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Forwards React Router paths (anything without a file extension and not /api or /error)
 * to index.html when the built frontend is served from Spring Boot static resources.
 */
@Controller
public class SpaController {

    @GetMapping(value = {
        "/",
        "/events/{id:\\d+}",
        "/events/{id:\\d+}/register",
        "/tickets/{*path}",
        "/staff",
        "/staff/{*path}"
    })
    public String forward() {
        return "forward:/index.html";
    }
}
