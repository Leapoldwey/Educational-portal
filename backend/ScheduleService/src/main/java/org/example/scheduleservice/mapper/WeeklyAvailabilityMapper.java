package org.example.scheduleservice.mapper;

import org.example.scheduleservice.dto.weeklyAvailability.*;
import org.example.scheduleservice.entity.WeeklyAvailability;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
uses = { WeeklyTimeSlotMapper.class })
public interface WeeklyAvailabilityMapper {
    WeeklyAvailability toEntity(CreatingWeeklyAvailability weeklyAvailability);

    WeeklyAvailabilityDto toDto(WeeklyAvailability weeklyAvailability);

    CreatedWeeklyAvailability toCreatedDto(WeeklyAvailability weeklyAvailability);

    UpdatedWeeklyAvailability toUpdatedDto(WeeklyAvailability weeklyAvailability);


    void updatingWeeklyAvailabilityFromDto(UpdatingWeeklyAvailability weeklyAvailabilityDto,
                                           @MappingTarget WeeklyAvailability weeklyAvailability);


}
