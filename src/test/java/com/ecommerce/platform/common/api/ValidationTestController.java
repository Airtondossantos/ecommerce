package com.ecommerce.platform.common.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/test")
public class ValidationTestController {

    @PostMapping("/validation")
    String validate(@Valid @RequestBody ValidationRequest request) {
        return request.name();
    }

    record ValidationRequest(
            @NotBlank String name,
            @NotBlank @Email String email
    ) {
    }
}
