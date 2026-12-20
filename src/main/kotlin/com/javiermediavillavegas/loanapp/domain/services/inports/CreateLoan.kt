package com.javiermediavillavegas.loanapp.domain.services.inports

import com.javiermediavillavegas.loanapp.domain.exception.AmountNotAllowedForPlanException
import com.javiermediavillavegas.loanapp.domain.exception.AmountTooSmallForPlanException
import com.javiermediavillavegas.loanapp.domain.exception.CreditDeclinedException
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.MerchantNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.OperationAlreadyPerformedException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanCodeNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanRetiredException
import com.javiermediavillavegas.loanapp.domain.exception.UserNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.model.Loan
import com.javiermediavillavegas.loanapp.domain.model.LoanValues

/** Creates a loan for a user: the schedule the quote gives for the purchase, saved and never recalculated. */
fun interface CreateLoan {

    /**
     * Creates the loan, once for each request key, starting on the day given or today.
     *
     * @throws ForbiddenException if the requesting user is not the user who takes the loan
     * @throws ValidationFailedException if the values or the key are not valid, all the problems together
     * @throws OperationAlreadyPerformedException if the key was already used by an operation that was done
     * @throws UserNotFoundException if the user is not registered
     * @throws MerchantNotFoundException if no merchant has that id
     * @throws PaymentPlanCodeNotFoundException if no plan has that code
     * @throws PaymentPlanRetiredException if the plan is retired
     * @throws AmountNotAllowedForPlanException if the amount is outside the plan's limits
     * @throws AmountTooSmallForPlanException if an installment would pay 0 or less of the purchase
     * @throws CreditDeclinedException if the credit decision declines the loan, with every reason
     */
    fun create(input: Input): Output

    data class Input(
        val requestingUserId: Long,
        val userId: Long,
        val values: LoanValues,
        val idempotencyKey: String,
    )

    data class Output(val loan: Loan)
}
