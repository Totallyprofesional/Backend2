package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.service.MascotaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/mascotas")
@Tag(name = "Mascotas", description = "Gestión de mascotas y su relación con el propietario")
@PreAuthorize("hasAnyAuthority('CLIENTE', 'VETERINARIO', 'ADMIN')")
public class MascotaController {

    @Autowired
    private MascotaService mascotaService;

    // Registrar Mascota
    @Operation(summary = "Registrar una mascota", description = "Registra una mascota y la asocia al propietario indicado en la ruta. "
            + "Un CLIENTE solo puede registrar mascotas para sí mismo; "
            + "VETERINARIO y ADMIN pueden hacerlo para cualquier propietario.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascota registrada", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Mascota.class))),
            @ApiResponse(responseCode = "403", description = "Sin token, o un CLIENTE intentó registrar para otro propietario", content = @Content)
    })
    @PostMapping("/propietario/{propietarioId}")
    @PreAuthorize("@acceso.esUsuario(#propietarioId, authentication)")
    public ResponseEntity<Mascota> registrarMascota(
            @Parameter(description = "Id del usuario propietario", example = "5") @PathVariable Long propietarioId,
            @RequestBody Mascota mascota) {
        Mascota nuevaMascota = mascotaService.registrarMascota(mascota, propietarioId);
        return ResponseEntity.ok(nuevaMascota);
    }

    // Ver Mascota por Id
    @Operation(summary = "Obtener una mascota por id", description = "Devuelve los datos de una mascota. Un CLIENTE solo puede consultar sus propias mascotas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascota encontrada", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Mascota.class))),
            @ApiResponse(responseCode = "404", description = "No existe una mascota con ese id (para VETERINARIO y ADMIN)", content = @Content),
            @ApiResponse(responseCode = "403", description = "Sin token, o la mascota pertenece a otro cliente", content = @Content)
    })
    @GetMapping("/{id}")
    @PreAuthorize("@acceso.esDuenoDeMascota(#id, authentication)")
    public ResponseEntity<Mascota> obtenerMascotaPorId(
            @Parameter(description = "Id de la mascota", example = "1") @PathVariable Long id) {
        return mascotaService.obtenerMascotaPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Actualizar Mascota
    @Operation(summary = "Actualizar una mascota", description = "Modifica nombre, especie, raza, fecha de nacimiento y sexo de una mascota. "
            + "Un CLIENTE solo puede modificar sus propias mascotas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascota actualizada", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Mascota.class))),
            @ApiResponse(responseCode = "403", description = "Sin token, o la mascota pertenece a otro cliente", content = @Content)
    })
    @PutMapping("/{id}")
    @PreAuthorize("@acceso.esDuenoDeMascota(#id, authentication)")
    public ResponseEntity<Mascota> actualizarMascota(
            @Parameter(description = "Id de la mascota a modificar", example = "1") @PathVariable Long id,
            @RequestBody Mascota mascota) {
        Mascota mascotaActualizada = mascotaService.actualizarMascota(id, mascota);
        return ResponseEntity.ok(mascotaActualizada);
    }

    // Eliminar Mascota
    @Operation(summary = "Eliminar una mascota", description = "Elimina una mascota del sistema. Requiere rol ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Mascota eliminada, sin contenido en la respuesta"),
            @ApiResponse(responseCode = "403", description = "Sin token o sin rol ADMIN", content = @Content)
    })
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<Void> eliminarMascota(
            @Parameter(description = "Id de la mascota a eliminar", example = "1") @PathVariable Long id) {
        mascotaService.eliminarMascota(id);
        return ResponseEntity.noContent().build();
    }

    // Listar Mascotas por dueño
    @Operation(summary = "Listar las mascotas de un propietario", description = "Devuelve todas las mascotas de un usuario. "
            + "Un CLIENTE solo puede consultar su propia lista.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascotas del propietario (puede venir vacía)", content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = Mascota.class)))),
            @ApiResponse(responseCode = "403", description = "Sin token, o un CLIENTE pidió la lista de otro usuario", content = @Content)
    })
    @GetMapping("/propietario/{propietarioId}")
    @PreAuthorize("@acceso.esUsuario(#propietarioId, authentication)")
    public ResponseEntity<List<Mascota>> listarMascotasPorPropietario(
            @Parameter(description = "Id del usuario propietario", example = "5") @PathVariable Long propietarioId) {
        List<Mascota> mascotas = mascotaService.listarMascotasPorPropietario(propietarioId);
        return ResponseEntity.ok(mascotas);
    }
}