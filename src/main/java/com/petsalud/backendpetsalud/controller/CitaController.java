package com.petsalud.backendpetsalud.controller;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import java.time.LocalDateTime;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.service.CitaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/citas")
@Tag(name = "Citas", description = "Agendamiento y seguimiento de citas veterinarias")
@PreAuthorize("hasAnyAuthority('CLIENTE', 'VETERINARIO', 'ADMIN')")
public class CitaController {

        @Autowired
        private CitaService citaService;

        // Ordena enlaces dinámicos para endpoints
        private EntityModel<Cita> citaEnlaces(Cita cita) {
                EntityModel<Cita> modelo = EntityModel.of(cita,
                                linkTo(methodOn(CitaController.class).obtenerCitaPorId(cita.getId())).withSelfRel());
                if (cita.getMascota() != null) {
                        Long mascotaId = cita.getMascota().getId();
                        modelo.add(linkTo(methodOn(MascotaController.class).obtenerMascotaPorId(mascotaId))
                                        .withRel("mascota"));
                        modelo.add(linkTo(
                                        methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(mascotaId))
                                        .withRel("expedientes"));
                }
                if (cita.getVeterinario() != null) {
                        Long veterinarioId = cita.getVeterinario().getId();
                        modelo.add(linkTo(methodOn(CitaController.class).listarCitasPorVeterinario(veterinarioId))
                                        .withRel("citas-del-veterinario"));
                }
                return modelo;
        }

