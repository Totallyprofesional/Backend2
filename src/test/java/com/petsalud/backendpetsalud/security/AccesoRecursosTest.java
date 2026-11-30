package com.petsalud.backendpetsalud.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.NotificacionRepository;
import com.petsalud.backendpetsalud.repository.RecompensaRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;

@ExtendWith(MockitoExtension.class)
class AccesoRecursosTest {

    @Mock
    private MascotaRepository mascotaRepository;

    @Mock
    private VentaRepository ventaRepository;

    @Mock
    private NotificacionRepository notificacionRepository;

    @Mock
    private RecompensaRepository recompensaRepository;

    @InjectMocks
    private AccesoRecursos acceso;

    private Usuario admin;
    private Usuario veterinario;
    private Usuario clienteA;
    private Usuario clienteB;

    @BeforeEach
    void setUp() {
        admin = Usuario.builder().id(1L).nombre("Admin").rol(Rol.ADMIN).build();
        veterinario = Usuario.builder().id(2L).nombre("Vet").rol(Rol.VETERINARIO).build();
        clienteA = Usuario.builder().id(5L).nombre("Ana").rol(Rol.CLIENTE).build();
        clienteB = Usuario.builder().id(6L).nombre("Beto").rol(Rol.CLIENTE).build();
    }

    private Authentication auth(Usuario usuario) {
        UsuarioDetails detalles = new UsuarioDetails(usuario);
        return new UsernamePasswordAuthenticationToken(detalles, null, detalles.getAuthorities());
    }

    @Test
    void esUsuario_admin() {
        assertTrue(acceso.esUsuario(6L, auth(admin)));
    }

    @Test
    void esUsuario_veterinario() {
        assertTrue(acceso.esUsuario(6L, auth(veterinario)));
    }

    @Test
    void esUsuario_clienteSobreSiMismo() {
        assertTrue(acceso.esUsuario(5L, auth(clienteA)));
    }

    @Test
    void esUsuario_clienteSobreOtroUsuario() {
        assertFalse(acceso.esUsuario(6L, auth(clienteA)));
    }

    @Test
    void esDuenoDeMascota_clienteDueno() {
        Mascota propia = Mascota.builder().id(10L).nombre("Luna").propietario(clienteA).build();
        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(propia));

        assertTrue(acceso.esDuenoDeMascota(10L, auth(clienteA)));
    }

    @Test
    void esDuenoDeMascota_mascotaDeOtroCliente() {
        Mascota ajena = Mascota.builder().id(20L).nombre("Rocky").propietario(clienteB).build();
        when(mascotaRepository.findById(20L)).thenReturn(Optional.of(ajena));

        assertFalse(acceso.esDuenoDeMascota(20L, auth(clienteA)));
    }

    @Test
    void esDuenoDeMascota_mascotaInexistente() {
        when(mascotaRepository.findById(99L)).thenReturn(Optional.empty());

        assertFalse(acceso.esDuenoDeMascota(99L, auth(clienteA)));
    }

    @Test
    void esDuenoDeMascota_admin() {
        assertTrue(acceso.esDuenoDeMascota(20L, auth(admin)));

        verify(mascotaRepository, never()).findById(any());
    }

    @Test
    void esDuenoDeVenta_ventaDeOtroCliente() {
        Venta ajena = Venta.builder().id(30L).usuario(clienteB).build();
        when(ventaRepository.findById(30L)).thenReturn(Optional.of(ajena));

        assertFalse(acceso.esDuenoDeVenta(30L, auth(clienteA)));
    }
}