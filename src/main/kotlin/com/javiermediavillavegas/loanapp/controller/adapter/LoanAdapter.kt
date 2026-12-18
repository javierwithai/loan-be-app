package com.javiermediavillavegas.loanapp.controller.adapter

import com.javiermediavillavegas.loanapp.controller.dto.CreateLoanRequest
import com.javiermediavillavegas.loanapp.controller.dto.LoanInstallmentResponse
import com.javiermediavillavegas.loanapp.controller.dto.LoanResponse
import com.javiermediavillavegas.loanapp.controller.dto.PlanFrequencyDto
import com.javiermediavillavegas.loanapp.domain.model.Loan
import com.javiermediavillavegas.loanapp.domain.model.LoanInstallment
import com.javiermediavillavegas.loanapp.domain.model.LoanValues
import com.javiermediavillavegas.loanapp.domain.services.inports.CreateLoan
import java.time.LocalDate
import org.springframework.stereotype.Component

/** Turns the controller's DTOs into what the domain uses, and the domain's loans into DTOs. */
@Component
class LoanAdapter {

    /** The request must have been validated: nothing is missing and the start date is a date, so `!!` is safe. */
    fun toCreateInput(
        requestingUserId: Long,
        userId: Long,
        idempotencyKey: String,
        request: CreateLoanRequest,
    ): CreateLoan.Input =
        CreateLoan.Input(
            requestingUserId = requestingUserId,
            userId = userId,
            values = LoanValues(
                merchantId = request.merchantId!!,
                amount = request.amount!!.longValueExact(),
                planCode = request.plan!!,
                startDate = request.startDate?.let(LocalDate::parse),
            ),
            idempotencyKey = idempotencyKey,
        )

    fun toResponse(loan: Loan): LoanResponse =
        LoanResponse(
            id = loan.id,
            userId = loan.userId,
            merchantId = loan.merchantId,
            amount = loan.amount,
            startDate = loan.startDate.toString(),
            plan = loan.planCode,
            frequency = PlanFrequencyDto.valueOf(loan.frequency.name),
            aprBasisPoints = loan.aprBasisPoints,
            status = loan.status.name,
            installments = loan.installments.map(::toResponse),
            totalInterest = loan.totalInterest,
            totalToPay = loan.totalToPay,
            createdAt = loan.createdAt,
        )

    private fun toResponse(installment: LoanInstallment) =
        LoanInstallmentResponse(
            number = installment.number,
            dueDate = installment.dueDate.toString(),
            principal = installment.principal,
            interest = installment.interest,
            total = installment.total,
            state = installment.state?.name,
        )
}