        // Agendar cita
        @Operation(summary = "Agendar una cita", description = "Agenda una cita para una mascota con un veterinario en una fecha y hora. "
                        + "La cita queda con estado Agendada. Disponible para CLIENTE, VETERINARIO y ADMIN.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Cita agendada, con enlaces a sus recursos"),
                        @ApiResponse(responseCode = "403", description = "Sin token válido", content = @Content)
        })
        @PostMapping
        public ResponseEntity<EntityModel<Cita>> agendarCita(
                        @Parameter(description = "Id de la mascota", example = "1") @RequestParam Long mascotaId,
                        @Parameter(description = "Id del usuario veterinario", example = "2") @RequestParam Long veterinarioId,
                        @Parameter(description = "Fecha y hora, formato AAAA-MM-DDThh:mm:ss", example = "2026-12-20T10:00:00") @RequestParam String fechaHora,
                        @Parameter(description = "Motivo de la consulta", example = "Vacuna anual") @RequestParam String motivo) {
                LocalDateTime fechaHoraParsed = LocalDateTime.parse(fechaHora);
                Cita nuevaCita = citaService.agendarCita(mascotaId, veterinarioId, fechaHoraParsed, motivo);
                return ResponseEntity.ok(citaEnlaces(nuevaCita));
        }

        // Obteber cita por id
        @Operation(summary = "Obtener una cita por id", description = "Devuelve los datos de una cita con enlaces a su mascota y expediente.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Cita encontrada, con enlaces a sus recursos"),
                        @ApiResponse(responseCode = "404", description = "No existe una cita con ese id", content = @Content),
                        @ApiResponse(responseCode = "403", description = "Sin token válido", content = @Content)
        })
        @GetMapping("/{id}")
        public ResponseEntity<EntityModel<Cita>> obtenerCitaPorId(
                        @Parameter(description = "Id de la cita", example = "1") @PathVariable Long id) {
                return citaService.obtenerCitaPorId(id)
                                .map(this::citaEnlaces)
                                .map(ResponseEntity::ok)
                                .orElse(ResponseEntity.notFound().build());
        }

        // Actualizar estado de cita
        @Operation(summary = "Actualizar el estado de una cita", description = "Cambia el estado de una cita: Agendada, Completada o Cancelada. Requiere rol VETERINARIO o ADMIN.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Estado actualizado, con enlaces a sus recursos"),
                        @ApiResponse(responseCode = "403", description = "Sin token ni rol VETERINARIO o ADMIN", content = @Content),
                        @ApiResponse(responseCode = "403", description = "Sin token ni rol VETERINARIO o ADMIN", content = @Content)
        })
        @PutMapping("/{id}/estado")
        @PreAuthorize("hasAnyAuthority('VETERINARIO', 'ADMIN')")
        public ResponseEntity<EntityModel<Cita>> actualizarEstadoCita(
                        @Parameter(description = "Id de la cita", example = "1") @PathVariable Long id,
                        @Parameter(description = "Nuevo estado de la cita", example = "Completada") @RequestParam String estado) {
                Cita citaActualizada = citaService.actualizarEstadoCita(id, estado);
                return ResponseEntity.ok(citaEnlaces(citaActualizada));
        }

        // Cancelar cita
        @Operation(summary = "Cancelar una cita", description = "Elimina una cita del sistema. Requiere rol ADMIN.")
        @ApiResponses({
                        @ApiResponse(responseCode = "204", description = "Cita cancelada, sin contenido en la respuesta"),
                        @ApiResponse(responseCode = "403", description = "Sin token o sin rol ADMIN", content = @Content)
        })
        @DeleteMapping("/{id}")
        @PreAuthorize("hasAuthority('ADMIN')")
        public ResponseEntity<Void> cancelarCita(@PathVariable Long id) {
                citaService.cancelarCita(id);
                return ResponseEntity.noContent().build();
        }

        // Listar citas por mascota
        @Operation(summary = "Listar las citas de una mascota", description = "Devuelve todas las citas de una mascota, cada una con sus enlaces.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Citas de la mascota (puede venir vacía)"),
                        @ApiResponse(responseCode = "403", description = "Sin token válido", content = @Content)
        })
        @GetMapping("/mascota/{mascotaId}")
        public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarCitasPorMascota(
                        @Parameter(description = "Id de la mascota", example = "1") @PathVariable Long mascotaId) {
                List<EntityModel<Cita>> citas = citaService.listarCitasPorMascota(mascotaId)
                                .stream()
                                .map(this::citaEnlaces)
                                .toList();
                return ResponseEntity.ok(CollectionModel.of(citas,
                                linkTo(methodOn(CitaController.class).listarCitasPorMascota(mascotaId)).withSelfRel()));
        }

        // Listar citas por veterinario
        @Operation(summary = "Listar las citas de un veterinario", description = "Devuelve las citas asignadas a un veterinario. Requiere rol VETERINARIO o ADMIN.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Citas del veterinario (puede venir vacía)"),
                        @ApiResponse(responseCode = "403", description = "Sin token o sin rol VETERINARIO o ADMIN", content = @Content)
        })
        @GetMapping("/veterinario/{veterinarioId}")
        @PreAuthorize("hasAnyAuthority('VETERINARIO', 'ADMIN')")
        public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarCitasPorVeterinario(
                        @Parameter(description = "Id del usuario veterinario", example = "2") @PathVariable Long veterinarioId) {
                List<EntityModel<Cita>> citas = citaService.listarCitasPorVeterinario(veterinarioId)
                                .stream()
                                .map(this::citaEnlaces)
                                .toList();
                return ResponseEntity.ok(CollectionModel.of(citas,
                                linkTo(methodOn(CitaController.class).listarCitasPorVeterinario(veterinarioId))
                                                .withSelfRel()));
        }

        // Listar citas entre fechas
        @Operation(summary = "Listar citas entre dos fechas", description = "Devuelve las citas cuya fecha está dentro del rango indicado. Requiere rol VETERINARIO o ADMIN.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Citas del rango (puede venir vacía)"),
                        @ApiResponse(responseCode = "403", description = "Sin token o sin rol VETERINARIO o ADMIN", content = @Content)
        })
        @GetMapping("/entre-fechas")
        @PreAuthorize("hasAnyAuthority('VETERINARIO', 'ADMIN')")
        public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarCitasEntreFechas(
                        @Parameter(description = "Inicio del rango, formato AAAA-MM-DDThh:mm:ss", example = "2026-12-01T00:00:00") @RequestParam String inicio,
                        @Parameter(description = "Fin del rango, formato AAAA-MM-DDThh:mm:ss", example = "2026-12-31T23:59:59") @RequestParam String fin) {
                LocalDateTime inicioParsed = LocalDateTime.parse(inicio);
                LocalDateTime finParsed = LocalDateTime.parse(fin);
                List<EntityModel<Cita>> citas = citaService.listarCitasEntreFechas(inicioParsed, finParsed)
                                .stream()
                                .map(this::citaEnlaces)
                                .toList();
                return ResponseEntity.ok(CollectionModel.of(citas,
                                linkTo(methodOn(CitaController.class).listarCitasEntreFechas(inicio, fin))
                                                .withSelfRel()));
        }
}
