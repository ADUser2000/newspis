package ru.mkb.changepassword.dto

import com.fasterxml.jackson.annotation.JsonProperty

data class RegistrationDTO(
    @JsonProperty("Login")
    val login: String,
    
    @JsonProperty("PersonSsoId")
    val personSsoId: String,
    
    @JsonProperty("DemandId")
    val demandId: String
)
