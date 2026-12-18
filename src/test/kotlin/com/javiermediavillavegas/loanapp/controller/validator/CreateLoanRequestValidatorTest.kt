package com.javiermediavillavegas.loanapp.controller.validator

import com.javiermediavillavegas.loanapp.controller.dto.CreateLoanRequest
import com.javiermediavillavegas.loanapp.controller.validator.FieldViolation.Code
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import java.math.BigDecimal
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.catchThrowableOfType
import org.junit.jupiter.api.Test

/** Unit test (no Spring) of [CreateLoanRequestValidator]: what can be read in a request to create a loan. */
class CreateLoanRequestValidatorTest {

    private val validator = CreateLoanRequestValidator()

    private val valid = CreateLoanRequest(merchantId = 1, amount = BigDecimal("10000"), plan = "PAY_IN_4", startDate = null)

    private fun violationsOf(request: CreateLoanRequest) =
        catchThrowableOfType(ValidationException::class.java) { validator.validate(request) }.violations

    private fun about(field: String, code: Code) = FieldViolation(Subject.LOAN, field, code)

    @Test
    fun acceptsARequestWithNoStartDate() {
        assertThatCode { validator.validate(valid) }.doesNotThrowAnyException()
    }

    @Test
    fun acceptsAStartDateWrittenAsADate() {
        assertThatCode { validator.validate(valid.copy(startDate = "2027-01-05")) }.doesNotThrowAnyException()
    }

    @Test
    fun acceptsAnAmountWrittenWithZeroDecimals() {
        assertThatCode { validator.validate(valid.copy(amount = BigDecimal("10000.00"))) }.doesNotThrowAnyException()
    }

    @Test
    fun reportsEveryMissingFieldAtOnceInTheOrderOfTheRequest() {
        val request = CreateLoanRequest(merchantId = null, amount = null, plan = null, startDate = null)

        assertThat(violationsOf(request)).containsExactly(
            about("merchantId", Code.REQUIRED),
            about("amount", Code.REQUIRED),
            about("plan", Code.REQUIRED),
        )
    }

    @Test
    fun aBlankPlanIsMissing() {
        assertThat(violationsOf(valid.copy(plan = "  "))).containsExactly(about("plan", Code.REQUIRED))
    }

    @Test
    fun anAmountWithDecimalsIsNotAWholeNumberOfCents() {
        assertThat(violationsOf(valid.copy(amount = BigDecimal("10.5")))).containsExactly(about("amount", Code.INVALID))
    }

    @Test
    fun anAmountTooBigToBeANumberOfCentsIsInvalid() {
        val request = valid.copy(amount = BigDecimal("1E+30"))

        assertThat(violationsOf(request)).containsExactly(about("amount", Code.INVALID))
    }

    @Test
    fun aStartDateThatIsNotADateIsInvalid() {
        assertThat(violationsOf(valid.copy(startDate = "soon"))).containsExactly(about("startDate", Code.INVALID))
    }

    @Test
    fun aStartDateThatDoesNotExistIsInvalid() {
        assertThat(violationsOf(valid.copy(startDate = "2027-02-30"))).containsExactly(about("startDate", Code.INVALID))
    }

    @Test
    fun reportsAMissingFieldAndAWrongStartDateTogether() {
        val request = valid.copy(merchantId = null, startDate = "soon")

        assertThat(violationsOf(request)).containsExactly(
            about("merchantId", Code.REQUIRED),
            about("startDate", Code.INVALID),
        )
    }
}
