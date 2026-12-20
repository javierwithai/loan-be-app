package com.javiermediavillavegas.loanapp.domain.model

/** Whether an installment was paid. An installment with no state is not paid yet and not due. */
enum class InstallmentState {
    PAID,
    NOT_PAID,
}
