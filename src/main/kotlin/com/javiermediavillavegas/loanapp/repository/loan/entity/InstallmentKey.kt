package com.javiermediavillavegas.loanapp.repository.loan.entity

import java.io.Serializable

/** The primary key of an installment: its loan and its number. JPA needs it as a class of its own. */
data class InstallmentKey(
    var loan: Long = 0,
    var number: Int = 0,
) : Serializable {

    private companion object {
        const val serialVersionUID = 1L
    }
}
