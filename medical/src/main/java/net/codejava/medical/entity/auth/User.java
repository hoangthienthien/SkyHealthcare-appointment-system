package net.codejava.medical.entity.auth;


import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class User implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @NotBlank
    @Size(max = 50)
    @Column(nullable = false, unique = true, length = 50)
    private String username;
    @Column(name = "password_hash", nullable = false)
    private String password;   // BCrypt hash
    @Column(nullable = false, unique = true, length = 255)
    private String email;
    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;
    @Column
    private Boolean enabled = true;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // Quan hệ N-N với Role
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn (name = "role_id")
    )
    private Set<Role> roles = new HashSet<>();

    // ===== AUDIT: Tự động gán thời gian =====
    @PrePersist
    public void prePersist() {
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }
    @PreUpdate
    public void preUpdate() {
        this.updatedAt = Instant.now();
    }

    // IMPLEMENTS UserDetails
    @Override
    public String getUsername() {
        return username;
    }

    /**
     * Phương thức CỐT LÕI của RBAC!
     * Spring Security gọi method này để lấy TOÀN BỘ quyền của User.
     *
     * Ví dụ User có ROLE_DOCTOR → authorities sẽ chứa:
     * ["ROLE_DOCTOR", "appointment:read", "appointment:update", "medical_record:create", ...]
     */



    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        Set<GrantedAuthority> authorities = new HashSet<>();
        for (Role role : roles) {
            // 1. Thêm chính Role (ví dụ: "ROLE_DOCTOR")
            //    → để hasRole('DOCTOR') hoạt động
            authorities.add(new SimpleGrantedAuthority(role.getName()));
            // 2. Thêm TẤT CẢ Permission của Role đó
            //    → để hasAuthority('appointment:create') hoạt động
            for (Permission permission : role.getPermissions()) {
                authorities.add(new SimpleGrantedAuthority(permission.getName()));
            }
        }
        return authorities;
    }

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
        return enabled;
    }
}
