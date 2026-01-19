package com.medshield.security;

import com.medshield.model.Permission;
import com.medshield.model.RolePermission;
import com.medshield.model.User;
import com.medshield.model.UserRole;
import com.medshield.repository.RolePermissionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccessControlService {

    private final RolePermissionRepository rolePermissionRepository;
    private final AuditService auditService;

    /**
     * Check if current user has permission for an action on a resource type
     */
    public boolean hasPermission(String resourceType, String action) {
        User currentUser = getCurrentUser();
        if (currentUser == null) {
            return false;
        }

        return hasPermission(currentUser.getRole(), resourceType, action);
    }

    /**
     * Check if a role has permission for an action on a resource type
     */
    public boolean hasPermission(UserRole role, String resourceType, String action) {
        List<RolePermission> rolePermissions = rolePermissionRepository.findByRoleWithPermissions(role);

        return rolePermissions.stream()
                .map(RolePermission::getPermission)
                .anyMatch(p -> p.getResourceType().equals(resourceType) && p.getAction().equals(action));
    }

    /**
     * Get all permissions for a role
     */
    public Set<Permission> getPermissionsForRole(UserRole role) {
        return rolePermissionRepository.findByRoleWithPermissions(role).stream()
                .map(RolePermission::getPermission)
                .collect(Collectors.toSet());
    }

    /**
     * Check if current user owns a resource
     */
    public boolean isResourceOwner(UUID resourceOwnerId) {
        User currentUser = getCurrentUser();
        if (currentUser == null) {
            return false;
        }

        return currentUser.getId().equals(resourceOwnerId);
    }

    /**
     * Check if current user can access resource (either owns it or has permission)
     */
    public boolean canAccessResource(String resourceType, String action, UUID resourceOwnerId) {
        User currentUser = getCurrentUser();
        if (currentUser == null) {
            return false;
        }

        // Admins can access everything
        if (currentUser.getRole() == UserRole.ADMIN || currentUser.getRole() == UserRole.SYSTEM_ADMIN) {
            return true;
        }

        // Check if user owns the resource
        if (isResourceOwner(resourceOwnerId)) {
            return true;
        }

        // Check role-based permission
        boolean hasPermission = hasPermission(resourceType, action);

        if (!hasPermission) {
            auditService.logAuthorizationFailure(action, resourceType, resourceOwnerId);
        }

        return hasPermission;
    }

    /**
     * Require permission or throw exception
     */
    public void requirePermission(String resourceType, String action) {
        if (!hasPermission(resourceType, action)) {
            User currentUser = getCurrentUser();
            String username = currentUser != null ? currentUser.getEmail() : "anonymous";
            log.warn("Access denied for user {} to {} on {}", username, action, resourceType);
            throw new SecurityException("Access denied: insufficient permissions");
        }
    }

    /**
     * Require resource access or throw exception
     */
    public void requireResourceAccess(String resourceType, String action, UUID resourceOwnerId) {
        if (!canAccessResource(resourceType, action, resourceOwnerId)) {
            User currentUser = getCurrentUser();
            String username = currentUser != null ? currentUser.getEmail() : "anonymous";
            log.warn("Access denied for user {} to {} on {} (resource owner: {})",
                    username, action, resourceType, resourceOwnerId);
            throw new SecurityException("Access denied: insufficient permissions or not resource owner");
        }
    }

    /**
     * Get current authenticated user
     */
    private User getCurrentUser() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated() &&
                    !"anonymousUser".equals(authentication.getPrincipal())) {
                Object principal = authentication.getPrincipal();
                if (principal instanceof User) {
                    return (User) principal;
                }
            }
        } catch (Exception e) {
            log.debug("Could not get current user", e);
        }
        return null;
    }

    /**
     * Check if current user has any of the specified roles
     */
    public boolean hasAnyRole(UserRole... roles) {
        User currentUser = getCurrentUser();
        if (currentUser == null) {
            return false;
        }

        for (UserRole role : roles) {
            if (currentUser.getRole() == role) {
                return true;
            }
        }
        return false;
    }

    /**
     * Check if current user is admin
     */
    public boolean isAdmin() {
        return hasAnyRole(UserRole.ADMIN, UserRole.SYSTEM_ADMIN);
    }

    /**
     * Check if current user is healthcare provider (doctor, nurse, paramedic,
     * health worker)
     */
    public boolean isHealthcareProvider() {
        return hasAnyRole(UserRole.DOCTOR, UserRole.NURSE, UserRole.PARAMEDIC, UserRole.HEALTH_WORKER);
    }
}
