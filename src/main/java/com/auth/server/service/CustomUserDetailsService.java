package com.auth.server.service;

import com.auth.server.entity.Identity;
import com.auth.server.entity.UserRole;
import com.auth.server.enums.IdentityProvider;
import com.auth.server.repository.IdentityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.stream.Collectors;

/**
 * Servicio personalizado para cargar los detalles del usuario durante la autenticación.
 * Busca la identidad LOCAL del usuario por email y carga sus roles.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CustomUserDetailsService implements UserDetailsService {

    private final IdentityRepository identityRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        log.debug("Cargando usuario con email: {}", email);
        
        Identity identity = identityRepository
                .findByUserEmailAndProvider(email, IdentityProvider.LOCAL)
                .orElseThrow(() -> {
                    log.error("Usuario no encontrado con email: {}", email);
                    return new UsernameNotFoundException("Usuario no encontrado con email: " + email);
                });

        if (!identity.getUser().getEnabled()) {
            log.warn("Usuario con email {} está deshabilitado", email);
            throw new UsernameNotFoundException("Usuario deshabilitado");
        }

        log.debug("Usuario cargado exitosamente: {} con {} roles", 
                identity.getUser().getEmail(), 
                identity.getUser().getRoles().size());

        return User.builder()
                .username(identity.getUser().getEmail())
                .password(identity.getPassword())
                .authorities(mapRolesToAuthorities(identity.getUser().getRoles()))
                .accountExpired(false)
                .accountLocked(false)
                .credentialsExpired(false)
                .disabled(!identity.getUser().getEnabled())
                .build();
    }

    /**
     * Convierte los roles del usuario a GrantedAuthorities de Spring Security.
     */
    private Collection<? extends GrantedAuthority> mapRolesToAuthorities(Collection<UserRole> roles) {
        return roles.stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.getRole().name()))
                .collect(Collectors.toList());
    }
}

