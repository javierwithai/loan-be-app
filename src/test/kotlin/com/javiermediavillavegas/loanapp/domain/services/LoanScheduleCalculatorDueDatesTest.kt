package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import java.time.LocalDate
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test (no mocks) of the due dates of [LoanScheduleCalculator]. */
class LoanScheduleCalculatorDueDatesTest {

    private val calculator = LoanScheduleCalculator()

    private fun date(text: String) = LocalDate.parse(text)

    private fun biweekly(installments: Int, start: String) =
        calculator.dueDates(PlanFrequency.BIWEEKLY, installments, date(start))

    private fun monthly(installments: Int, start: String) =
        calculator.dueDates(PlanFrequency.MONTHLY, installments, date(start))

    // Every 2 weeks

    @Test
    fun everyTwoWeeksTheFirstIsDueFourteenDaysAfterTheStartDateAndTheNextOnesEveryFourteen() {
        assertThat(biweekly(4, "2026-12-15").dates)
            .containsExactly(date("2026-12-29"), date("2027-01-12"), date("2027-01-26"), date("2027-02-09"))
    }

    @Test
    fun everyTwoWeeksNothingIsDueOnTheStartDate() {
        assertThat(biweekly(1, "2026-12-15").dates).containsExactly(date("2026-12-29"))
    }

    @Test
    fun everyTwoWeeksTheDatesCanGoThroughTheLeapDay() {
        assertThat(biweekly(2, "2028-02-15").dates).containsExactly(date("2028-02-29"), date("2028-03-14"))
    }

    @Test
    fun everyTwoWeeksTheDatesCanGoThroughTheEndOfAYear() {
        assertThat(biweekly(2, "2026-12-20").dates).containsExactly(date("2027-01-03"), date("2027-01-17"))
    }

    @Test
    fun everyTwoWeeksTheFirstDateIsNeverPostponed() {
        assertThat(biweekly(4, "2026-12-15").postponedFrom).isNull()
    }

    // Monthly: the first one

    @Test
    fun monthlyTheFirstIsDueTheLastDayOfTheStartMonthWhen21DaysAreLeft() {
        assertThat(monthly(3, "2026-03-10").dates)
            .containsExactly(date("2026-03-31"), date("2026-04-30"), date("2026-05-31"))
    }

    @Test
    fun monthlyTheFirstIsDueTheLastDayOfTheStartMonthWhen30DaysAreLeft() {
        assertThat(monthly(1, "2026-03-01").dates).containsExactly(date("2026-03-31"))
    }

    @Test
    fun monthlyTheFirstIsDueTheLastDayOfTheStartMonthWhen15DaysAreLeft() {
        assertThat(monthly(3, "2026-03-16").dates)
            .containsExactly(date("2026-03-31"), date("2026-04-30"), date("2026-05-31"))
    }

    @Test
    fun monthlyTheFirstIsNotPostponedWhen15DaysAreLeft() {
        assertThat(monthly(3, "2026-03-16").postponedFrom).isNull()
    }

    @Test
    fun monthlyTheFirstIsDueTheLastDayOfTheNextMonthWhen14DaysAreLeft() {
        assertThat(monthly(3, "2026-03-17").dates)
            .containsExactly(date("2026-04-30"), date("2026-05-31"), date("2026-06-30"))
    }

    @Test
    fun monthlyAPostponedFirstSaysWhichDateItWouldHaveHad() {
        assertThat(monthly(3, "2026-03-17").postponedFrom).isEqualTo(date("2026-03-31"))
    }

    @Test
    fun monthlyTheFirstIsDueTheLastDayOfTheNextMonthWhen11DaysAreLeft() {
        assertThat(monthly(3, "2026-03-20").dates)
            .containsExactly(date("2026-04-30"), date("2026-05-31"), date("2026-06-30"))
    }

    @Test
    fun monthlyAPurchaseOnTheLastDayOfTheMonthIsPostponedToTheNextOne() {
        val dueDates = monthly(2, "2026-03-31")

        assertThat(dueDates.dates).containsExactly(date("2026-04-30"), date("2026-05-31"))
        assertThat(dueDates.postponedFrom).isEqualTo(date("2026-03-31"))
    }

    // Monthly: the end of the year, February

    @Test
    fun monthlyAStartInDecemberWithEnoughDaysLeftIsDueTheEndOfDecember() {
        assertThat(monthly(3, "2026-12-15").dates)
            .containsExactly(date("2026-12-31"), date("2027-01-31"), date("2027-02-28"))
    }

    @Test
    fun monthlyAPostponedStartInDecemberIsDueTheEndOfJanuary() {
        val dueDates = monthly(2, "2026-12-20")

        assertThat(dueDates.dates).containsExactly(date("2027-01-31"), date("2027-02-28"))
        assertThat(dueDates.postponedFrom).isEqualTo(date("2026-12-31"))
    }

    @Test
    fun monthlyTwelveInstallmentsEndTheLastDayOfTheEleventhFollowingMonth() {
        assertThat(monthly(12, "2026-12-15").dates).hasSize(12).endsWith(date("2027-11-30"))
    }

    @Test
    fun monthlyFebruaryOfALeapYearEndsOnThe29th() {
        assertThat(monthly(2, "2028-02-14").dates).containsExactly(date("2028-02-29"), date("2028-03-31"))
    }

    @Test
    fun monthlyAStartInALeapFebruaryWith15DaysLeftIsNotPostponed() {
        assertThat(monthly(2, "2028-02-14").postponedFrom).isNull()
    }

    @Test
    fun monthlyAStartInALeapFebruaryWith14DaysLeftIsPostponedFromThe29th() {
        val dueDates = monthly(2, "2028-02-15")

        assertThat(dueDates.dates).containsExactly(date("2028-03-31"), date("2028-04-30"))
        assertThat(dueDates.postponedFrom).isEqualTo(date("2028-02-29"))
    }

    @Test
    fun monthlyFebruaryOfANormalYearEndsOnThe28th() {
        assertThat(monthly(2, "2027-02-13").dates).containsExactly(date("2027-02-28"), date("2027-03-31"))
    }

    @Test
    fun monthlyAStartInANormalFebruaryWith14DaysLeftIsPostponedFromThe28th() {
        val dueDates = monthly(2, "2027-02-14")

        assertThat(dueDates.dates).containsExactly(date("2027-03-31"), date("2027-04-30"))
        assertThat(dueDates.postponedFrom).isEqualTo(date("2027-02-28"))
    }
}
