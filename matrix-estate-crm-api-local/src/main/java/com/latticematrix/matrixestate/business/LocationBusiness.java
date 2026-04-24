package com.latticematrix.matrixestate.business;

import com.latticematrix.matrixestate.model.CityInfo;
import com.latticematrix.matrixestate.model.StateInfo;
import java.util.List;

public interface LocationBusiness {
    List<StateInfo> getAllStates();
    List<CityInfo> getCitiesByState(Long stateId);
}