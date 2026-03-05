package org.example.scheduleservice.mapper;

import org.example.scheduleservice.dto.availability.*;
import org.example.scheduleservice.entity.AvailabilitySlot;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface AvailabilitySlotMapper {
    AvailabilitySlot toEntity(CreatingAvailabilitySlot creatingAvailabilitySlot);

    AvailabilitySlotDto toDto(AvailabilitySlot availabilitySlot);

    CreatedAvailabilitySlot toCreatedDto(AvailabilitySlot availabilitySlot);

    UpdatedAvailabilitySlot toUpdatedDto(AvailabilitySlot availabilitySlot);

    void updatingFromDto(UpdatingAvailabilitySlot updatingAvailabilitySlot,
                         @MappingTarget AvailabilitySlot availabilitySlot);
}
