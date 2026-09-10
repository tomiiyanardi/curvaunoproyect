package com.curvauno.curvaunoproyect.entities;

import com.curvauno.curvaunoproyect.enums.Rol;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Entity
@Table(name = "usuarios")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
public class Usuario extends BaseEntity implements UserDetails {

    @Column(name = "telefono")
    private String telefono;

    @Column(name = "puntos", columnDefinition = "integer default 0")
    private Integer puntos = 0;

    @Column(name = "sellos", columnDefinition = "integer default 0")
    private Integer sellos = 0;

    @Column(unique = true, nullable = false)
    private String email;

    @JsonIgnore
    private String password;

    private String nombre;

    private String googleId;

    @Enumerated(EnumType.STRING)
    private Rol rol;

    private LocalDateTime fechaRegistro;

    // --- MÉTODOS OBLIGATORIOS DE USER DETAILS (SEGURIDAD) ---

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        // Convierte tu Enum Rol (ADMIN, PILOTO) en una autoridad que Spring entiende
        return List.of(new SimpleGrantedAuthority(rol.name()));
    }

    @Override
    public String getUsername() {
        return email; // <--- 2. CLAVE: Le decimos a Spring que el "usuario" para loguearse es el EMAIL
    }

    @Override
    public String getPassword() {
        return password; // Devuelve la contraseña para que Spring la verifique
    }

    // --- Configuraciones de estado de cuenta (Dejamos todo en true por ahora) ---

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }
}