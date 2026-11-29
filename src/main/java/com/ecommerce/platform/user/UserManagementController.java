package com.ecommerce.platform.user;

import com.ecommerce.platform.security.AuthenticatedUser;
import com.ecommerce.platform.user.dto.UpdateUserRolesRequest;
import com.ecommerce.platform.user.dto.UserRolesResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/users")
public class UserManagementController {

    private final UserRoleService userRoleService;

    public UserManagementController(UserRoleService userRoleService) {
        this.userRoleService = userRoleService;
    }

    @PutMapping("/{userId}/roles")
    @PreAuthorize("hasRole('STORE_ADMIN')")
    public UserRolesResponse updateRoles(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateUserRolesRequest request
    ) {
        return userRoleService.updateRoles(actor, userId, request);
    }
}
