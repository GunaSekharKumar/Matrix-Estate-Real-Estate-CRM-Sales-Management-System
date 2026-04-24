package com.latticematrix.matrixestate.repository;

import com.latticematrix.matrixestate.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // ==================================================================================
    // 1. AUTHENTICATION & EXISTENCE CHECKS (Standard - efficient)
    // ==================================================================================

    @EntityGraph(attributePaths = {"roles", "company"})
    Optional<User> findByEmail(String email);

    Optional<User> findByPhone(String phone);

    boolean existsByEmail(String email);

    boolean existsByPhone(String phone);

    boolean existsByCompanyIdAndRoles_Name(Long companyId, String roleName);

    Boolean existsByCompanyIdAndEmployeeId(Long companyId, String employeeId);



    /**
     * Note: We use LEFT JOIN for roles to include users who might essentially have no role
     * (though rare) and to prevent row duplication issues before DISTINCT.
     * We do NOT use 'JOIN FETCH' here because it causes memory issues with Pagination.
     */
    @Query("SELECT DISTINCT u FROM User u " +
            "WHERE (:companyId IS NULL OR u.company.id = :companyId) " +
            "AND (:currentUserId IS NULL OR u.id <> :currentUserId) " +
            "AND (:managerId IS NULL OR u.manager.id = :managerId) " +
            "AND (:status IS NULL OR " +
            "     (:status = 'ACTIVE' AND u.active = true) OR " +
            "     (:status = 'INACTIVE' AND u.active = false)) " +
            "AND (:searchTerm IS NULL OR (" +
            "       LOWER(u.name) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
            "       LOWER(u.email) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
            "       u.phone LIKE CONCAT('%', :searchTerm, '%') OR " +
            "       LOWER(u.employeeId) LIKE LOWER(CONCAT('%', :searchTerm, '%'))" +
            ")) " +
            "AND (:targetRole IS NULL OR :targetRole = '' OR EXISTS (SELECT r FROM u.roles r WHERE r.name = :targetRole)) " +
            "AND (:excludeRoles IS NULL OR NOT EXISTS (SELECT r FROM u.roles r WHERE r.name IN :excludeRoles))")
    @EntityGraph(attributePaths = {"roles", "company"})
    Page<User> searchUsers(
            @Param("companyId") Long companyId,
            @Param("currentUserId") Long currentUserId,
            @Param("managerId") Long managerId,
            @Param("status") String status,
            @Param("searchTerm") String searchTerm,
            @Param("targetRole") String targetRole,
            @Param("excludeRoles") List<String> excludeRoles,
            Pageable pageable
    );


    @EntityGraph(attributePaths = {"roles", "company"})
    List<User> findAllByCompanyId(Long companyId);

    @EntityGraph(attributePaths = {"roles", "company"})
    List<User> findAllByCompanyIdAndActiveTrue(Long companyId);

    @EntityGraph(attributePaths = {"roles", "company"})
    List<User> findAllByManagerIdAndActiveTrue(Long managerId);

    @EntityGraph(attributePaths = {"roles", "company"})
    List<User> findByCompanyIdAndRoles_NameAndActiveTrue(Long companyId, String roleName);

    @Query("SELECT DISTINCT u FROM User u " +
            "JOIN FETCH u.roles r " +
            "WHERE u.company.id = :companyId " +
            "AND r.name LIKE '%MANAGER%' " +
            "AND u.active = true")
    List<User> findActiveManagersByCompany(@Param("companyId") Long companyId);

    /**
     *  JOIN FETCH m.roles to ensure managers come with their roles loaded.
     */
    @Query("SELECT DISTINCT m FROM Property p " +
            "JOIN p.managers m " +
            "LEFT JOIN FETCH m.roles " +
            "WHERE p.company.id = :companyId " +
            "AND p.status = 'ACTIVE' " +
            "AND m.active = true")
    List<User> findManagersWithActiveProperties(@Param("companyId") Long companyId);

    @Query("SELECT COUNT(u) FROM User u WHERE u.manager.id = :managerId AND u.active = true")
    long countActiveSubordinates(@Param("managerId") Long managerId);

    // NEW CHANGE: Count active admins in a specific company
    @Query("SELECT COUNT(u) FROM User u JOIN u.roles r WHERE u.company.id = :companyId AND r.name = 'ADMIN' AND u.active = true")
    long countActiveAdmins(@Param("companyId") Long companyId);


    @EntityGraph(attributePaths = {"roles", "company"})
    List<User> findAllByActiveTrue();
}