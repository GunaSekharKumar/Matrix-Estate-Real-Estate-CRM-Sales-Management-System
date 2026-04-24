package com.latticematrix.matrixestate.model;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class PresignedUpload {
        private String key;
        private String url;
}