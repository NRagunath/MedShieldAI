package com.medshield.security;

import com.medshield.model.Permission;
import com.medshield.model.RolePermission;
import com.medshield.model.User;
import com.medshield.model.UserRole;
import com.medshield.repository.RolePermissionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccessControlServiceTest {

    @Mock
    private RolePermissionRepository rolePermissionRepository;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private AccessControlService accessControlService;

    private User testUser;
    private Permission readPermission;
    private Permission writePermission;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(UUID.randomUUID())
                .email("doctor@example.com")
                .fullName("Dr. Test")
                .role(UserRole.DOCTOR)
                .passwordHash("hashedPassword")
                .build();

        readPermission = Permission.builder()
                .id(UUID.randomUUID())
                .name("READ_PATIENT_RECORD")
                .resourceType("PATIENT_RECORD")
                .action("READ")
                .build();

        writePermission = Permission.builder()
                .id(UUID.randomUUID())
                .name("WRITE_PATIENT_RECORD")
                .resourceType("PATIENT_RECORD")
                .action("WRITE")
                .build();
    }

    @Test
    void testHasPermission_UserHasPermission_ReturnsTrue() {
        // Given
        RolePermission rolePermission = RolePermission.builder()
                .role(UserRole.DOCTOR)
                .permissionId(readPermission.getId())
                .permission(readPermission)
                .build();

        when(rolePermissionRepository.findByRoleWithPermissions(UserRole.DOCTOR))
                .thenReturn(List.of(rolePermission));

        // When
        boolean hasPermission = accessControlService.hasPermission(UserRole.DOCTOR, "PATIENT_RECORD", "READ");

        // Then
        assertTrue(hasPermission);
    }

    @Test
    void testHasPermission_UserDoesNotHavePermission_ReturnsFalse() {
        // Given
        when(rolePermissionRepository.findByRoleWithPermissions(UserRole.PATIENT))
                .thenReturn(List.of());

        // When
        boolean hasPermission = accessControlService.hasPermission(UserRole.PATIENT, "PATIENT_RECORD", "DELETE");

        // Then
        assertFalse(hasPermission);
    }

    @Test
    void testGetPermissionsForRole_ReturnsCorrectPermissions() {
        // Given
        RolePermission rolePermission1 = RolePermission.builder()
                .role(UserRole.DOCTOR)
                .permissionId(readPermission.getId())
                .permission(readPermission)
                .build();

        RolePermission rolePermission2 = RolePermission.builder()
                .role(UserRole.DOCTOR)
                .permissionId(writePermission.getId())
                .permission(writePermission)
                .build();

        when(rolePermissionRepository.findByRoleWithPermissions(UserRole.DOCTOR))
                .thenReturn(Arrays.asList(rolePermission1, rolePermission2));

        // When
        Set<Permission> permissions = accessControlService.getPermissionsForRole(UserRole.DOCTOR);

        // Then
        assertEquals(2, permissions.size());
        assertTrue(permissions.contains(readPermission));
        assertTrue(permissions.contains(writePermission));
    }

    @Test
    void testIsResourceOwner_UserOwnsResource_ReturnsTrue() {
        // Given
        mockSecurityContext(testUser);

        // When
        boolean isOwner = accessControlService.isResourceOwner(testUser.getId());

        // Then
        assertTrue(isOwner);
    }

    @Test
    void testIsResourceOwner_UserDoesNotOwnResource_ReturnsFalse() {
        // Given
        mockSecurityContext(testUser);
        UUID differentUserId = UUID.randomUUID();

        // When
        boolean isOwner = accessControlService.isResourceOwner(differentUserId);

        // Then
        assertFalse(isOwner);
    }

    @Test
    void testCanAccessResource_AdminUser_ReturnsTrue() {
        // Given
        User adminUser = User.builder()
                .id(UUID.randomUUID())
                .email("admin@example.com")
                .role(UserRole.ADMIN)
                .build();
        mockSecurityContext(adminUser);

        // When
        boolean canAccess = accessControlService.canAccessResource("PATIENT_RECORD", "READ", UUID.randomUUID());

        // Then
        assertTrue(canAccess);
    }

    @Test
    void testHasAnyRole_UserHasRole_ReturnsTrue() {
        // Given
        mockSecurityContext(testUser);

        // When
        boolean hasRole = accessControlService.hasAnyRole(UserRole.DOCTOR, UserRole.NURSE);

        // Then
        assertTrue(hasRole);
    }

    @Test
    void testHasAnyRole_UserDoesNotHaveRole_ReturnsFalse() {
        // Given
        mockSecurityContext(testUser);

        // When
        boolean hasRole = accessControlService.hasAnyRole(UserRole.PATIENT, UserRole.ADMIN);

        // Then
        assertFalse(hasRole);
    }

    @Test
    void testIsAdmin_AdminUser_ReturnsTrue() {
        // Given
        User adminUser = User.builder()
                .id(UUID.randomUUID())
                .email("admin@example.com")
                .role(UserRole.ADMIN)
                .build();
        mockSecurityContext(adminUser);

        // When
        boolean isAdmin = accessControlService.isAdmin();

        // Then
        assertTrue(isAdmin);
    }

    @Test
    void testIsAdmin_NonAdminUser_ReturnsFalse() {
        // Given
        mockSecurityContext(testUser);

        // When
        boolean isAdmin = accessControlService.isAdmin();

        // Then
        assertFalse(isAdmin);
    }

    @Test
    void testIsHealthcareProvider_DoctorUser_ReturnsTrue() {
        // Given
        mockSecurityContext(testUser);

        // When
        boolean isProvider = accessControlService.isHealthcareProvider();

        // Then
        assertTrue(isProvider);
    }

    @Test
    void testIsHealthcareProvider_PatientUser_ReturnsFalse() {
        // Given
        User patientUser = User.builder()
                .id(UUID.randomUUID())
                .email("patient@example.com")
                .role(UserRole.PATIENT)
                .build();
        mockSecurityContext(patientUser);

        // When
        boolean isProvider = accessControlService.isHealthcareProvider();

        // Then
        assertFalse(isProvider);
    }

    @Test
    void testRequirePermission_UserHasPermission_NoException() {
        // Given
        mockSecurityContext(testUser);
        RolePermission rolePermission = RolePermission.builder()
                .role(UserRole.DOCTOR)
                .permissionId(readPermission.getId())
                .permission(readPermission)
                .build();
        when(rolePermissionRepository.findByRoleWithPermissions(UserRole.DOCTOR))
                .thenReturn(List.of(rolePermission));

        // When/Then
        assertDoesNotThrow(() -> accessControlService.requirePermission("PATIENT_RECORD", "READ"));
    }

    @Test
    void testRequirePermission_UserLacksPermission_ThrowsException() {
        // Given
        mockSecurityContext(testUser);
        when(rolePermissionRepository.findByRoleWithPermissions(UserRole.DOCTOR))
                .thenReturn(List.of());

        // When/Then
        assertThrows(SecurityException.class, () -> accessControlService.requirePermission("PATIENT_RECORD", "DELETE"));
    }

    private void mockSecurityContext(User user) {
        Authentication authentication = mock(Authentication.class);
        SecurityContext securityContext = mock(SecurityContext.class);

        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(user);
        when(authentication.isAuthenticated()).thenReturn(true);

        SecurityContextHolder.setContext(securityContext);
    }
}
