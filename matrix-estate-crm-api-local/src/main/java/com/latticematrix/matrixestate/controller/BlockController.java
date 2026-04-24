package com.latticematrix.matrixestate.controller;

import com.latticematrix.matrixestate.business.BlockBusiness;
import com.latticematrix.matrixestate.model.BlockInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/blocks")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Slf4j
public class BlockController {

    private final BlockBusiness blockBusiness;

    // 1. Create a Block (Linked to Property)
    @PostMapping
    public ResponseEntity<BlockInfo> createBlock(@RequestBody BlockInfo info) {
        log.info("API: Create Block '{}'", info.getName());
        return ResponseEntity.ok(blockBusiness.createBlock(info));
    }

    // 2. Update a Block
    @PutMapping("/{id}")
    public ResponseEntity<BlockInfo> updateBlock(@PathVariable Long id, @RequestBody BlockInfo info) {
        log.info("API: Update Block ID {}", id);
        return ResponseEntity.ok(blockBusiness.updateBlock(id, info));
    }

    // 3. Get a Specific Block by ID
    @GetMapping("/{id}")
    public ResponseEntity<BlockInfo> getBlock(@PathVariable Long id) {
        return ResponseEntity.ok(blockBusiness.getBlock(id));
    }

    // 4. Get All Blocks for a specific Property
    @GetMapping("/property/{propertyId}")
    public ResponseEntity<List<BlockInfo>> getBlocksByProperty(@PathVariable Long propertyId) {
        log.info("API: Get Blocks for Property ID {}", propertyId);
        return ResponseEntity.ok(blockBusiness.getBlocksByProperty(propertyId));
    }

    // 5. Delete a Block
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBlock(@PathVariable Long id) {
        log.info("API: Delete Block ID {}", id);
        blockBusiness.deleteBlock(id);
        return ResponseEntity.noContent().build();
    }
}
