package com.example.location.web.controller;

import com.example.location.entity.Agence;
import com.example.location.service.IAgenceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/agences")
@RequiredArgsConstructor
@Tag(name = "Agences", description = "Gestion des agences de location")
public class AgenceController {

    private final IAgenceService agenceService;

    @GetMapping
    @Operation(summary = "Lister toutes les agences")
    @ApiResponse(responseCode = "200", description = "Liste des agences récupérée avec succès")
    public List<Agence> findAll() {
        return agenceService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une agence")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Agence trouvée"),
            @ApiResponse(responseCode = "404", description = "Agence introuvable")
    })
    public Agence findById(@Parameter(description = "Identifiant de l'agence") @PathVariable Long id) {
        return agenceService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer une agence")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Agence créée avec succès"),
            @ApiResponse(responseCode = "400", description = "Données invalides pour la création")
    })
    public Agence create(@RequestBody Agence agence) {
        return agenceService.create(agence);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une agence")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Agence mise à jour avec succès"),
            @ApiResponse(responseCode = "400", description = "Données invalides pour la modification"),
            @ApiResponse(responseCode = "404", description = "Agence introuvable")
    })
    public Agence update(@Parameter(description = "Identifiant de l'agence") @PathVariable Long id,
                         @RequestBody Agence agence) {
        return agenceService.update(id, agence);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une agence")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Agence supprimée avec succès"),
            @ApiResponse(responseCode = "404", description = "Agence introuvable")
    })
    public void deleteById(@Parameter(description = "Identifiant de l'agence") @PathVariable Long id) {
        agenceService.deleteById(id);
    }

    @PostMapping("/{agenceId}/employes/{employeId}")
    @Operation(summary = "Affecter un employé à une agence")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Employé affecté à l'agence avec succès"),
            @ApiResponse(responseCode = "404", description = "Agence ou employé introuvable"),
            @ApiResponse(responseCode = "409", description = "L'employé est déjà affecté à une agence")
    })
    public Agence affecterEmploye(
            @Parameter(description = "Identifiant de l'agence") @PathVariable Long agenceId,
            @Parameter(description = "Identifiant de l'employé") @PathVariable Long employeId) {
        return agenceService.affecterEmploye(agenceId, employeId);
    }

    @DeleteMapping("/{agenceId}/employes/{employeId}")
    @Operation(summary = "Désaffecter un employé d'une agence")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Employé désaffecté de l'agence avec succès"),
            @ApiResponse(responseCode = "404", description = "Agence ou employé introuvable"),
            @ApiResponse(responseCode = "409", description = "L'employé n'est pas affecté à cette agence")
    })
    public Agence desaffecterEmploye(
            @Parameter(description = "Identifiant de l'agence") @PathVariable Long agenceId,
            @Parameter(description = "Identifiant de l'employé") @PathVariable Long employeId) {
        return agenceService.desaffecterEmploye(agenceId, employeId);
    }
}
