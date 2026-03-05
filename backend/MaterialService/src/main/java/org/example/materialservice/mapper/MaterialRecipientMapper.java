package org.example.materialservice.mapper;

import org.example.materialservice.dto.recipient.CreatedMaterialRecipient;
import org.example.materialservice.dto.recipient.CreatingMaterialRecipient;
import org.example.materialservice.dto.recipient.MaterialRecipientDto;
import org.example.materialservice.entity.MaterialRecipient;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface MaterialRecipientMapper {
    MaterialRecipient toEntity(CreatingMaterialRecipient creatingMaterialRecipient);

    MaterialRecipientDto toDto(MaterialRecipient materialRecipient);

    CreatedMaterialRecipient toCreatedDto(MaterialRecipient materialRecipient);
}
