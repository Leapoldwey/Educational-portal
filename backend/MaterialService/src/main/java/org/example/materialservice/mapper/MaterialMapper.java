package org.example.materialservice.mapper;

import org.example.materialservice.dto.material.*;
import org.example.materialservice.entity.Material;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface MaterialMapper {
    Material toEntity(CreatingMaterial creatingMaterial);

    MaterialDto toDto(Material material);

    CreatedMaterial toCreatedDto(Material material);

    UpdatedMaterial toUpdatedDto(Material material);

    void updateFromDto(UpdatingMaterial updatingMaterial, @MappingTarget Material material);
}
