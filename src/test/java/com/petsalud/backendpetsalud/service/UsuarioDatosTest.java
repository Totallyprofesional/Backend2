package com.petsalud.backendpetsalud.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class UsuarioDatosTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioServiceImpl usuarioService;

    @Test
    void registrarUsuario_emailNulo() {
        Usuario usuario = Usuario.builder().nombre("Ana").build();

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> usuarioService.registrarUsuario(usuario));

        assertEquals("El email es obligatorio", ex.getMessage());
        verify(usuarioRepository, never()).findByEmail(any());
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void registrarUsuario_emailVacio() {
        Usuario usuario = Usuario.builder().nombre("Ana").email("   ").build();

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> usuarioService.registrarUsuario(usuario));

        assertEquals("El email es obligatorio", ex.getMessage());
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void registrarUsuario_nombreNulo() {
        Usuario usuario = Usuario.builder().email("ana@test.cl").build();

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> usuarioService.registrarUsuario(usuario));

        assertEquals("El nombre es obligatorio", ex.getMessage());
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void registrarUsuario_nombreVacio() {
        Usuario usuario = Usuario.builder().email("ana@test.cl").nombre("").build();

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> usuarioService.registrarUsuario(usuario));

        assertEquals("El nombre es obligatorio", ex.getMessage());
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void registrarUsuario_rolNulo() {
        Usuario usuario = Usuario.builder().nombre("Ana").email("ana@test.cl").build();
        when(usuarioRepository.findByEmail("ana@test.cl")).thenReturn(Optional.empty());
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario resultado = usuarioService.registrarUsuario(usuario);

        assertEquals(Rol.CLIENTE, resultado.getRol());
    }

    @Test
    void registrarUsuario_rolAdmin() {
        Usuario usuario = Usuario.builder().nombre("Ana").email("ana@test.cl")
                .rol(Rol.ADMIN).build();
        when(usuarioRepository.findByEmail("ana@test.cl")).thenReturn(Optional.empty());
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario resultado = usuarioService.registrarUsuario(usuario);

        assertEquals(Rol.CLIENTE, resultado.getRol());
    }

    @Test
    void rol_soloClienteVeterinarioAdmin() {
        assertEquals(3, Rol.values().length);
        assertEquals(Rol.CLIENTE, Rol.valueOf("CLIENTE"));
        assertEquals(Rol.VETERINARIO, Rol.valueOf("VETERINARIO"));
        assertEquals(Rol.ADMIN, Rol.valueOf("ADMIN"));
        assertThrows(IllegalArgumentException.class, () -> Rol.valueOf("GERENTE"));
    }
}