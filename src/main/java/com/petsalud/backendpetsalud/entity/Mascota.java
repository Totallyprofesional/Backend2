package com.petsalud.backendpetsalud.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

@Entity
@Schema(description = "Mascota registrada con dueño")
@Table(name = "mascotas")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Mascota {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "Identificador generado por el sistema", example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @Schema(description = "Nombre de la mascota (obligatorio)", example = "Luna")
    private String nombre;

    @Schema(description = "Especie (obligatoria)", example = "Perro")
    private String especie;

    @Schema(description = "Raza de la mascota", example = "Labrador")
    private String raza;

    @Schema(description = "Fecha de nacimiento, formato AAAA-MM-DD", example = "2020-05-10")
    private LocalDate fechaNacimiento;

    @Schema(description = "Sexo de la mascota", example = "Hembra")
    private String sexo;

    // Relaciones
    @Schema(description = "Propietario: lo asigna el sistema a partir del id de la ruta", accessMode = Schema.AccessMode.READ_ONLY)
    @ManyToOne
    @JoinColumn(name = "usuario_id")
    private Usuario propietario;

    @Schema(description = "Citas de la mascota; se gestionan en /api/citas", accessMode = Schema.AccessMode.READ_ONLY)
    @OneToMany(mappedBy = "mascota", cascade = CascadeType.ALL)
    private List<Cita> citas;

    @Schema(description = "Expediente médico; se gestiona en /api/expedientes", accessMode = Schema.AccessMode.READ_ONLY)
    @OneToMany(mappedBy = "mascota", cascade = CascadeType.ALL)
    private List<ExpedienteMedico> expedientesMedicos;
}
