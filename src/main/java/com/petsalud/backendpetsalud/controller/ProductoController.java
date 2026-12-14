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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.service.ProductoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/productos")
@Tag(name = "Productos", description = "Gestión del catálogo e inventario de productos")
@PreAuthorize("hasAnyAuthority('CLIENTE', 'VETERINARIO', 'ADMIN')")
public class ProductoController {
  
        @Autowired
        private ProductoService productoService;

        // Ordena enlaces dinámicos para endpoints
        private EntityModel<Producto> productoEnlaces(Producto producto) {
                Long id = producto.getId();
                EntityModel<Producto> modelo = EntityModel.of(producto,
                                linkTo(methodOn(ProductoController.class).obtenerProductoPorId(id)).withSelfRel(),
                                linkTo(methodOn(ProductoController.class).listarProductos()).withRel("productos"));
                if (producto.getCategoria() != null) {
                        modelo.add(linkTo(methodOn(ProductoController.class)
                                        .listarProductosPorCategoria(producto.getCategoria()))
                                        .withRel("misma-categoria"));
                }
                return modelo;
        }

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
                        @ApiResponse(responseCode = "200", description = "Producto creado, con enlaces a sus recursos"),
                        @ApiResponse(responseCode = "403", description = "Sin token o sin rol ADMIN", content = @Content)
        })
        @PostMapping
        @PreAuthorize("hasAuthority('ADMIN')")
        public ResponseEntity<EntityModel<Producto>> agregarProducto(@RequestBody Producto producto) {
                Producto nuevoProducto = productoService.agregarProducto(producto);
                return ResponseEntity.ok(productoEnlaces(nuevoProducto));
        }

        // Obtener producto
        @Operation(summary = "Obtener un producto por id", description = "Devuelve los datos de un producto. Disponible para CLIENTE, VETERINARIO y ADMIN.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Producto encontrado, con enlaces a sus recursos"),
                        @ApiResponse(responseCode = "404", description = "No existe un producto con ese id", content = @Content),
                        @ApiResponse(responseCode = "403", description = "Sin token válido", content = @Content)
        })
        @GetMapping("/{id}")
        public ResponseEntity<EntityModel<Producto>> obtenerProductoPorId(
                        @Parameter(description = "Id del producto", example = "1") @PathVariable Long id) {
                return productoService.obtenerProductoPorId(id)
                                .map(this::productoEnlaces)
                                .map(ResponseEntity::ok)
                                .orElse(ResponseEntity.notFound().build());
        }

        // Actualizar producto
        @Operation(
                summary = "Actualizar un producto", 
                description = "Modifica los datos de un producto existente. Requiere rol ADMIN.")
        @io.swagger.v3.oas.annotations.parameters.RequestBody(
                description = "Nuevos datos del producto", 
                required = true, 
                content = @Content(
                        mediaType = "application/json", 
                        schema = @Schema(implementation = Producto.class), 
                        examples = @ExampleObject(name = "Producto actualizado", value = """
                        {
                          "nombre": "Antipulgas Frontline",
                          "descripcion": "Pipeta antipulgas para perros medianos",
                          "precio": 13990,
                          "stock": 40,
                          "categoria": "Medicamentos"
                        }
                        """)))
        @ApiResponses({
                @ApiResponse(responseCode = "200", description = "Producto actualizado, con enlaces a sus recursos"),
                @ApiResponse(responseCode = "403", description = "Sin token o sin rol ADMIN", content = @Content),
        })
        @PutMapping("/{id}")
        @PreAuthorize("hasAuthority('ADMIN')")
        public ResponseEntity<EntityModel<Producto>> actualizarProducto(
                        @Parameter(description = "Id del producto a modificar", example = "1") @PathVariable Long id,
                        @RequestBody Producto producto) {
                Producto productoActualizado = productoService.actualizarProducto(id, producto);
                return ResponseEntity.ok(productoEnlaces(productoActualizado));
        }

        // Eliminar producto
        @Operation(
                summary = "Eliminar un producto", 
                description = "Elimina un producto del inventario. Requiere rol ADMIN.")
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
        @Operation(
                summary = "Listar todos los productos", 
                description = "Devuelve el catálogo completo. Disponible para CLIENTE, VETERINARIO y ADMIN.")
        @ApiResponses({       
                @ApiResponse(responseCode = "200", description = "Lista de productos (puede venir vacía)"),
                @ApiResponse(responseCode = "403", description = "Sin token válido", content = @Content),
        })
        @GetMapping
        public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarProductos() {
                List<EntityModel<Producto>> productos = productoService.listarProductos()
                .stream()
                .map(this::productoEnlaces)
                .toList();
        return ResponseEntity.ok(CollectionModel.of(productos,
                linkTo(methodOn(ProductoController.class).listarProductos()).withSelfRel()));       
        }

        // Listar productos por categoría
        @Operation(
                summary = "Listar productos por categoría", 
                description = "Filtra el catálogo por categoría, por ejemplo Medicamentos, Accesorios o Alimentos.")
        @ApiResponses({        
                @ApiResponse(responseCode = "200", description = "Productos de la categoría (puede venir vacía)"),
                @ApiResponse(responseCode = "403", description = "Sin token válido", content = @Content)

        })
        @GetMapping("/categoria")
        public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarProductosPorCategoria(
                        @Parameter(description = "Nombre de la categoría", example = "Medicamentos") @RequestParam String categoria) {
                List<EntityModel<Producto>> productos = productoService.listarProductosPorCategoria(categoria)
                .stream()
                .map(this::productoEnlaces)
                .toList();
        return ResponseEntity.ok(CollectionModel.of(productos,
                linkTo(methodOn(ProductoController.class).listarProductosPorCategoria(categoria)).withSelfRel()));
        }

        // Listar productos con stock bajos
        @Operation(
                summary = "Listar productos con stock bajo", 
                description = "Devuelve los productos cuyo stock está bajo la cantidad indicada, "
                        + "útil para reabastecimiento. Requiere rol ADMIN.")
        @ApiResponses({
                @ApiResponse(responseCode = "200", description = "Productos con stock bajo (puede venir vacía)"),
                @ApiResponse(responseCode = "403", description = "Sin token o sin rol ADMIN"),
        })
        @GetMapping("/stock-bajo")
        @PreAuthorize("hasAuthority('ADMIN')")
        public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarProductosConStockBajo(
                        @Parameter(description = "Cantidad umbral: se listan los productos con menos stock que esto", example = "10") @RequestParam Integer cantidad) {
                 List<EntityModel<Producto>> productos = productoService.listarProductosConStockBajo(cantidad)
                .stream()
                .map(this::productoEnlaces)
                .toList();
        return ResponseEntity.ok(CollectionModel.of(productos,
                linkTo(methodOn(ProductoController.class).listarProductosConStockBajo(cantidad)).withSelfRel()));
        }
}