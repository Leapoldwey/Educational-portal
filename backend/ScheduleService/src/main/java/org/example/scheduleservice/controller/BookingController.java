package org.example.scheduleservice.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.example.scheduleservice.config.ActorContextResolver;
import org.example.scheduleservice.dto.booking.*;
import org.example.scheduleservice.enums.ActorType;
import org.example.scheduleservice.service.BookingService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/bookings")
@Tag(name = "Бронирования", description = "Создание, подтверждение, отмена занятий")
public class BookingController {
    private final BookingService bookingService;
    private final ActorContextResolver actorContextResolver;

    @PostMapping
    public ResponseEntity<CreatedBooking> create(@AuthenticationPrincipal Jwt jwt,
                                                 @RequestHeader("X-Actor-Type") ActorType actorType,
                                                 @RequestBody CreatingBooking booking) {
        actorContextResolver.validate(jwt, actorType);

        return new ResponseEntity<>(bookingService.create(
                UUID.fromString(jwt.getSubject()),
                actorType,
                booking),
                HttpStatus.CREATED
        );
    }

    @PostMapping("/fromSlot")
    public ResponseEntity<CreatedBooking> createFromSlot(@AuthenticationPrincipal Jwt jwt,
                                                         @RequestBody CreatingBookingFromSlotRequest dto) {
        return new ResponseEntity<>(bookingService.createFromSlot(
                UUID.fromString(jwt.getSubject()),
                dto.slotInstanceId()),
                HttpStatus.CREATED
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<UpdatedBooking> update(@AuthenticationPrincipal Jwt jwt,
                                                 @PathVariable("id") UUID id,
                                                 @RequestHeader("X-Actor-Type") ActorType actorType,
                                                 @RequestBody UpdatingBooking booking) {
        actorContextResolver.validate(jwt, actorType);

        return new ResponseEntity<>(bookingService.update(
                id,
                UUID.fromString(jwt.getSubject()),
                actorType,
                booking),
                HttpStatus.OK
        );
    }

    @PostMapping("/confirm/{bookingId}")
    public ResponseEntity<BookingDto> confirm(@AuthenticationPrincipal Jwt jwt,
                                              @PathVariable("bookingId") UUID bookingId) {
        return new ResponseEntity<>(bookingService.confirm(
                UUID.fromString(jwt.getSubject()), bookingId),
                HttpStatus.OK
        );
    }

    @PostMapping("/reject/{bookingId}")
    public ResponseEntity<BookingDto> reject(@AuthenticationPrincipal Jwt jwt,
                                              @PathVariable("bookingId") UUID bookingId) {
        return new ResponseEntity<>(bookingService.reject(
                UUID.fromString(jwt.getSubject()),
                bookingId),
                HttpStatus.OK
        );
    }

    @PostMapping("/cancel/{bookingId}")
    public ResponseEntity<BookingDto> cancel(@AuthenticationPrincipal Jwt jwt,
                                             @RequestHeader("X-Actor-Type") ActorType actorType,
                                             @PathVariable("bookingId") UUID bookingId) {
        actorContextResolver.validate(jwt, actorType);

        return new ResponseEntity<>(bookingService.cancel(
                UUID.fromString(jwt.getSubject()),
                actorType,
                bookingId),
                HttpStatus.OK
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookingDto> findById(@PathVariable("id") UUID id) {
        return new ResponseEntity<>(bookingService.findById(id), HttpStatus.OK);
    }

    @GetMapping("/tutor/{id}")
    public ResponseEntity<Page<BookingDto>> findAllByTutorId(@PathVariable("id") UUID tutorId,
            @PageableDefault(size = 20, sort = "startTime", direction = Sort.Direction.ASC) Pageable pageable) {
        return new ResponseEntity<>(bookingService.findAllByTutorId(tutorId, pageable), HttpStatus.OK);
    }

    @GetMapping("/student/{id}")
    public ResponseEntity<Page<BookingDto>> findAllByStudentId(@PathVariable("id") UUID studentId,
            @PageableDefault(size = 20, sort = "startTime", direction = Sort.Direction.ASC) Pageable pageable) {
        return new ResponseEntity<>(bookingService.findAllByStudentId(studentId, pageable), HttpStatus.OK);
    }

    @GetMapping("/confirmed-for-tutor/{tutorId}")
    public ResponseEntity<Page<BookingDto>> findAllConfirmedByTutorId(
            @PathVariable("tutorId") UUID tutorId,
            @PageableDefault(size = 20, sort = "startTime", direction = Sort.Direction.ASC) Pageable pageable) {
        return new ResponseEntity<>(bookingService.findAllConfirmedByTutorId(tutorId, pageable), HttpStatus.OK);
    }


    @GetMapping("/confirmed-for-student/{studentId}")
    public ResponseEntity<Page<BookingDto>> findAllConfirmedByStudentId(
            @PathVariable("studentId") UUID tutorId,
            @PageableDefault(size = 20, sort = "startTime", direction = Sort.Direction.ASC) Pageable pageable) {
        return new ResponseEntity<>(bookingService.findAllConfirmedByStudentId(tutorId, pageable), HttpStatus.OK);
    }

    @GetMapping("/completed-for-tutor/{tutorId}")
    public ResponseEntity<Page<BookingDto>> findAllCompletedByTutorId(
            @PathVariable("tutorId") UUID tutorId,
            @PageableDefault(size = 20, sort = "startTime", direction = Sort.Direction.ASC) Pageable pageable) {
        return new ResponseEntity<>(bookingService.findAllCompletedByTutorId(tutorId, pageable), HttpStatus.OK);
    }

    @GetMapping("/completed-for-student/{studentId}")
    public ResponseEntity<Page<BookingDto>> findAllCompletedByStudentId(
            @PathVariable("studentId") UUID studentId,
            @PageableDefault(size = 20, sort = "startTime", direction = Sort.Direction.ASC) Pageable pageable) {
        return new ResponseEntity<>(bookingService.findAllCompletedByStudentId(studentId, pageable), HttpStatus.OK);
    }

    @GetMapping("/canceled-for-tutor/{tutorId}")
    public ResponseEntity<Page<BookingDto>> findAllCancelledByTutorId(
            @PathVariable("tutorId") UUID tutorId,
            @PageableDefault(size = 20, sort = "startTime", direction = Sort.Direction.ASC) Pageable pageable) {
        return new ResponseEntity<>(bookingService.findAllCancelledByTutorId(tutorId, pageable), HttpStatus.OK);
    }
    @GetMapping("/canceled-for-student/{studentId}")
    public ResponseEntity<Page<BookingDto>> findAllCancelledByStudentId(
            @PathVariable("studentId") UUID studentId,
            @PageableDefault(size = 20, sort = "startTime", direction = Sort.Direction.ASC) Pageable pageable) {
        return new ResponseEntity<>(bookingService.findAllCancelledByStudentId(studentId, pageable), HttpStatus.OK);
    }


    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteById(@AuthenticationPrincipal Jwt jwt,
                                           @RequestHeader("X-Actor-Type") ActorType actorType,
                                           @PathVariable("id") UUID bookingId) {
        actorContextResolver.validate(jwt, actorType);

        bookingService.deleteById(bookingId, UUID.fromString(jwt.getSubject()), actorType);

        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }
}
