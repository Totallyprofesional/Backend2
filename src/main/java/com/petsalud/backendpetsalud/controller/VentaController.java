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

import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.service.VentaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/ventas")
@PreAuthorize("hasAnyAuthority('CLIENTE', 'VETERINARIO', 'ADMIN')")
@Tag(name = "Ventas", description = "Compras de productos. Cada cliente solo ve sus propias ventas; ADMIN ve todas")
public class VentaController {

    @Autowired
    private VentaService ventaService;

    // Ordena enlaces dinámicos para endpoints
    private EntityModel<Venta> ventaEnlaces(Venta venta) {
        EntityModel<Venta> modelo = EntityModel.of(venta,
                linkTo(methodOn(VentaController.class).obtenerVentaPorId(venta.getId())).withSelfRel());

        if (venta.getUsuario() != null) {
            modelo.add(linkTo(methodOn(VentaController.class).listarVentasPorUsuario(venta.getUsuario().getId()))
                    .withRel("ventas-del-usuario"));
        }
        return modelo;
    }

    // Realizar venta
    @PostMapping
    @PreAuthorize("@acceso.esUsuario(#usuarioId, authentication)")
    @Operation(summary = "Realizar venta", description = "Crea una venta para el usuario con la lista de IDs de productos. El total se calcula en el servidor.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Venta creada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content),
            @ApiResponse(responseCode = "403", description = "Sin permisos", content = @Content),
            @ApiResponse(responseCode = "404", description = "Usuario o producto no encontrado", content = @Content)
    })
    public ResponseEntity<EntityModel<Venta>> realizarVenta(
            @Parameter(description = "ID del usuario que compra", example = "5") @RequestParam Long usuarioId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Lista de IDs de los productos", content = @Content(examples = @ExampleObject(value = "[1, 2]"))) @RequestBody List<Long> productosIds) {
        Venta nuevaVenta = ventaService.realizarVenta(usuarioId, productosIds);
        return ResponseEntity.ok(ventaEnlaces(nuevaVenta));
    }

    // Obtener venta por id
    @GetMapping("/{id}")
    @PreAuthorize("@acceso.esDuenoDeVenta(#id, authentication)")
    @Operation(summary = "Obtener venta por ID", description = "Solo el dueño de la venta, VETERINARIO o ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Venta encontrada"),
            @ApiResponse(responseCode = "403", description = "No es dueño de la venta", content = @Content),
            @ApiResponse(responseCode = "404", description = "Venta no encontrada", content = @Content)
    })
    public ResponseEntity<EntityModel<Venta>> obtenerVentaPorId(
            @Parameter(description = "ID de la venta", example = "1") @PathVariable Long id) {
        return ventaService.obtenerVentaPorId(id)
                .map(this::ventaEnlaces)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Listar ventas por usuario
    @GetMapping("/usuario/{usuarioId}")
    @PreAuthorize("@acceso.esUsuario(#usuarioId, authentication)")
    @Operation(summary = "Listar ventas de un usuario", description = "Un cliente solo puede consultar sus propias ventas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de ventas"),
            @ApiResponse(responseCode = "403", description = "Consulta ventas de otro usuario", content = @Content)
    })
    public ResponseEntity<CollectionModel<EntityModel<Venta>>> listarVentasPorUsuario(
            @Parameter(description = "ID del usuario", example = "5") @PathVariable Long usuarioId) {
        List<EntityModel<Venta>> ventas = ventaService.listarVentasPorUsuario(usuarioId)
                .stream()
                .map(this::ventaEnlaces)
                .toList();
        return ResponseEntity.ok(CollectionModel.of(ventas,
                linkTo(methodOn(VentaController.class).listarVentasPorUsuario(usuarioId)).withSelfRel()));
    }

    // Listar todas las ventas
    @GetMapping
    @PreAuthorize("hasAuthority('ADMIN')")
    @Operation(summary = "Listar todas las ventas", description = "Solo ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de todas las ventas"),
            @ApiResponse(responseCode = "403", description = "Sin permisos", content = @Content)
    })
    public ResponseEntity<CollectionModel<EntityModel<Venta>>> listarTodasLasVentas() {
        List<EntityModel<Venta>> ventas = ventaService.listarTodasLasVentas()
                .stream()
                .map(this::ventaEnlaces)
                .toList();
        return ResponseEntity.ok(CollectionModel.of(ventas,
                linkTo(methodOn(VentaController.class).listarTodasLasVentas()).withSelfRel()));
    }
}