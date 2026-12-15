package com.javiermediavillavegas.loanapp.repository.paymentplan

import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanCodeAlreadyExistsException
import com.javiermediavillavegas.loanapp.domain.services.outports.FindPaymentPlan
import com.javiermediavillavegas.loanapp.domain.services.outports.FindPaymentPlanByCode
import com.javiermediavillavegas.loanapp.domain.services.outports.FindPaymentPlans
import com.javiermediavillavegas.loanapp.domain.services.outports.MarkPaymentPlanRetired
import com.javiermediavillavegas.loanapp.domain.services.outports.SavePaymentPlan
import com.javiermediavillavegas.loanapp.repository.paymentplan.adapter.PaymentPlanEntityAdapter
import java.sql.SQLIntegrityConstraintViolationException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Repository

/** Stores and finds payment plans in the database. */
@Repository
class PaymentPlanRepository(
    private val jpaRepository: PaymentPlanJpaRepository,
    private val adapter: PaymentPlanEntityAdapter,
) : SavePaymentPlan, FindPaymentPlan, FindPaymentPlanByCode, FindPaymentPlans, MarkPaymentPlanRetired {

    override fun save(input: SavePaymentPlan.Input): SavePaymentPlan.Output {
        val entity = adapter.toNewEntity(input.values, input.createdAt)
        val saved = try {
            jpaRepository.saveAndFlush(entity)
        } catch (exception: DataIntegrityViolationException) {
            if (isTakenCode(exception)) {
                throw PaymentPlanCodeAlreadyExistsException(input.values.code)
            }
            throw exception
        }
        return SavePaymentPlan.Output(adapter.toModel(saved))
    }

    override fun find(input: FindPaymentPlan.Input): FindPaymentPlan.Output =
        FindPaymentPlan.Output(jpaRepository.findById(input.planId).orElse(null)?.let(adapter::toModel))

    // TODO(2026-12-15, Javier) LOAN_APP-6: implemented in Repositories (task 7).
    override fun find(input: FindPaymentPlanByCode.Input): FindPaymentPlanByCode.Output =
        throw UnsupportedOperationException("Not implemented yet")

    override fun find(input: FindPaymentPlans.Input): FindPaymentPlans.Output =
        FindPaymentPlans.Output(
            jpaRepository.findByStatusInOrderByCodeAsc(input.statuses).map(adapter::toModel)
        )

    override fun markRetired(input: MarkPaymentPlanRetired.Input): MarkPaymentPlanRetired.Output =
        MarkPaymentPlanRetired.Output(jpaRepository.retireIfActive(input.planId) == 1)

    /**
     * Whether the database refused the row for a duplicate key (MySQL error 1062), and not for anything else. The only
     * unique key a new row can break is the code: the id is given by the database. A new unique column in this table
     * would need this check to tell them apart by the constraint's name.
     */
    private fun isTakenCode(exception: DataIntegrityViolationException): Boolean =
        generateSequence<Throwable>(exception) { it.cause }
            .filterIsInstance<SQLIntegrityConstraintViolationException>()
            .map { it.errorCode }
            .contains(DUPLICATE_KEY)

    private companion object {
        const val DUPLICATE_KEY = 1062
    }
}
