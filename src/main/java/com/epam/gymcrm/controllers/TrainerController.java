package com.epam.gymcrm.controllers;

import com.epam.gymcrm.dao.TrainingSearchCriteria;
import com.epam.gymcrm.dto.request.ToggleActiveRequest;
import com.epam.gymcrm.dto.request.TrainerRegistrationRequest;
import com.epam.gymcrm.dto.request.UpdateTrainerRequest;
import com.epam.gymcrm.dto.response.RegistrationResponse;
import com.epam.gymcrm.dto.response.TrainerProfileResponse;
import com.epam.gymcrm.dto.response.TrainerTrainingResponse;
import com.epam.gymcrm.facade.ApplicationFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import com.epam.gymcrm.mapper.TrainerMapper;
import com.epam.gymcrm.mapper.TrainingMapper;
import com.epam.gymcrm.models.Trainer;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import com.epam.gymcrm.services.Credentials;
import com.epam.gymcrm.web.AccessGuard;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/trainers")
@Tag(name = "Trainers", description = "Trainer profile and trainings")
public class TrainerController {

    private final ApplicationFacade facade;
    private final TrainerMapper trainerMapper;
    private final TrainingMapper trainingMapper;

    public TrainerController(ApplicationFacade facade,
                             TrainerMapper trainerMapper,
                             TrainingMapper trainingMapper) {
        this.facade = facade;
        this.trainerMapper = trainerMapper;
        this.trainingMapper = trainingMapper;
    }

    @PostMapping
    @SecurityRequirements // empty = public endpoint (overrides global basicAuth)
    @Operation(summary = "Register a new trainer")
    @ApiResponse(responseCode = "201", description = "Trainer registered")
    @ApiResponse(responseCode = "400", description = "Validation error")
    public ResponseEntity<RegistrationResponse> register(@Valid @RequestBody TrainerRegistrationRequest request) {
        Trainer created = facade.createTrainer(trainerMapper.toEntity(request));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{username}")
                .buildAndExpand(created.getUser().getUserName())
                .toUri();
        return ResponseEntity.created(location).body(trainerMapper.toRegistrationResponse(created));
    }

    @GetMapping("/{username}")
    @Operation(summary = "Get trainer profile by username")
    @ApiResponse(responseCode = "200", description = "Profile returned")
    @ApiResponse(responseCode = "401", description = "Invalid credentials")
    @ApiResponse(responseCode = "403", description = "Forbidden")
    @ApiResponse(responseCode = "404", description = "Trainer not found")
    public ResponseEntity<TrainerProfileResponse> getProfile(@PathVariable("username") String username,
                                                             @Parameter(hidden = true) Credentials credentials) {
        AccessGuard.requireSelf(credentials, username);
        Trainer trainer = facade.selectTrainer(credentials, username);
        return ResponseEntity.ok(trainerMapper.toProfileResponse(trainer));
    }

    @PutMapping("/{username}")
    @Operation(summary = "Update trainer profile (specialization is read-only)")
    @ApiResponse(responseCode = "200", description = "Profile updated")
    @ApiResponse(responseCode = "400", description = "Validation error")
    @ApiResponse(responseCode = "401", description = "Invalid credentials")
    @ApiResponse(responseCode = "403", description = "Forbidden")
    public ResponseEntity<TrainerProfileResponse> updateProfile(@PathVariable("username") String username,
                                                                @Valid @RequestBody UpdateTrainerRequest request,
                                                                @Parameter(hidden = true) Credentials credentials) {
        AccessGuard.requireSelf(credentials, username);
        if (!username.equalsIgnoreCase(request.username())) {
            throw new IllegalArgumentException("Username cannot be changed");
        }
        Trainer updated = facade.updateTrainer(credentials, trainerMapper.toEntity(request));
        return ResponseEntity.ok(trainerMapper.toProfileResponse(updated));
    }

    @GetMapping("/{username}/trainings")
    @Operation(summary = "Get trainer trainings list with optional filters")
    @ApiResponse(responseCode = "200", description = "Trainings returned")
    @ApiResponse(responseCode = "400", description = "Invalid date range")
    @ApiResponse(responseCode = "401", description = "Invalid credentials")
    @ApiResponse(responseCode = "403", description = "Forbidden")
    public ResponseEntity<List<TrainerTrainingResponse>> getTrainings(
            @PathVariable("username") String username,
            @RequestParam(value = "periodFrom", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodFrom,
            @RequestParam(value = "periodTo", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodTo,
            @RequestParam(value = "traineeName", required = false) String traineeName,
            @Parameter(hidden = true) Credentials credentials) {
        AccessGuard.requireSelf(credentials, username);
        TrainingSearchCriteria criteria = new TrainingSearchCriteria(periodFrom, periodTo, traineeName, null);
        List<TrainerTrainingResponse> response = facade.getTrainerTrainings(credentials, username, criteria)
                .stream()
                .map(trainingMapper::toTrainerTrainingResponse)
                .toList();
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{username}/active")
    @Operation(summary = "Activate or deactivate trainer")
    @ApiResponse(responseCode = "200", description = "Status updated")
    @ApiResponse(responseCode = "400", description = "Validation error")
    @ApiResponse(responseCode = "401", description = "Invalid credentials")
    @ApiResponse(responseCode = "403", description = "Forbidden")
    @ApiResponse(responseCode = "409", description = "Trainer is already in the requested active state")
    public ResponseEntity<Void> setActive(@PathVariable("username") String username,
                                          @Valid @RequestBody ToggleActiveRequest request,
                                          @Parameter(hidden = true) Credentials credentials) {
        AccessGuard.requireSelf(credentials, username);
        facade.setTrainerActive(credentials, username, request.isActive());
        return ResponseEntity.ok().build();
    }
}
