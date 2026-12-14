package com.petsalud.backendpetsalud.controller;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/expedientes")
@Tag(name = "Expedientes médicos", description = "Registros médicos de las mascotas (VETERINARIO y ADMIN)")
public class ExpedienteMedicoController {

    @Autowired
    private ExpedienteMedicoService expedienteMedicoService;

    // Ordena enlaces dinámicos para endpoints
    private EntityModel<ExpedienteMedico> expedienteEnlaces(ExpedienteMedico registro) {
        EntityModel<ExpedienteMedico> modelo = EntityModel.of(registro,
                linkTo(methodOn(ExpedienteMedicoController.class).obtenerRegistroPorId(registro.getId()))
                        .withSelfRel());

        if (registro.getMascota() != null) {
            Long mascotaId = registro.getMascota().getId();
            modelo.add(linkTo(methodOn(MascotaController.class).obtenerMascotaPorId(mascotaId)).withRel("mascota"));
            modelo.add(linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(mascotaId))
                    .withRel("expedientes-de-la-mascota"));
        }
        return modelo;
    }

    // Agregar registro medico
    @PostMapping
    @PreAuthorize("hasAnyAuthority('VETERINARIO', 'ADMIN')")
    @Operation(summary = "Agregar registro médico", description = "Crea un registro en el expediente de una mascota. Solo VETERINARIO o ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Registro creado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos (descripción, diagnóstico o tratamiento vacíos, o usuario no veterinario)", content = @Content),
            @ApiResponse(responseCode = "403", description = "Sin permisos", content = @Content),
            @ApiResponse(responseCode = "404", description = "Mascota o veterinario no encontrado", content = @Content)
    })
    public ResponseEntity<EntityModel<ExpedienteMedico>> agregarRegistro(
            @Parameter(description = "ID de la mascota", example = "1") @RequestParam Long mascotaId,
            @Parameter(description = "ID del veterinario", example = "2") @RequestParam Long veterinarioId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = @ExampleObject(value = """
                    {
                      "descripcion": "Control anual",
                      "diagnostico": "Mascota sana",
                      "tratamiento": "Vacuna anual"
                    }
                    """))) @RequestBody ExpedienteMedico registro) {
        ExpedienteMedico nuevoRegistro = expedienteMedicoService.agregarRegistro(mascotaId, veterinarioId, registro);
        return ResponseEntity.ok(expedienteEnlaces(nuevoRegistro));
    }

    // Obtener registro medico
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('VETERINARIO', 'ADMIN')")
    @Operation(summary = "Obtener registro por ID", description = "Devuelve un registro médico con sus enlaces HATEOAS.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Registro encontrado"),
            @ApiResponse(responseCode = "403", description = "Sin permisos", content = @Content),
            @ApiResponse(responseCode = "404", description = "Registro no encontrado", content = @Content)
    })
    public ResponseEntity<EntityModel<ExpedienteMedico>> obtenerRegistroPorId(
            @Parameter(description = "ID del registro", example = "1") @PathVariable Long id) {
        return expedienteMedicoService.obtenerRegistroPorId(id)
                .map(this::expedienteEnlaces)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Listas registros por mascota
    @GetMapping("/mascota/{mascotaId}")
    @PreAuthorize("hasAnyAuthority('VETERINARIO', 'ADMIN')")
    @Operation(summary = "Listar registros de una mascota", description = "Devuelve todo el historial médico de la mascota.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de registros"),
            @ApiResponse(responseCode = "403", description = "Sin permisos", content = @Content)
    })
    public ResponseEntity<CollectionModel<EntityModel<ExpedienteMedico>>> listarRegistrosPorMascota(
            @Parameter(description = "ID de la mascota", example = "1") @PathVariable Long mascotaId) {
        List<EntityModel<ExpedienteMedico>> registros = expedienteMedicoService.listarRegistrosPorMascota(mascotaId)
                .stream()
                .map(this::expedienteEnlaces)
                .toList();
        return ResponseEntity.ok(CollectionModel.of(registros,
                linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(mascotaId)).withSelfRel()));
    }

    // Eliminar registro
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    @Operation(summary = "Eliminar registro", description = "Elimina un registro médico. Solo ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Registro eliminado", content = @Content),
            @ApiResponse(responseCode = "403", description = "Sin permisos", content = @Content)
    })
    public ResponseEntity<Void> eliminarRegistro(
            @Parameter(description = "ID del registro", example = "1") @PathVariable Long id) {
        expedienteMedicoService.eliminarRegistro(id);
        return ResponseEntity.noContent().build();
    }
}