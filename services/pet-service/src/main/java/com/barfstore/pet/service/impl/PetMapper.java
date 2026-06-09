package com.barfstore.pet.service.impl;

import com.barfstore.pet.dto.request.CreatePetRequest;
import com.barfstore.pet.dto.request.UpdatePetRequest;
import com.barfstore.pet.dto.response.PetDetailResponse;
import com.barfstore.pet.dto.response.PetResponse;
import com.barfstore.pet.dto.response.WeightHistoryResponse;
import com.barfstore.pet.model.Pet;
import com.barfstore.pet.model.WeightHistory;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface PetMapper {

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "customerId", ignore = true)
  @Mapping(target = "active", constant = "true")
  @Mapping(target = "createdAt", ignore = true)
  @Mapping(target = "updatedAt", ignore = true)
  @Mapping(target = "weightHistory", ignore = true)
  Pet toEntity(CreatePetRequest request);

  @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
  @Mapping(target = "id", ignore = true)
  @Mapping(target = "customerId", ignore = true)
  @Mapping(target = "active", ignore = true)
  @Mapping(target = "species", ignore = true)
  @Mapping(target = "currentWeightKg", ignore = true)
  @Mapping(target = "createdAt", ignore = true)
  @Mapping(target = "updatedAt", ignore = true)
  @Mapping(target = "weightHistory", ignore = true)
  void updateEntity(UpdatePetRequest request, @MappingTarget Pet pet);

  PetResponse toResponse(Pet pet);

  @Mapping(target = "weightHistory", source = "weightHistory")
  PetDetailResponse toDetailResponse(Pet pet);

  WeightHistoryResponse toWeightHistoryResponse(WeightHistory history);

}
