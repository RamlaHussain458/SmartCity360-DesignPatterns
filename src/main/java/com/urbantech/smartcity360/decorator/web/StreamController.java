package com.urbantech.smartcity360.decorator.web;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.urbantech.smartcity360.decorator.service.StreamService.LayerInfo;
import com.urbantech.smartcity360.decorator.service.StreamService.StreamRequest;
import com.urbantech.smartcity360.decorator.service.StreamService.StreamResult;
import com.urbantech.smartcity360.decorator.service.StreamService;

@RestController
@RequestMapping("/api/streams")
public class StreamController {

    private final StreamService service;

    public StreamController(StreamService service) {
        this.service = service;
    }

    @GetMapping("/layers")
    public List<LayerInfo> layers() {
        return service.layers();
    }

    @PostMapping("/process")
    public StreamResult process(@Valid @RequestBody StreamRequest request, Authentication authentication) {
        return service.process(request, authentication.getName());
    }
}
