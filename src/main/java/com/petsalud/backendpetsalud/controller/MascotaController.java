package com.petsalud.backendpetsalud.controller;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.service.MascotaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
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

        // Ordena enlaces dinámicos para endpoints
        private EntityModel<Mascota> mascotaEnlaces(Mascota mascota) {
                Long id = mascota.getId();
                EntityModel<Mascota> modelo = EntityModel.of(mascota,
                                linkTo(methodOn(MascotaController.class).obtenerMascotaPorId(id)).withSelfRel(),
                                linkTo(methodOn(CitaController.class).listarCitasPorMascota(id)).withRel("citas"),
                                linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(id))
                                                .withRel("expedientes"));
                if (mascota.getPropietario() != null) {
                        Long propietarioId = mascota.getPropietario().getId();
                        modelo.add(linkTo(methodOn(MascotaController.class)
                                        .listarMascotasPorPropietario(propietarioId))
                                        .withRel("mascotas-del-propietario"));
                }
                return modelo;
        }

        // Registrar mascota
        @Operation(summary = "Registrar una mascota", description = "Registra una mascota y la asocia al propietario indicado en la ruta. "
                        + "Un CLIENTE solo puede registrar mascotas para sí mismo; "
                        + "VETERINARIO y ADMIN pueden hacerlo para cualquier propietario.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Mascota registrada, con enlaces a sus recursos"),
                        @ApiResponse(responseCode = "403", description = "Sin token, o un CLIENTE intentó registrar para otro propietario", content = @Content)
        })
        @PostMapping("/propietario/{propietarioId}")
        @PreAuthorize("@acceso.esUsuario(#propietarioId, authentication)")
        public ResponseEntity<EntityModel<Mascota>> registrarMascota(
                        @Parameter(description = "Id del usuario propietario", example = "5") @PathVariable Long propietarioId,
                        @RequestBody Mascota mascota) {
                Mascota nuevaMascota = mascotaService.registrarMascota(mascota, propietarioId);
                return ResponseEntity.ok(mascotaEnlaces(nuevaMascota));
        }

        // Obtener mascota por Id
        @Operation(summary = "Obtener una mascota por id", description = "Devuelve los datos de una mascota con enlaces a sus citas y expediente. "
                        + "Un CLIENTE solo puede consultar sus propias mascotas.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Mascota encontrada, con enlaces a sus recursos"),
                        @ApiResponse(responseCode = "404", description = "No existe una mascota con ese id (para VETERINARIO y ADMIN)", content = @Content),
                        @ApiResponse(responseCode = "403", description = "Sin token, o la mascota pertenece a otro cliente", content = @Content)
        })
        @GetMapping("/{id}")
        @PreAuthorize("@acceso.esDuenoDeMascota(#id, authentication)")
        public ResponseEntity<EntityModel<Mascota>> obtenerMascotaPorId(
                        @Parameter(description = "Id de la mascota", example = "1") @PathVariable Long id) {
                return mascotaService.obtenerMascotaPorId(id)
                                .map(this::mascotaEnlaces)
                                .map(ResponseEntity::ok)
                                .orElse(ResponseEntity.notFound().build());
        }

        // Actualizar mascota
        @Operation(summary = "Actualizar una mascota", description = "Modifica nombre, especie, raza, fecha de nacimiento y sexo de una mascota. "
                        + "Un CLIENTE solo puede modificar sus propias mascotas.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Mascota actualizada, con enlaces a sus recursos"),
                        @ApiResponse(responseCode = "403", description = "Sin token, o la mascota pertenece a otro cliente", content = @Content)
        })
        @PutMapping("/{id}")
        @PreAuthorize("@acceso.esDuenoDeMascota(#id, authentication)")
        public ResponseEntity<EntityModel<Mascota>> actualizarMascota(
                        @Parameter(description = "Id de la mascota a modificar", example = "1") @PathVariable Long id,
                        @RequestBody Mascota mascota) {
                Mascota mascotaActualizada = mascotaService.actualizarMascota(id, mascota);
                return ResponseEntity.ok(mascotaEnlaces(mascotaActualizada));
        }

        // Eliminar mascota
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

        // Listar mascotas por propietario
        @Operation(summary = "Listar las mascotas de un propietario", description = "Devuelve todas las mascotas de un usuario, cada una con sus enlaces. "
                        + "Un CLIENTE solo puede consultar su propia lista.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Mascotas del propietario (puede venir vacía)"),
                        @ApiResponse(responseCode = "403", description = "Sin token, o un CLIENTE pidió la lista de otro usuario", content = @Content)
        })
        @GetMapping("/propietario/{propietarioId}")
        @PreAuthorize("@acceso.esUsuario(#propietarioId, authentication)")
        public ResponseEntity<CollectionModel<EntityModel<Mascota>>> listarMascotasPorPropietario(
                        @Parameter(description = "Id del usuario propietario", example = "5") @PathVariable Long propietarioId) {
                List<EntityModel<Mascota>> mascotas = mascotaService.listarMascotasPorPropietario(propietarioId)
                                .stream()
                                .map(this::mascotaEnlaces)
                                .toList();
                return ResponseEntity.ok(CollectionModel.of(mascotas,
                                linkTo(methodOn(MascotaController.class).listarMascotasPorPropietario(propietarioId))
                                                .withSelfRel()));
        }
}