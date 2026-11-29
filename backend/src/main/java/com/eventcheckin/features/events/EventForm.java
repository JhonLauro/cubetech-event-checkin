package com.eventcheckin.features.events;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Staff create/edit form. Date and times are Cebu local time. */
public record EventForm(

        @NotBlank(message = "Enter a title.")
        @Size(max = 150, message = "Title must be 150 characters or fewer.")
        String title,

        @Size(max = 2000, message = "Description must be 2000 characters or fewer.")
        String description,

        @NotBlank(message = "Enter a venue.")
        @Size(max = 200, message = "Venue must be 200 characters or fewer.")
        String venue,

        @NotNull(message = "Choose a date.")
        LocalDate date,

        @NotNull(message = "Choose a start time.")
        LocalTime startTime,

        @NotNull(message = "Choose an end time.")
        LocalTime endTime,

        @NotNull(message = "Enter a capacity.")
        @Min(value = 1, message = "Capacity must be at least 1.")
        @Max(value = 100000, message = "Capacity is too large.")
        Integer capacity,

        @NotNull(message = "Choose a status.")
        EventStatus status) {
}
