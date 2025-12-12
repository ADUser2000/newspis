package ru.mkb.loginrestored.dto

data class EmailDetails(
    val subject: String,
    val body: String,
    val from: String,
    val to: String,
    val cc: String? = null,
    val bcc: String? = null,
    val isHtml: Boolean = true,
    val clientCode: Int = 0,
    val siebelId: String
)
