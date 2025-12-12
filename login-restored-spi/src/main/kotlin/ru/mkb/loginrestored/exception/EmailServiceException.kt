package ru.mkb.loginrestored.exception

class EmailServiceException(
    val statusCode: Int,
    val url: String,
    val userId: String?,
    val responseBody: String?
) : RuntimeException(
    "Email send failed: status=$statusCode, url=$url, userId=$userId"
)
