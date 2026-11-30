package com.petsalud.backendpetsalud.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class UsuarioMascotaTest {

    @Mock
    private MascotaRepository mascotaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private MascotaServiceImpl mascotaService;

    @Test
    void registrarMascota_conDatosValidos() {
        Usuario cliente = Usuario.builder().id(1L).nombre("Ana").email("ana@test.cl")
                .rol(Rol.CLIENTE).build();
        Mascota mascota = Mascota.builder().nombre("Luna").especie("Perro").build();
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(mascotaRepository.save(any(Mascota.class))).thenAnswer(inv -> inv.getArgument(0));

        Mascota resultado = mascotaService.registrarMascota(mascota, 1L);

        assertSame(cliente, resultado.getPropietario());
        assertEquals(Rol.CLIENTE, resultado.getPropietario().getRol());
        verify(mascotaRepository).save(any(Mascota.class));
    }

    @Test
    void registrarMascota_propietarioNoExiste() {
        Mascota mascota = Mascota.builder().nombre("Luna").especie("Perro").build();
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> mascotaService.registrarMascota(mascota, 99L));

        assertEquals("Propietario no encontrado", ex.getMessage());
        verify(mascotaRepository, never()).save(any(Mascota.class));
    }

    @Test
    void registrarMascota_nombreVacio() {
        Mascota mascota = Mascota.builder().nombre("").especie("Perro").build();

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> mascotaService.registrarMascota(mascota, 1L));

        assertEquals("El nombre de la mascota es obligatorio", ex.getMessage());
        verify(usuarioRepository, never()).findById(any());
        verify(mascotaRepository, never()).save(any(Mascota.class));
    }

    @Test
    void registrarMascota_especieNula() {
        Mascota mascota = Mascota.builder().nombre("Luna").build();

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> mascotaService.registrarMascota(mascota, 1L));

        assertEquals("La especie de la mascota es obligatoria", ex.getMessage());
        verify(mascotaRepository, never()).save(any(Mascota.class));
    }

    @Test
    void listarMascotasPorPropietario() {
        Usuario cliente = Usuario.builder().id(1L).nombre("Ana").rol(Rol.CLIENTE).build();
        Mascota m1 = Mascota.builder().id(1L).nombre("Luna").especie("Perro")
                .propietario(cliente).build();
        Mascota m2 = Mascota.builder().id(2L).nombre("Michi").especie("Gato")
                .propietario(cliente).build();
        when(mascotaRepository.findByPropietarioId(1L)).thenReturn(List.of(m1, m2));

        List<Mascota> resultado = mascotaService.listarMascotasPorPropietario(1L);

        assertEquals(2, resultado.size());
        assertSame(cliente, resultado.get(0).getPropietario());
        assertSame(cliente, resultado.get(1).getPropietario());
    }

    @Test
    void usuarioCliente_posiblelListaDeMascotas() {
        Usuario cliente = Usuario.builder().id(1L).nombre("Ana").email("ana@test.cl")
                .rol(Rol.CLIENTE).build();
        Mascota m1 = Mascota.builder().id(1L).nombre("Luna").especie("Perro")
                .propietario(cliente).build();
        Mascota m2 = Mascota.builder().id(2L).nombre("Michi").especie("Gato")
                .propietario(cliente).build();
        cliente.setMascotas(List.of(m1, m2));

        assertEquals(Rol.CLIENTE, cliente.getRol());
        assertEquals(2, cliente.getMascotas().size());
        for (Mascota m : cliente.getMascotas()) {
            assertFalse(m.getNombre().isBlank());
            assertFalse(m.getEspecie().isBlank());
            assertSame(cliente, m.getPropietario());
        }
    }

    @Test
    void obtenerMascotaPorId_existente_devuelveLaMascota() {
        Mascota mascota = Mascota.builder().id(1L).nombre("Luna").especie("Perro").build();
        when(mascotaRepository.findById(1L)).thenReturn(Optional.of(mascota));

        Optional<Mascota> resultado = mascotaService.obtenerMascotaPorId(1L);

        assertTrue(resultado.isPresent());
        assertSame(mascota, resultado.get());
    }

    @Test
    void actualizarMascota_existente_actualizaLosDatos() {
        Mascota existente = Mascota.builder().id(1L).nombre("Luna").especie("Perro").build();
        Mascota nuevos = Mascota.builder().nombre("Luna Grande").especie("Perro")
                .raza("Labrador").sexo("Hembra")
                .fechaNacimiento(LocalDate.of(2020, 5, 10)).build();
        when(mascotaRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(mascotaRepository.save(any(Mascota.class))).thenAnswer(inv -> inv.getArgument(0));

        Mascota resultado = mascotaService.actualizarMascota(1L, nuevos);

        assertEquals("Luna Grande", resultado.getNombre());
        assertEquals("Labrador", resultado.getRaza());
        assertEquals("Hembra", resultado.getSexo());
        assertEquals(LocalDate.of(2020, 5, 10), resultado.getFechaNacimiento());
    }

    @Test
    void actualizarMascota_inexistente_lanzaExcepcion() {
        when(mascotaRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> mascotaService.actualizarMascota(99L, Mascota.builder().build()));

        assertEquals("Mascota no encontrada", ex.getMessage());
        verify(mascotaRepository, never()).save(any(Mascota.class));
    }

    @Test
    void eliminarMascota_eliminaPorId() {
        mascotaService.eliminarMascota(1L);

        verify(mascotaRepository).deleteById(1L);
    }
}