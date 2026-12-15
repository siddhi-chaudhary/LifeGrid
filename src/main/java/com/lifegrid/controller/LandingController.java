package com.lifegrid.controller;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Decides what the site root shows: visitors who are not signed in see the public
 * landing page, signed-in users go straight to their dashboard exactly as before.
 */
@Controller
public class LandingController {

    @GetMapping("/")
    public String root() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean signedIn = auth != null
                && auth.isAuthenticated()
                && !(auth instanceof AnonymousAuthenticationToken);
        return signedIn ? "forward:/index.html" : "forward:/landing.html";
    }
}
