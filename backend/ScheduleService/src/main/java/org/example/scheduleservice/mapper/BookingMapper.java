package org.example.scheduleservice.mapper;

import org.example.scheduleservice.dto.booking.BookingDto;
import org.example.scheduleservice.dto.booking.CreatedBooking;
import org.example.scheduleservice.dto.booking.UpdatedBooking;
import org.example.scheduleservice.dto.booking.UpdatingBooking;
import org.example.scheduleservice.entity.Booking;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface BookingMapper {
    BookingDto toDto(Booking booking);

    CreatedBooking toCreatedDto(Booking booking);

    UpdatedBooking toUpdatedDto(Booking booking);

    void updatingFromDto(UpdatingBooking updatingBooking, @MappingTarget Booking booking);
}
