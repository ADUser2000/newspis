package ru.mkb.phonenumberselector.dto

import com.fasterxml.jackson.annotation.JsonIgnoreProperties

object PersonDTO {

    object Request {
        data class Person(
            val personKeycloakId: String,
            val phone: String? = null,
            val email: String? = null
        )
    }

    object Response {
        @JsonIgnoreProperties(ignoreUnknown = true)
        data class PersonData(
            val result: Result?,
            val error: String?,
            val traceId: String?
        )

        @JsonIgnoreProperties(ignoreUnknown = true)
        data class Result(
            val person: Person?
        )

        @JsonIgnoreProperties(ignoreUnknown = true)
        data class Person(
            val personKeycloakId: String?,
            val lastName: String?,
            val firstName: String?,
            val middleName: String?,
            val lastNameTranslit: String?,
            val officials: List<Official>?
        )

        @JsonIgnoreProperties(ignoreUnknown = true)
        data class Official(
            val officialSiebelId: String?,
            val organizationFullName: String?,
            val organizationShortName: String?,
            val organizationClientCode: String?,
            val phone: String?
        )
    }
}
