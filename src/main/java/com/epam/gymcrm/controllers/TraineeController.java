package com.epam.gymcrm.controllers;

import com.epam.gymcrm.dao.TrainingSearchCriteria;
import com.epam.gymcrm.dto.request.ToggleActiveRequest;
import com.epam.gymcrm.dto.request.TraineeRegistrationRequest;
import com.epam.gymcrm.dto.request.UpdateTraineeRequest;
import com.epam.gymcrm.dto.request.UpdateTraineeTrainersRequest;
import com.epam.gymcrm.dto.response.RegistrationResponse;
import com.epam.gymcrm.dto.response.TraineeProfileResponse;
import com.epam.gymcrm.dto.response.TraineeTrainingResponse;
import com.epam.gymcrm.dto.response.TrainerSummaryResponse;
import com.epam.gymcrm.facade.ApplicationFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import com.epam.gymcrm.mapper.TraineeMapper;
import com.epam.gymcrm.mapper.TrainerMapper;
import com.epam.gymcrm.mapper.TrainingMapper;
import com.epam.gymcrm.models.Trainee;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/v1/trainees")
@Tag(name = "Trainees", description = "Trainee profile, trainers list and trainings")
public class TraineeController {

    private final ApplicationFacade facade;
    private final TraineeMapper traineeMapper;
    private final TrainerMapper trainerMapper;
    private final TrainingMapper trainingMapper;

    public TraineeController(ApplicationFacade facade,
                             TraineeMapper traineeMapper,
                             TrainerMapper trainerMapper,
                             TrainingMapper trainingMapper) {
        this.facade = facade;
        this.traineeMapper = traineeMapper;
        this.trainerMapper = trainerMapper;
        this.trainingMapper = trainingMapper;
    }

    @PostMapping
    @SecurityRequirements // empty = public endpoint (overrides global basicAuth)
    @Operation(summary = "Register a new trainee")
    @ApiResponse(responseCode = "201", description = "Trainee registered")
    @ApiResponse(responseCode = "400", description = "Validation error")
    public ResponseEntity<RegistrationResponse> register(@Valid @RequestBody TraineeRegistrationRequest request) {
        Trainee created = facade.createTrainee(traineeMapper.toEntity(request));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{username}")
                .buildAndExpand(created.getUser().getUserName())
                .toUri();
        return ResponseEntity.created(location).body(traineeMapper.toRegistrationResponse(created));
    }

    @GetMapping("/{username}")
    @Operation(summary = "Get trainee profile by username")
    @ApiResponse(responseCode = "200", description = "Profile returned")
    @ApiResponse(responseCode = "401", description = "Invalid credentials")
    @ApiResponse(responseCode = "403", description = "Forbidden")
    @ApiResponse(responseCode = "404", description = "Trainee not found")
    public ResponseEntity<TraineeProfileResponse> getProfile(@PathVariable("username") String username,
                                                             @Parameter(hidden = true) Credentials credentials) {
        AccessGuard.requireSelf(credentials, username);
        Trainee trainee = facade.selectTrainee(credentials, username);
        return ResponseEntity.ok(traineeMapper.toProfileResponse(trainee));
    }

    @PutMapping("/{username}")
    @Operation(summary = "Update trainee profile")
    @ApiResponse(responseCode = "200", description = "Profile updated")
    @ApiResponse(responseCode = "400", description = "Validation error")
    @ApiResponse(responseCode = "401", description = "Invalid credentials")
    @ApiResponse(responseCode = "403", description = "Forbidden")
    public ResponseEntity<TraineeProfileResponse> updateProfile(@PathVariable("username") String username,
                                                                @Valid @RequestBody UpdateTraineeRequest request,
                                                                @Parameter(hidden = true) Credentials credentials) {
        AccessGuard.requireSelf(credentials, username);
        if (!username.equalsIgnoreCase(request.username())) {
            throw new IllegalArgumentException("Username cannot be changed");
        }
        Trainee updated = facade.updateTrainee(credentials, traineeMapper.toEntity(request));
        return ResponseEntity.ok(traineeMapper.toProfileResponse(updated));
    }

