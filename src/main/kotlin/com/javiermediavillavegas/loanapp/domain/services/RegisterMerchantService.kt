package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.authorization.OperatorAuthorization
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.services.inports.RegisterMerchant
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveMerchant
import com.javiermediavillavegas.loanapp.domain.validators.MerchantValidator
import java.time.Clock
import java.time.Instant
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** Registers merchants. */
@Service
@Transactional
class RegisterMerchantService(
    private val saveMerchant: SaveMerchant,
    private val operatorAuthorization: OperatorAuthorization,
    private val merchantValidator: MerchantValidator,
    private val idempotency: IdempotencyComponent,
    private val clock: Clock,
) : RegisterMerchant {

    override fun register(input: RegisterMerchant.Input): RegisterMerchant.Output {
        operatorAuthorization.requireOperator(input.requestingUserId)
        val violations = merchantValidator.violations(input.values) + idempotency.violations(input.idempotencyKey)
        if (violations.isNotEmpty()) {
            throw ValidationFailedException(Subject.MERCHANT, violations)
        }
        idempotency.requireNotPerformed(input.idempotencyKey)
        val saved = saveMerchant.save(SaveMerchant.Input(input.values, Instant.now(clock)))
        idempotency.markPerformed(input.idempotencyKey)
        LOG.info("Merchant {} registered by user {}", saved.merchant.id, input.requestingUserId)
        return RegisterMerchant.Output(saved.merchant)
    }

    private companion object {
        val LOG = LoggerFactory.getLogger(RegisterMerchantService::class.java)
    }
}
