package com.quillstack.web;

import com.quillstack.service.LinkService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class RedirectController {
    private final LinkService links;

    public RedirectController(LinkService links) { this.links = links; }

    @GetMapping({"/{alias}", "/r/{alias}"})
    ResponseEntity<Void> redirect(@PathVariable String alias,
                                  HttpServletRequest request,
                                  HttpServletResponse response) {
        Map<String, Object> link = links.resolve(alias, request, response);
        int status = ((Number) link.get("redirect_type")).intValue();
        return ResponseEntity.status(status).header("Location", String.valueOf(link.get("target_url"))).build();
    }
}
