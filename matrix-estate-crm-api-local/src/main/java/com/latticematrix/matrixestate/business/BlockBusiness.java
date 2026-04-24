package com.latticematrix.matrixestate.business;

import com.latticematrix.matrixestate.model.BlockInfo;

import java.math.BigDecimal;
import java.util.List;

public interface BlockBusiness {

    BlockInfo createBlock(BlockInfo info);
    BlockInfo updateBlock(Long id, BlockInfo info);
    BlockInfo getBlock(Long id);
    void deleteBlock(Long id);

    void generateUnitsAsync(Long blockId, int floors, int unitsPerFloor,
                            Double defArea, BigDecimal defPrice, String defType, String defFacing);

    List<BlockInfo> getBlocksByProperty(Long propertyId);
}