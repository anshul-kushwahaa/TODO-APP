package com.todoapp.dto;

import java.time.LocalDate;

/** Tasks created and completed on one calendar day (used for the dashboard chart). */
public record DayActivity(LocalDate date, long created, long completed) {
}
