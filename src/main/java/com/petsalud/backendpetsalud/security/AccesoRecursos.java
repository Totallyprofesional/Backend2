package com.petsalud.backendpetsalud.security;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.NotificacionRepository;
import com.petsalud.backendpetsalud.repository.RecompensaRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;

@Component("acceso")
public class AccesoRecursos {

    private final MascotaRepository mascotaRepository;
    private final VentaRepository ventaRepository;
    private final NotificacionRepository notificacionRepository;
    private final RecompensaRepository recompensaRepository;

    public AccesoRecursos(MascotaRepository mascotaRepository,
            VentaRepository ventaRepository,
            NotificacionRepository notificacionRepository,
            RecompensaRepository recompensaRepository) {
        this.mascotaRepository = mascotaRepository;
        this.ventaRepository = ventaRepository;
        this.notificacionRepository = notificacionRepository;
        this.recompensaRepository = recompensaRepository;
    }

    private boolean esPersonal(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ADMIN")
                        || a.getAuthority().equals("VETERINARIO"));
    }

    public boolean esUsuario(Long usuarioId, Authentication auth) {
        if (esPersonal(auth)) {
            return true;
        }
        return auth.getPrincipal() instanceof UsuarioDetails u
                && u.getId().equals(usuarioId);
    }

    public boolean esDuenoDeMascota(Long mascotaId, Authentication auth) {
        if (esPersonal(auth)) {
            return true;
        }
        return mascotaRepository.findById(mascotaId)
                .map(m -> m.getPropietario() != null
                        && esUsuario(m.getPropietario().getId(), auth))
                .orElse(false);
    }

    public boolean esDuenoDeVenta(Long ventaId, Authentication auth) {
        if (esPersonal(auth)) {
            return true;
        }
        return ventaRepository.findById(ventaId)
                .map(v -> v.getUsuario() != null
                        && esUsuario(v.getUsuario().getId(), auth))
                .orElse(false);
    }

    public boolean esDuenoDeNotificacion(Long notificacionId, Authentication auth) {
        if (esPersonal(auth)) {
            return true;
        }
        return notificacionRepository.findById(notificacionId)
                .map(n -> n.getUsuario() != null
                        && esUsuario(n.getUsuario().getId(), auth))
                .orElse(false);
    }

    public boolean esDuenoDeRecompensa(Long recompensaId, Authentication auth) {
        if (esPersonal(auth)) {
            return true;
        }
        return recompensaRepository.findById(recompensaId)
                .map(r -> r.getUsuario() != null
                        && esUsuario(r.getUsuario().getId(), auth))
                .orElse(false);
    }
}