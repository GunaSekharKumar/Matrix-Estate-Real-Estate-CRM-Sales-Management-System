package com.latticematrix.matrixestate.business;

import java.util.List;

import org.springframework.data.domain.Page;

import com.latticematrix.matrixestate.model.AssignmentRequest; // [ADDED] Import DTO
import com.latticematrix.matrixestate.model.PaginationRequest;
import com.latticematrix.matrixestate.model.RegisterRequest;
import com.latticematrix.matrixestate.model.UserInfo;

public interface UserBusiness {

    UserInfo createUserBasedOnRole(RegisterRequest request);

    UserInfo getCurrentUser();

    UserInfo getUserById(Long id);

    List<UserInfo> getAssociatesByManager(Long managerId);

    UserInfo updateUser(Long userId, RegisterRequest request);

    Page<UserInfo> listUsersByCompany(Long companyId, PaginationRequest pageInfo);

    void lockUser(Long userId);

    void unlockUser(Long userId);

    void changeUserRole(Long userId, String role);

    void manageUserStatus(Long userId, String action);

    // [ADDED] Logic for assigning Shared or Exclusive properties
    void assignPropertiesToManager(AssignmentRequest request);

    List<UserInfo> getManagersWithActiveProperties(Long companyId);

    List<UserInfo> getAllUsersByCompany(Long companyId);

    List<UserInfo> getAllUsersSystemWide();

    List<UserInfo> getManagersByCompany(Long companyId);

    List<UserInfo> getAssociates();

    Page<UserInfo> searchUsers(
            String role,
            String companyName,
            Long companyId,
            Long managerId,
            String searchTerm,
            Boolean active,
            int page,
            int size);
}