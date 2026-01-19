package com.medshield.repository;

import com.medshield.model.RolePermission;
import com.medshield.model.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface RolePermissionRepository extends JpaRepository<RolePermission, UUID> {

    List<RolePermission> findByRole(UserRole role);

    @Query("SELECT rp FROM RolePermission rp JOIN FETCH rp.permission WHERE rp.role = :role")
    List<RolePermission> findByRoleWithPermissions(UserRole role);

    boolean existsByRoleAndPermissionId(UserRole role, UUID permissionId);
}
