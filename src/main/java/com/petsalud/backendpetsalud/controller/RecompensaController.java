package com.petsalud.backendpetsalud.controller;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.service.RecompensaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/recompensas")
@Tag(name = "Recompensas", description = "Puntos de fidelidad de los usuarios. ADMIN las gestiona; cada cliente ve las suyas")
public class RecompensaController {

    @Autowired
    private RecompensaService recompensaService;

    // Ordena enlaces dinámicos para endpoints
    private EntityModel<Recompensa> recompensaEnlaces(Recompensa recompensa) {
        EntityModel<Recompensa> modelo = EntityModel.of(recompensa,
                linkTo(methodOn(RecompensaController.class).obtenerRecompensaPorId(recompensa.getId())).withSelfRel());

        if (recompensa.getUsuario() != null) {
            modelo.add(linkTo(methodOn(RecompensaController.class)
                    .listarRecompensasPorUsuario(recompensa.getUsuario().getId()))
                    .withRel("recompensas-del-usuario"));
        }
        return modelo;
    }

    // Agregar recompensa
    @PostMapping("/usuario/{usuarioId}")
    @PreAuthorize("hasAuthority('ADMIN')")
    @Operation(summary = "Agregar recompensa", description = "Asigna una recompensa a un usuario. Solo ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Recompensa creada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content),
            @ApiResponse(responseCode = "403", description = "Sin permisos", content = @Content),
            @ApiResponse(responseCode = "404", description = "Usuario no encontrado", content = @Content)
    })
    public ResponseEntity<EntityModel<Recompensa>> agregarRecompensa(
            @Parameter(description = "ID del usuario", example = "5") @PathVariable Long usuarioId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = @ExampleObject(value = """
                    {
                      "puntos": 100,
                      "descripcion": "Compra del mes"
                    }
                    """))) @RequestBody Recompensa recompensa) {
        Recompensa nuevaRecompensa = recompensaService.agregarRecompensa(usuarioId, recompensa);
        return ResponseEntity.ok(recompensaEnlaces(nuevaRecompensa));
    }

    // Obtener recompensa por Id
    @GetMapping("/{id}")
    @PreAuthorize("@acceso.esDuenoDeRecompensa(#id, authentication)")
    @Operation(summary = "Obtener recompensa por ID", description = "Solo el dueño de la recompensa, VETERINARIO o ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Recompensa encontrada"),
            @ApiResponse(responseCode = "403", description = "No es dueño de la recompensa", content = @Content),
            @ApiResponse(responseCode = "404", description = "Recompensa no encontrada", content = @Content)
    })
    public ResponseEntity<EntityModel<Recompensa>> obtenerRecompensaPorId(
            @Parameter(description = "ID de la recompensa", example = "1") @PathVariable Long id) {
        return recompensaService.obtenerRecompensaPorId(id)
                .map(this::recompensaEnlaces)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Listar recompensas por usuario
    @GetMapping("/usuario/{usuarioId}")
    @PreAuthorize("@acceso.esUsuario(#usuarioId, authentication)")
    @Operation(summary = "Listar recompensas de un usuario", description = "Un cliente solo puede consultar las suyas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de recompensas"),
            @ApiResponse(responseCode = "403", description = "Consulta recompensas de otro usuario", content = @Content)
    })
    public ResponseEntity<CollectionModel<EntityModel<Recompensa>>> listarRecompensasPorUsuario(
            @Parameter(description = "ID del usuario", example = "5") @PathVariable Long usuarioId) {
        List<EntityModel<Recompensa>> recompensas = recompensaService.listarRecompensasPorUsuario(usuarioId)
                .stream()
                .map(this::recompensaEnlaces)
                .toList();
        return ResponseEntity.ok(CollectionModel.of(recompensas,
                linkTo(methodOn(RecompensaController.class).listarRecompensasPorUsuario(usuarioId)).withSelfRel()));
    }

    // Eliminar recompensa
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    @Operation(summary = "Eliminar recompensa", description = "Elimina una recompensa. Solo ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Recompensa eliminada", content = @Content),
            @ApiResponse(responseCode = "403", description = "Sin permisos", content = @Content)
    })
    public ResponseEntity<Void> eliminarRecompensa(
            @Parameter(description = "ID de la recompensa", example = "1") @PathVariable Long id) {
        recompensaService.eliminarRecompensa(id);
        return ResponseEntity.noContent().build();
    }
}