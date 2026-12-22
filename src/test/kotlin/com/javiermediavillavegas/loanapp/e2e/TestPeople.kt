package com.javiermediavillavegas.loanapp.e2e

/**
 * A user as the login application registers it. Tests use the named people below and say with `copy` only what
 * differs, so what each test is about is the only thing written in it. `age` is text so that a test can send what is
 * not a whole number.
 */
data class TestUser(
    val id: Long,
    val firstName: String,
    val lastName: String,
    val age: String,
    val email: String,
) {
    fun json() =
        """{ "id": $id, "firstName": "$firstName", "lastName": "$lastName", "age": $age, "email": "$email" }"""

    /** The same user with no id, so that the service assigns one. */
    fun jsonWithoutId() =
        """{ "firstName": "$firstName", "lastName": "$lastName", "age": $age, "email": "$email" }"""
}

/** A merchant as an operator registers it. */
data class TestMerchant(val name: String) {
    fun json() = """{ "name": "$name" }"""
}

val ANA = TestUser(id = 20, firstName = "Ana", lastName = "García", age = "30", email = "ana@example.com")
val BEA = TestUser(id = 10, firstName = "Bea", lastName = "Soto", age = "41", email = "bea@example.com")
val EVA = TestUser(id = 30, firstName = "Eva", lastName = "Ruiz", age = "25", email = "eva@example.com")

val BOOK_STORE = TestMerchant(name = "Book Store")
val TOY_STORE = TestMerchant(name = "Toy Store")
val BIKE_STORE = TestMerchant(name = "Bike Store")
