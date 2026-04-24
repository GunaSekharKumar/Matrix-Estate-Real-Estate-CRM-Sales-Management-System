package com.latticematrix.matrixestate.business;

import com.latticematrix.matrixestate.model.PropertyTypeInfo;
import java.util.List;

public interface PropertyTypeBusiness {

    PropertyTypeInfo create(PropertyTypeInfo info);

    PropertyTypeInfo update(Long id, PropertyTypeInfo info);

    List<PropertyTypeInfo> getAll();

    void changeStatus(Long id, boolean active);
}
