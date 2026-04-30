package com.acplatform.common;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ItalianHolidayCalendarTest {

    // --- Easter computation ---

    @ParameterizedTest(name = "Easter {0} = {1}-{2}")
    @CsvSource({
            "2019, 4, 21",
            "2024, 3, 31",
            "2025, 4, 20",
            "2026, 4,  5",
    })
    void easterSunday_knownDates(int year, int month, int day) {
        assertThat(ItalianHolidayCalendar.easterSunday(year))
                .isEqualTo(LocalDate.of(year, month, day));
    }

    // --- Easter holiday window ---

    @Test
    void isHoliday_easterSundayAndMondayAreHolidays() {
        // Easter 2025 = April 20, Monday = April 21
        assertThat(ItalianHolidayCalendar.isHoliday(LocalDate.of(2025, 4, 20))).isTrue();
        assertThat(ItalianHolidayCalendar.isHoliday(LocalDate.of(2025, 4, 21))).isTrue();
    }

    @Test
    void isHoliday_saturdayBeforeEaster_isFalse() {
        assertThat(ItalianHolidayCalendar.isHoliday(LocalDate.of(2025, 4, 19))).isFalse();
    }

    @Test
    void isHoliday_tuesdayAfterEaster_isFalse() {
        assertThat(ItalianHolidayCalendar.isHoliday(LocalDate.of(2025, 4, 22))).isFalse();
    }

    // --- Fixed civil holidays ---

    @ParameterizedTest(name = "{1}/{2} is a holiday")
    @CsvSource({
            "2025,  1,  1",   // Capodanno
            "2025,  1,  6",   // Epifania
            "2025,  4, 25",   // Liberazione
            "2025,  5,  1",   // Festa del Lavoro
            "2025,  6,  2",   // Repubblica
            "2025,  8, 15",   // Ferragosto
            "2025, 11,  1",   // Ognissanti
            "2025, 12,  8",   // Immacolata
            "2025, 12, 25",   // Natale
            "2025, 12, 26",   // Santo Stefano
    })
    void isHoliday_fixedHolidays_areRecognised(int year, int month, int day) {
        assertThat(ItalianHolidayCalendar.isHoliday(LocalDate.of(year, month, day))).isTrue();
    }

    @Test
    void isHoliday_fixedHoliday_repeatsAcrossYears() {
        // Natale holds regardless of year
        assertThat(ItalianHolidayCalendar.isHoliday(LocalDate.of(2020, 12, 25))).isTrue();
        assertThat(ItalianHolidayCalendar.isHoliday(LocalDate.of(2030, 12, 25))).isTrue();
    }

    // --- Regular days ---

    @Test
    void isHoliday_ordinaryWorkday_isFalse() {
        // Tuesday 18 March 2025 — no holiday
        assertThat(ItalianHolidayCalendar.isHoliday(LocalDate.of(2025, 3, 18))).isFalse();
    }
}
