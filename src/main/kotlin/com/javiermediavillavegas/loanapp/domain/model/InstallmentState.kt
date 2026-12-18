package com.javiermediavillavegas.loanapp.domain.model

/** Whether an installment was paid. An installment with no state is one for which that has no meaning yet. */
enum class InstallmentState {
    PAID,
    NOT_PAID,
}
