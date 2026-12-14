package com.epam.gymcrm.controllers;

import com.epam.gymcrm.dto.request.AddTrainingRequest;
import com.epam.gymcrm.dto.response.TrainingTypeResponse;
import com.epam.gymcrm.facade.ApplicationFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import com.epam.gymcrm.mapper.TrainingMapper;
import com.epam.gymcrm.models.Trainer;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.epam.gymcrm.services.Credentials;
import com.epam.gymcrm.web.AccessGuard;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Trainings", description = "Training creation and training types catalog")
public class TrainingController {

    private final ApplicationFacade facade;
    private final TrainingMapper trainingMapper;

    public TrainingController(ApplicationFacade facade, TrainingMapper trainingMapper) {
        this.facade = facade;
        this.trainingMapper = trainingMapper;
    }

    @PostMapping("/trainings")
    @Operation(summary = "Add a new training")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Training created"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "401", description = "Invalid credentials"),
            @ApiResponse(responseCode = "403", description = "Trainer can only add trainings for themselves"),
            @ApiResponse(responseCode = "404", description = "Trainee or trainer not found")
    })
    public ResponseEntity<Void> addTraining(@Valid @RequestBody AddTrainingRequest request,
                                            @Parameter(hidden = true) Credentials credentials) {
        AccessGuard.requireSelf(credentials, request.trainerUsername());
        Trainer trainer = facade.selectTrainer(credentials, request.trainerUsername());
        String trainingTypeName = trainer.getSpecialization().getName();
        facade.addTraining(credentials, trainingMapper.toNewTrainingRequest(request, trainingTypeName));
        return ResponseEntity.ok().build();
    }

    @GetMapping("/training-types")
    @Operation(summary = "List all available training types")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Training types returned"),
            @ApiResponse(responseCode = "401", description = "Invalid credentials")
    })
    public ResponseEntity<List<TrainingTypeResponse>> getTrainingTypes(
            @Parameter(hidden = true) Credentials credentials) {
        facade.login(credentials);
        List<TrainingTypeResponse> response = facade.getTrainingTypes().stream()
                .map(trainingMapper::toTrainingTypeResponse)
                .toList();
        return ResponseEntity.ok(response);
    }
}
