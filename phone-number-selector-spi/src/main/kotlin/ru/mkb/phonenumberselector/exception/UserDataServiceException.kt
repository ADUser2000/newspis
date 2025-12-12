package ru.mkb.phonenumberselector.exception

class UserDataServiceException(
    val statusCode: Int,
    val userId: String?,
    message: String = "Error during request user data: userId=$userId, status=$statusCode"
) : RuntimeException(message)
