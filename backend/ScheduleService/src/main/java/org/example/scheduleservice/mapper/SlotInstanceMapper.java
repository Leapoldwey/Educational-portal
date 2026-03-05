package org.example.scheduleservice.mapper;

import org.example.scheduleservice.dto.slotInstance.SlotInstanceDto;
import org.example.scheduleservice.entity.SlotInstance;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface SlotInstanceMapper {
    SlotInstanceDto toDto(SlotInstance slotInstance);
}
