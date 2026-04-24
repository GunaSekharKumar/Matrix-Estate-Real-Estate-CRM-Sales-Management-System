package com.latticematrix.matrixestate.model.mapper;

import com.latticematrix.matrixestate.entity.*;
import com.latticematrix.matrixestate.model.*;
import com.latticematrix.matrixestate.util.AwsS3Util;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Component
public class DtoMapper {

    private final AwsS3Util awsS3Util;

    @Value("${aws.s3.bucket}")
    private String bucketName;

    public PropertyInfo toPropertyInfo(Property property) {
        if (property == null) return null;

        PropertyInfo info = new PropertyInfo();
        info.setId(property.getId());
        info.setPropertyCode("PROP-" + property.getId());
        info.setName(property.getName());
        info.setDescription(property.getDescription());
        info.setAddress(property.getAddress());
        info.setStatus(property.getStatus());
        info.setActive(property.getActive());

        info.setBasePrice(property.getBasePrice());
        info.setAreaUnit(property.getAreaUnit());
        info.setCurrency(property.getCurrency());
        info.setExclusive(property.isExclusive());

        if (property.getImageUrl() != null && !property.getImageUrl().isEmpty()) {
            try {
                String viewableUrl = awsS3Util.generateDownloadPresignedUrl(bucketName, property.getImageUrl());
                info.setImageUrl(viewableUrl);
            } catch (Exception e) {
                log.error("Failed to sign URL for property image: {}", property.getId());
            }
        }

        if (property.getType() != null) {
            info.setTypeId(property.getType().getId());
            info.setTypeName(property.getType().getName());
        }

        if (property.getCompany() != null) {
            info.setCompanyId(property.getCompany().getId());
            info.setCompanyName(property.getCompany().getCompanyName());
        }
        if (property.getState() != null) {
            info.setStateId(property.getState().getId());
            info.setStateName(property.getState().getName());
        }
        if (property.getCity() != null) {
            info.setCityId(property.getCity().getId());
            info.setCityName(property.getCity().getName());
        }

        info.setManagerNames(property.getManagerNamesForJson());

        if (property.getBlocks() != null && !property.getBlocks().isEmpty()) {
            info.setBlocks(property.getBlocks().stream()
                    .map(this::toBlockInfo)
                    .collect(Collectors.toList()));

            info.setBlockNames(property.getBlocks().stream()
                    .map(Block::getName)
                    .collect(Collectors.toList()));
        }

        if (property.getUnits() != null && !property.getUnits().isEmpty()) {
            info.setUnits(property.getUnits().stream()
                    .map(this::toUnitInfo)
                    .collect(Collectors.toList()));
        } else {
            info.setUnits(Collections.emptyList());
        }

        return info;
    }

    public BlockInfo toBlockInfo(Block block) {
        if (block == null) return null;
        BlockInfo info = new BlockInfo();
        info.setId(block.getId());
        info.setName(block.getName());

        info.setNumberOfFloors(block.getNumberOfFloors());
        info.setUnitsPerFloor(block.getUnitsPerFloor());

        if (block.getProperty() != null) {
            info.setPropertyId(block.getProperty().getId());
            info.setPropertyName(block.getProperty().getName());
        }
        return info;
    }

    public UnitInfo toUnitInfo(Unit unit) {
        if (unit == null) return null;

        UnitInfo info = new UnitInfo();
        info.setId(unit.getId());
        info.setUnitNumber(unit.getUnitNumber());

        if (unit.getBlock() != null) {
            info.setBlockId(unit.getBlock().getId());
            info.setBlockName(unit.getBlock().getName());
        } else {
            info.setBlockName(null);
        }

        info.setFloorNumber(unit.getFloorNumber());
        info.setArea(unit.getArea());
        info.setDescription(unit.getDescription());
        info.setPrice(unit.getPrice());
        info.setFacing(unit.getFacing());
        info.setType(unit.getType());
        info.setStatusStr(unit.getStatus());
        info.setActive(unit.getActive());
        info.setBookingDate(unit.getBookingDate());

        info.setCompanyId(unit.getCompany().getId());

        if (unit.getProperty() != null) {
            info.setPropertyId(unit.getProperty().getId());
            info.setPropertyName(unit.getProperty().getName());
        }

        return info;
    }

    public UserInfo toUserInfo(User user) {
        if (user == null) return null;

        UserInfo info = UserInfo.builder()
                .id(user.getId())
                .employeeId(user.getEmployeeId())
                .email(user.getEmail())
                .name(user.getName())
                .phone(user.getPhone())
                .active(user.isActive())
                .companyId(user.getCompany() != null ? user.getCompany().getId() : null)
                .companyName(user.getCompany() != null ? user.getCompany().getCompanyName() : null)
                .build();

        if (user.getRoles() != null && !user.getRoles().isEmpty()) {
            info.setRoles(user.getRoles().stream().map(Role::getName).collect(Collectors.toList()));
            info.setRole(user.getRoles().iterator().next().getName());
        }

        if (user.getManager() != null) {
            info.setManagerId(user.getManager().getId());
            UserInfo managerDto = new UserInfo();
            managerDto.setId(user.getManager().getId());
            managerDto.setName(user.getManager().getName());
            info.setManager(managerDto);
        }

        return info;
    }

