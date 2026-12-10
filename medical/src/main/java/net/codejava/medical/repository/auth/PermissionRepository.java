package net.codejava.medical.repository.auth;

import net.codejava.medical.entity.auth.Permission;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PermissionRepository extends JpaRepository<Permission, Long> {

}
