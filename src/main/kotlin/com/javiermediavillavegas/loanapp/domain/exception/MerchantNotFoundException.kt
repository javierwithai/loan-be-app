package com.javiermediavillavegas.loanapp.domain.exception

/** Thrown when no merchant has the given id. */
class MerchantNotFoundException(val merchantId: Long) : DomainException("Merchant $merchantId does not exist.")
