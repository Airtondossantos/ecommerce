package com.ecommerce.platform.user;

import com.ecommerce.platform.security.AuthenticatedUser;
import com.ecommerce.platform.user.dto.UpdateUserRolesRequest;
import com.ecommerce.platform.user.dto.UserRolesResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Service
public class UserRoleService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    public UserRoleService(UserRepository userRepository, RoleRepository roleRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
    }

    @Transactional
    public UserRolesResponse updateRoles(
            AuthenticatedUser actor,
            UUID targetUserId,
            UpdateUserRolesRequest request
    ) {
        User user = userRepository.findByIdAndStore_Id(targetUserId, actor.storeId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        Set<Role> roles = new HashSet<>(roleRepository.findAllByNameIn(request.roles()));
        if (roles.size() != request.roles().size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "One or more roles are invalid");
        }

        user.replaceRoles(roles);
        return new UserRolesResponse(
                user.getId(),
                user.getStore().getId(),
                user.getRoles().stream().map(Role::getName).sorted().toList()
        );
    }
}