    @DeleteMapping("/{username}")
    @Operation(summary = "Delete trainee profile and related trainings")
    @ApiResponse(responseCode = "200", description = "Trainee deleted")
    @ApiResponse(responseCode = "401", description = "Invalid credentials")
    @ApiResponse(responseCode = "403", description = "Forbidden")
    public ResponseEntity<Void> deleteProfile(@PathVariable("username") String username,
                                              @Parameter(hidden = true) Credentials credentials) {
        AccessGuard.requireSelf(credentials, username);
        facade.deleteTrainee(credentials, username);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{username}/unassigned-trainers")
    @Operation(summary = "Get active trainers not assigned to the trainee")
    @ApiResponse(responseCode = "200", description = "Unassigned active trainers returned")
    @ApiResponse(responseCode = "401", description = "Invalid credentials")
    @ApiResponse(responseCode = "403", description = "Forbidden")
    public ResponseEntity<List<TrainerSummaryResponse>> getUnassignedTrainers(
            @PathVariable("username") String username,
            @Parameter(hidden = true) Credentials credentials) {
        AccessGuard.requireSelf(credentials, username);
        List<TrainerSummaryResponse> response = facade.getUnassignedTrainers(credentials, username).stream()
                .filter(trainer -> trainer.getUser().isActive())
                .map(trainerMapper::toSummaryResponse)
                .toList();
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{username}/trainers")
    @Operation(summary = "Replace trainee's trainers list")
    @ApiResponse(responseCode = "200", description = "Trainers list updated")
    @ApiResponse(responseCode = "400", description = "Invalid trainer username")
    @ApiResponse(responseCode = "401", description = "Invalid credentials")
    @ApiResponse(responseCode = "403", description = "Forbidden")
    public ResponseEntity<List<TrainerSummaryResponse>> updateTrainers(
            @PathVariable("username") String username,
            @Valid @RequestBody UpdateTraineeTrainersRequest request,
            @Parameter(hidden = true) Credentials credentials) {
        AccessGuard.requireSelf(credentials, username);
        List<TrainerSummaryResponse> response = facade
                .updateTraineeTrainers(credentials, username, request.trainerUsernames())
                .stream()
                .map(trainerMapper::toSummaryResponse)
                .toList();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{username}/trainings")
    @Operation(summary = "Get trainee trainings list with optional filters")
    @ApiResponse(responseCode = "200", description = "Trainings returned")
    @ApiResponse(responseCode = "400", description = "Invalid date range")
    @ApiResponse(responseCode = "401", description = "Invalid credentials")
    @ApiResponse(responseCode = "403", description = "Forbidden")
    public ResponseEntity<List<TraineeTrainingResponse>> getTrainings(
            @PathVariable("username") String username,
            @RequestParam(value = "periodFrom", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodFrom,
            @RequestParam(value = "periodTo", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodTo,
            @RequestParam(value = "trainerName", required = false) String trainerName,
            @RequestParam(value = "trainingType", required = false) String trainingType,
            @Parameter(hidden = true) Credentials credentials) {
        AccessGuard.requireSelf(credentials, username);
        TrainingSearchCriteria criteria = new TrainingSearchCriteria(periodFrom, periodTo, trainerName, trainingType);
        List<TraineeTrainingResponse> response = facade.getTraineeTrainings(credentials, username, criteria)
                .stream()
                .map(trainingMapper::toTraineeTrainingResponse)
                .toList();
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{username}/active")
    @Operation(summary = "Activate or deactivate trainee")
    @ApiResponse(responseCode = "200", description = "Status updated")
    @ApiResponse(responseCode = "400", description = "Validation error")
    @ApiResponse(responseCode = "401", description = "Invalid credentials")
    @ApiResponse(responseCode = "403", description = "Forbidden")
    @ApiResponse(responseCode = "409", description = "Trainee is already in the requested active state")
    public ResponseEntity<Void> setActive(@PathVariable("username") String username,
                                          @Valid @RequestBody ToggleActiveRequest request,
                                          @Parameter(hidden = true) Credentials credentials) {
        AccessGuard.requireSelf(credentials, username);
        facade.setTraineeActive(credentials, username, request.isActive());
        return ResponseEntity.ok().build();
    }
}
