package com.petsalud.backendpetsalud.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
public class CitaServiceImplTest {

    @Mock
    private CitaRepository citaRepository;

    @Mock
    private MascotaRepository mascotaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private CitaServiceImpl citaService;

    private Usuario propietario;
    private Usuario veterinario;
    private Mascota mascota;
    private LocalDateTime fecha;

    @BeforeEach
    void setUp() {
        propietario = Usuario.builder().id(1L).nombre("Ana").apellido("Perez")
                .email("ana@test.cl").rol(Rol.CLIENTE).build();
        veterinario = Usuario.builder().id(2L).nombre("Vet").apellido("Uno")
                .email("vet@test.cl").rol(Rol.VETERINARIO).build();
        mascota = Mascota.builder().id(10L).nombre("Luna").especie("Perro")
                .propietario(propietario).build();
        fecha = LocalDateTime.of(2026, 12, 1, 10, 0);
    }

    @Test
    void agendarCita_DatosValidos() {
        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(veterinario));
        when(citaRepository.existsByVeterinarioIdAndFechaHora(2L, fecha)).thenReturn(false);
        when(citaRepository.save(any(Cita.class))).thenAnswer(inv -> inv.getArgument(0));

        Cita resultado = citaService.agendarCita(10L, 2L, fecha, "Vacuna");

        assertEquals("Agendada", resultado.getEstado());
        assertEquals(fecha, resultado.getFechaHora());
        assertSame(veterinario, resultado.getVeterinario());
        assertSame(mascota, resultado.getMascota());
        verify(citaRepository).save(any(Cita.class));
    }

    @Test
    void agendarCita_MascotaNoExiste() {
        when(mascotaRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> citaService.agendarCita(99L, 2L, fecha, "Vacuna"));

        assertEquals("Mascota no encontrada", ex.getMessage());
        verify(citaRepository, never()).save(any(Cita.class));
    }

    @Test
    void agendarCita_VeterinarioNoExiste() {
        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> citaService.agendarCita(10L, 99L, fecha, "Vacuna"));

        assertEquals("Veterinario no encontrado", ex.getMessage());
        verify(citaRepository, never()).save(any(Cita.class));
    }

    @Test
    void agendarCita_mascotaConPropietario() {
        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(veterinario));
        when(citaRepository.existsByVeterinarioIdAndFechaHora(2L, fecha)).thenReturn(false);
        when(citaRepository.save(any(Cita.class))).thenAnswer(inv -> inv.getArgument(0));

        Cita resultado = citaService.agendarCita(10L, 2L, fecha, "Vacuna");

        assertNotNull(resultado.getMascota().getPropietario());
        assertSame(propietario, resultado.getMascota().getPropietario());
    }

    @Test
    void agendarCita_mascotaSinPropietario() {
        Mascota sinDueno = Mascota.builder().id(11L).nombre("Rocky").especie("Gato").build();
        when(mascotaRepository.findById(11L)).thenReturn(Optional.of(sinDueno));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(veterinario));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> citaService.agendarCita(11L, 2L, fecha, "Control"));

        assertEquals("La mascota no tiene propietario", ex.getMessage());
        verify(citaRepository, never()).save(any(Cita.class));
    }

    @Test
    void agendarCita_usuarioNoEsVeterinario() {
        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(propietario));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> citaService.agendarCita(10L, 1L, fecha, "Control"));

        assertEquals("El usuario no es veterinario", ex.getMessage());
        verify(citaRepository, never()).save(any(Cita.class));
    }

    @Test
    void obtenerCitaPorId_existente() {
        Cita cita = Cita.builder().id(5L).estado("Agendada").build();
        when(citaRepository.findById(5L)).thenReturn(Optional.of(cita));

        Optional<Cita> resultado = citaService.obtenerCitaPorId(5L);

        assertTrue(resultado.isPresent());
        assertSame(cita, resultado.get());
    }

    @Test
    void obtenerCitaPorId_inexistente() {
        when(citaRepository.findById(99L)).thenReturn(Optional.empty());

        assertFalse(citaService.obtenerCitaPorId(99L).isPresent());
    }

    @Test
    void actualizarEstadoCita_existente() {
        Cita cita = Cita.builder().id(5L).estado("Agendada").build();
        when(citaRepository.findById(5L)).thenReturn(Optional.of(cita));
        when(citaRepository.save(any(Cita.class))).thenAnswer(inv -> inv.getArgument(0));

        Cita resultado = citaService.actualizarEstadoCita(5L, "Completada");

        assertEquals("Completada", resultado.getEstado());
        verify(citaRepository).save(cita);
    }

    @Test
    void actualizarEstadoCita_inexistente() {
        when(citaRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> citaService.actualizarEstadoCita(99L, "Completada"));

        assertEquals("Cita no encontrada", ex.getMessage());
        verify(citaRepository, never()).save(any(Cita.class));
    }

    @Test
    void cancelarCita_eliminaLaCitaPorId() {
        citaService.cancelarCita(5L);

        verify(citaRepository).deleteById(5L);
    }

    @Test
    void listarCitasPorMascota() {
        Cita c1 = Cita.builder().id(1L).build();
        Cita c2 = Cita.builder().id(2L).build();
        when(citaRepository.findByMascotaId(10L)).thenReturn(List.of(c1, c2));

        List<Cita> resultado = citaService.listarCitasPorMascota(10L);

        assertEquals(2, resultado.size());
        assertSame(c1, resultado.get(0));
    }

    @Test
    void listarCitasPorVeterinario() {
        Cita c1 = Cita.builder().id(1L).build();
        when(citaRepository.findByVeterinarioId(2L)).thenReturn(List.of(c1));

        List<Cita> resultado = citaService.listarCitasPorVeterinario(2L);

        assertEquals(1, resultado.size());
        assertSame(c1, resultado.get(0));
    }

    @Test
    void listarCitasEntreFechas() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 1, 0, 0);
        LocalDateTime fin = LocalDateTime.of(2026, 12, 31, 23, 59);
        Cita c1 = Cita.builder().id(1L).fechaHora(fecha).build();
        when(citaRepository.findByFechaHoraBetween(inicio, fin)).thenReturn(List.of(c1));

        List<Cita> resultado = citaService.listarCitasEntreFechas(inicio, fin);

        assertEquals(1, resultado.size());
        assertSame(c1, resultado.get(0));
    }

    @Test
    void agendarCita_horarioOcupado() {
        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(veterinario));
        when(citaRepository.existsByVeterinarioIdAndFechaHora(2L, fecha)).thenReturn(true);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> citaService.agendarCita(10L, 2L, fecha, "Vacuna"));

        assertEquals("Ya existe una cita en ese horario", ex.getMessage());
        verify(citaRepository, never()).save(any(Cita.class));
    }
}