    public LeadInfo toLeadInfo(Lead lead) {
        if (lead == null) return null;

        LeadInfo info = new LeadInfo();
        info.setId(lead.getId());
        info.setLeadName(lead.getLeadName());
        info.setPhone(lead.getPhone());
        info.setAlternatePhone(lead.getAlternatePhone());
        info.setEmail(lead.getEmail());
        info.setAddress(lead.getAddress());
        info.setAadhar(lead.getAadhar());

        info.setLocation(lead.getLocation());
        info.setProfession(lead.getProfession());
        info.setReferenceSource(lead.getReferenceSource());

        info.setStatus(lead.getStatus());
        info.setNotes(lead.getNotes());
        info.setCreatedAt(lead.getCreatedAt());
        info.setContactedAt(lead.getContactedAt());
        info.setCompanyId(lead.getCompany().getId());
        info.setIsConverted(lead.getIsConverted());
        info.setConversionDate(lead.getConversionDate());

        if (lead.getProperty() != null) {
            info.setPropertyId(lead.getProperty().getId());
            info.setPropertyName(lead.getProperty().getName());
        }

        if (lead.getInterestedProperties() != null && !lead.getInterestedProperties().isEmpty()) {
            info.setInterestedPropertyNames(lead.getInterestedProperties().stream().map(Property::getName).collect(Collectors.toList()));
            info.setInterestedPropertyIds(lead.getInterestedProperties().stream().map(Property::getId).collect(Collectors.toSet()));
        } else {
            info.setInterestedPropertyNames(Collections.emptyList());
            info.setInterestedPropertyIds(Collections.emptySet());
        }

        if (lead.getUnit() != null) {
            info.setUnitId(lead.getUnit().getId());
            info.setUnitNumber(lead.getUnit().getUnitNumber());
            info.setUnitStatus(lead.getUnit().getStatus());
        }

        // Detailed Interest Mapping
        if (lead.getInterestedUnits() != null && !lead.getInterestedUnits().isEmpty()) {

            // Flat Lists
            info.setInterestedUnitIds(lead.getInterestedUnits().stream()
                    .map(Unit::getId)
                    .collect(Collectors.toList()));
            info.setInterestedUnitNumbers(lead.getInterestedUnits().stream()
                    .map(Unit::getUnitNumber)
                    .collect(Collectors.toList()));

            // Structured Details
            List<LeadInfo.UnitInterestDTO> details = lead.getInterestedUnits().stream()
                    .map(unit -> LeadInfo.UnitInterestDTO.builder()
                            .unitId(unit.getId())
                            .unitNumber(unit.getUnitNumber())
                            .unitStatus(unit.getStatus())
                            .propertyId(unit.getProperty() != null ? unit.getProperty().getId() : null)
                            .propertyName(unit.getProperty() != null ? unit.getProperty().getName() : "Unknown Property")
                            .build())
                    .collect(Collectors.toList());

            info.setInterestedUnitsDetails(details);
        } else {
            info.setInterestedUnitIds(Collections.emptyList());
            info.setInterestedUnitNumbers(Collections.emptyList());
            info.setInterestedUnitsDetails(Collections.emptyList());
        }

        if (lead.getAssignee() != null) {
            info.setAssigneeId(lead.getAssignee().getId());
            info.setAssigneeName(lead.getAssignee().getName());
        } else {
            info.setAssigneeName("Unassigned");
        }

        if (lead.getCreatedByUser() != null) {
            info.setCreatedById(lead.getCreatedByUser().getId());
            info.setCreatedByName(lead.getCreatedByUser().getEmail());
        }

        if (lead.getProfileImage() != null && !lead.getProfileImage().isEmpty()) {
            info.setProfileImage(lead.getProfileImage());
            try {
                String signedUrl = awsS3Util.generateDownloadPresignedUrl(bucketName, lead.getProfileImage());
                info.setProfileImageUrl(signedUrl);
            } catch (Exception e) {
                log.error("Error generating S3 URL for lead {}", lead.getId(), e);
            }
        }
        return info;
    }

    public CompanyInfo toCompanyInfo(Company company) {
        if (company == null) return null;
        CompanyInfo info = new CompanyInfo();
        info.setId(company.getId());
        info.setCompanyName(company.getCompanyName());
        info.setGstNumber(company.getGstNumber());
        info.setAddress(company.getAddress());
        info.setPhone(company.getPhone());
        info.setEmail(company.getEmail());
        info.setActive(company.getActive());
        return info;
    }

    public RoleInfo toRoleInfo(Role role) {
        if (role == null) return null;
        return RoleInfo.builder().id(role.getId()).name(role.getName()).description(role.getDescription()).build();
    }

    public PropertyTypeInfo toPropertyTypeInfo(PropertyType type) {
        if (type == null) return null;
        PropertyTypeInfo info = new PropertyTypeInfo();
        info.setId(type.getId());
        info.setName(type.getName());
        info.setActive(type.isActive());
        return info;
    }

    public StateInfo toStateInfo(State state) {
        if (state == null) return null;
        return StateInfo.builder().id(state.getId()).name(state.getName()).build();
    }

    public CityInfo toCityInfo(City city) {
        if (city == null) return null;
        return CityInfo.builder().id(city.getId()).name(city.getName()).stateId(city.getState() != null ? city.getState().getId() : null).build();
    }
}