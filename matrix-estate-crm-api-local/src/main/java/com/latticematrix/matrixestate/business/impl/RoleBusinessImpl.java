package com.latticematrix.matrixestate.business.impl;

import com.latticematrix.matrixestate.business.RoleBusiness;
import com.latticematrix.matrixestate.model.mapper.DtoMapper;
import com.latticematrix.matrixestate.model.RoleInfo;
import com.latticematrix.matrixestate.repository.RoleRepository;
import com.latticematrix.matrixestate.util.AuthUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Service Implementation for Role Management.
 * Controls which roles are visible to the user based on their hierarchy.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class RoleBusinessImpl implements RoleBusiness {

    private final RoleRepository roleRepository;
    private final DtoMapper mapper;
    private final AuthUtil authUtil;

    /**
     * Retrieves a list of Roles available for assignment.
     * Logic enforces hierarchical visibility:
     * - SUPER_ADMIN sees everything except SUPER_ADMIN (to prevent self-replication).
     * - ADMIN sees MANAGER and ASSOCIATE.
     * - MANAGER sees only ASSOCIATE.
     *
     * @return List of allowed RoleInfo objects.
     */
    @Override
    public List<RoleInfo> getAllRoles() {
        String currentRole = authUtil.getLoggedInRole();

        log.info("Fetching available roles for requester with role: {}", currentRole);

        if ("SUPER_ADMIN".equals(currentRole)) {
            return roleRepository.findAll().stream()
                    .filter(r -> !r.getName().equalsIgnoreCase("SUPER_ADMIN"))
                    .map(mapper::toRoleInfo)
                    .collect(Collectors.toList());
        }

        if ("ADMIN".equals(currentRole)) {
            return roleRepository.findAll().stream()
                    .filter(r -> r.getName().equalsIgnoreCase("MANAGER") || r.getName().equalsIgnoreCase("ASSOCIATE"))
                    .map(mapper::toRoleInfo)
                    .collect(Collectors.toList());
        }

        if ("MANAGER".equals(currentRole)) {
            return roleRepository.findAll().stream()
                    .filter(r -> r.getName().equalsIgnoreCase("ASSOCIATE"))
                    .map(mapper::toRoleInfo)
                    .collect(Collectors.toList());
        }

        throw new AccessDeniedException("Insufficient permissions to view roles.");
    }
}