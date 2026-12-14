package com.javiermediavillavegas.loanapp.domain.model

/** Whether customers can still choose a payment plan. */
enum class PlanStatus {
    ACTIVE,

    /** No longer offered. Never active again. */
    RETIRED,
}
