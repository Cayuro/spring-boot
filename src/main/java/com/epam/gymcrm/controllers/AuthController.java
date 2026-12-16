package com.epam.gymcrm.controllers;

import com.epam.gymcrm.dto.request.ChangePasswordRequest;
import com.epam.gymcrm.facade.ApplicationFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.epam.gymcrm.services.Credentials;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Login and password management")
public class AuthController {

    private final ApplicationFacade facade;

    public AuthController(ApplicationFacade facade) {
        this.facade = facade;
    }

    @GetMapping("/login")
    @Operation(summary = "Authenticate trainee or trainer using HTTP Basic credentials")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Authenticated"),
            @ApiResponse(responseCode = "401", description = "Invalid credentials")
    })
    public ResponseEntity<Void> login(@Parameter(hidden = true) Credentials credentials) {
        facade.login(credentials);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/password")
    @SecurityRequirements // empty = public endpoint: credentials are sent in the request body
    @Operation(summary = "Change user password")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Password updated"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "401", description = "Invalid credentials")
    })
    public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        facade.changePassword(new Credentials(request.username(), request.oldPassword()), request.newPassword());
        return ResponseEntity.ok().build();
    }
}
