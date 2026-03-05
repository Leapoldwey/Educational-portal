package org.example.scheduleservice.mapper;

import org.example.scheduleservice.dto.weeklyTimeSlot.UpdatedWeeklyTimeSlot;
import org.example.scheduleservice.dto.weeklyTimeSlot.WeeklyTimeSlotDto;
import org.example.scheduleservice.entity.WeeklyTimeSlot;
import org.mapstruct.Mapper;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface WeeklyTimeSlotMapper {
    WeeklyTimeSlotDto toDto(WeeklyTimeSlot weeklyTimeSlot);

    WeeklyTimeSlot toEntity(WeeklyTimeSlotDto weeklyTimeSlotDto);

    UpdatedWeeklyTimeSlot toUpdatedDto(WeeklyTimeSlot weeklyTimeSlot);
}
