package com.petsalud.backendpetsalud.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.ExpedienteMedicoRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class ExpedienteMedicoServiceImplTest {

    @Mock
    private ExpedienteMedicoRepository expedienteMedicoRepository;

    @Mock
    private MascotaRepository mascotaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private ExpedienteMedicoServiceImpl expedienteService;

    private Usuario veterinario;
    private Mascota mascota;

    @BeforeEach
    void setUp() {
        veterinario = Usuario.builder().id(2L).nombre("Vet").apellido("Uno")
                .email("vet@test.cl").rol(Rol.VETERINARIO).build();
        mascota = Mascota.builder().id(10L).nombre("Luna").especie("Perro").build();
    }

    private ExpedienteMedico registroCompleto() {
        return ExpedienteMedico.builder()
                .descripcion("Control anual")
                .diagnostico("Sano")
                .tratamiento("Vacuna antirrábica")
                .build();
    }

    @Test
    void agregarRegistro_conDatosCompletos() {
        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(veterinario));
        when(expedienteMedicoRepository.save(any(ExpedienteMedico.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        ExpedienteMedico resultado = expedienteService.agregarRegistro(10L, 2L, registroCompleto());

        assertSame(mascota, resultado.getMascota());
        assertSame(veterinario, resultado.getVeterinario());
        assertNotNull(resultado.getFecha());
        verify(expedienteMedicoRepository).save(any(ExpedienteMedico.class));
    }

    @Test
    void agregarRegistro_diagnosticoVacio() {
        ExpedienteMedico incompleto = ExpedienteMedico.builder()
                .descripcion("Control anual").diagnostico("").tratamiento("Reposo").build();

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> expedienteService.agregarRegistro(10L, 2L, incompleto));

        assertEquals("El diagnóstico es obligatorio", ex.getMessage());
        verify(mascotaRepository, never()).findById(any());
        verify(expedienteMedicoRepository, never()).save(any(ExpedienteMedico.class));
    }

    @Test
    void agregarRegistro_usuarioNoEsVeterinario() {
        Usuario cliente = Usuario.builder().id(1L).nombre("Ana").rol(Rol.CLIENTE).build();
        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> expedienteService.agregarRegistro(10L, 1L, registroCompleto()));

        assertEquals("El usuario no es veterinario", ex.getMessage());
        verify(expedienteMedicoRepository, never()).save(any(ExpedienteMedico.class));
    }

    @Test
    void agregarRegistro_mascotaNoExiste() {
        when(mascotaRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> expedienteService.agregarRegistro(99L, 2L, registroCompleto()));

        assertEquals("Mascota no encontrada", ex.getMessage());
        verify(expedienteMedicoRepository, never()).save(any(ExpedienteMedico.class));
    }

    @Test
    void agregarRegistro_veterinarioNoExiste() {
        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> expedienteService.agregarRegistro(10L, 99L, registroCompleto()));

        assertEquals("Veterinario no encontrado", ex.getMessage());
        verify(expedienteMedicoRepository, never()).save(any(ExpedienteMedico.class));
    }

    @Test
    void listarRegistrosPorMascota() {
        ExpedienteMedico r1 = ExpedienteMedico.builder().id(1L).diagnostico("Sano").build();
        ExpedienteMedico r2 = ExpedienteMedico.builder().id(2L).diagnostico("Otitis").build();
        when(expedienteMedicoRepository.findByMascotaId(10L)).thenReturn(List.of(r1, r2));

        List<ExpedienteMedico> resultado = expedienteService.listarRegistrosPorMascota(10L);

        assertEquals(2, resultado.size());
        assertSame(r1, resultado.get(0));
    }
}