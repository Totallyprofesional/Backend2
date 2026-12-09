package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.service.ProductoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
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
@RequestMapping("/api/productos")
@Tag(name = "Productos", description = "Gestión del catálogo e inventario de productos")
@PreAuthorize("hasAnyAuthority('CLIENTE', 'VETERINARIO', 'ADMIN')")
public class ProductoController {

    @Autowired
    private ProductoService productoService;

    // Agregar Producto
    @Operation(summary = "Agregar un producto", description = "Crea un producto en el inventario. Requiere rol ADMIN.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Datos del producto a crear", required = true, content = @Content(mediaType = "application/json", schema = @Schema(implementation = Producto.class), examples = @ExampleObject(name = "Producto de ejemplo", value = """
            {
              "nombre": "Antipulgas Frontline",
              "descripcion": "Pipeta antipulgas para perros medianos",
              "precio": 12990,
              "stock": 25,
              "categoria": "Medicamentos"
            }
            """)))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto creado correctamente", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Producto.class))),
            @ApiResponse(responseCode = "403", description = "Sin token o sin rol ADMIN", content = @Content)
    })
    @PostMapping
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<Producto> agregarProducto(@RequestBody Producto producto) {
        Producto nuevoProducto = productoService.agregarProducto(producto);
        return ResponseEntity.ok(nuevoProducto);
    }

    // Obtener producto
    @Operation(summary = "Obtener un producto por id", description = "Devuelve los datos de un producto. Disponible para CLIENTE, VETERINARIO y ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto encontrado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Producto.class))),
            @ApiResponse(responseCode = "404", description = "No existe un producto con ese id", content = @Content),
            @ApiResponse(responseCode = "403", description = "Sin token válido", content = @Content)
    })
    @GetMapping("/{id}")
    public ResponseEntity<Producto> obtenerProductoPorId(
            @Parameter(description = "Id del producto", example = "1") @PathVariable Long id) {
        return productoService.obtenerProductoPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Actualizar producto
    @Operation(summary = "Actualizar un producto", description = "Modifica los datos de un producto existente. Requiere rol ADMIN.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Nuevos datos del producto", required = true, content = @Content(mediaType = "application/json", schema = @Schema(implementation = Producto.class), examples = @ExampleObject(name = "Producto actualizado", value = """
            {
              "nombre": "Antipulgas Frontline",
              "descripcion": "Pipeta antipulgas para perros medianos",
              "precio": 13990,
              "stock": 40,
              "categoria": "Medicamentos"
            }
            """)))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto actualizado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Producto.class))),
            @ApiResponse(responseCode = "403", description = "Sin token o sin rol ADMIN", content = @Content)
    })
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<Producto> actualizarProducto(
            @Parameter(description = "Id del producto a modificar", example = "1") @PathVariable Long id,
            @RequestBody Producto producto) {
        Producto productoActualizado = productoService.actualizarProducto(id, producto);
        return ResponseEntity.ok(productoActualizado);
    }

    // Eliminar producto
    @Operation(summary = "Eliminar un producto", description = "Elimina un producto del inventario. Requiere rol ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Producto eliminado, sin contenido en la respuesta"),
            @ApiResponse(responseCode = "403", description = "Sin token o sin rol ADMIN", content = @Content)
    })
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<Void> eliminarProducto(
            @Parameter(description = "Id del producto a eliminar", example = "1") @PathVariable Long id) {
        productoService.eliminarProducto(id);
        return ResponseEntity.noContent().build();
    }

    // Listar productos
    @Operation(summary = "Listar todos los productos", description = "Devuelve el catálogo completo. Disponible para CLIENTE, VETERINARIO y ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de productos (puede venir vacía)", content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = Producto.class)))),
            @ApiResponse(responseCode = "403", description = "Sin token válido", content = @Content)
    })
    @GetMapping
    public ResponseEntity<List<Producto>> listarProductos() {
        List<Producto> productos = productoService.listarProductos();
        return ResponseEntity.ok(productos);
    }

    // Listar productos por categoría
    @Operation(summary = "Listar productos por categoría", description = "Filtra el catálogo por categoría, por ejemplo Medicamentos, Accesorios o Alimentos.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Productos de la categoría (puede venir vacía)", content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = Producto.class)))),
            @ApiResponse(responseCode = "403", description = "Sin token válido", content = @Content)
    })
    @GetMapping("/categoria")
    public ResponseEntity<List<Producto>> listarProductosPorCategoria(
            @Parameter(description = "Nombre de la categoría", example = "Medicamentos") @RequestParam String categoria) {
        List<Producto> productos = productoService.listarProductosPorCategoria(categoria);
        return ResponseEntity.ok(productos);
    }

    // Listar productos con stock bajos
    @Operation(summary = "Listar productos con stock bajo", description = "Devuelve los productos cuyo stock está bajo la cantidad indicada, "
            + "útil para reabastecimiento. Requiere rol ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Productos con stock bajo (puede venir vacía)", content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = Producto.class)))),
            @ApiResponse(responseCode = "403", description = "Sin token o sin rol ADMIN", content = @Content)
    })
    @GetMapping("/stock-bajo")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<List<Producto>> listarProductosConStockBajo(
            @Parameter(description = "Cantidad umbral: se listan los productos con menos stock que esto", example = "10") @RequestParam Integer cantidad) {
        List<Producto> productos = productoService.listarProductosConStockBajo(cantidad);
        return ResponseEntity.ok(productos);
    }
}