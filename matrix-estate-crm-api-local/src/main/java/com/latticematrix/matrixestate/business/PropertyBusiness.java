package com.latticematrix.matrixestate.business;

import com.latticematrix.matrixestate.model.PropertyInfo;
import com.latticematrix.matrixestate.model.PropertyTypeInfo;
import java.util.List;
import org.springframework.data.domain.Page;

public interface PropertyBusiness {

    // --- CRUD ---
    PropertyInfo createProperty(PropertyInfo info);
    PropertyInfo updateProperty(Long id, PropertyInfo info);
    PropertyInfo getProperty(Long id);
    void deleteProperty(Long id); // Soft delete via 'active' flag recommended

    // --- Metadata/Filtering ---
    List<PropertyTypeInfo> getAllPropertyTypes();
    List<PropertyInfo> getPropertiesByManager(Long managerId);
    List<PropertyInfo> getPropertiesByCompany(Long companyId);
    Page<PropertyInfo> getAllProperties(String name, String type, String state, String city,Boolean active, Long companyId ,int page, int size);

    // --- STATUS MANAGEMENT ---
    void updatePropertyStatus(Long id, boolean active);
    void managePropertyStatus(Long propertyId, String action);

    // --- ACCESS CONTROL & ASSIGNMENTS ---

    // 1. Admin assigns Manager(s) to a Property
    void assignManagerToProperty(Long propertyId, Long managerId);
    void removeManagerFromProperty(Long propertyId, Long managerId);

    // 2. Manager assigns specific properties to an Associate
    void updateAssociateAssignments(Long associateId, List<Long> propertyIds);
    List<Long> getAssignedPropertyIds(Long associateId);

    List<PropertyInfo> getPropertiesAvailableForAssignment(Long companyId);

    List<PropertyInfo> getPropertiesForLoggedInUser();

    // 4. Individual Associate Assignment (Granular control)
    void assignAssociateToProperty(Long propertyId, Long associateId);
    void unassignAssociateFromProperty(Long propertyId, Long associateId);
}