package ru.mkb.changepassword.service

import jakarta.ws.rs.core.HttpHeaders
import jakarta.ws.rs.core.MediaType
import org.keycloak.authentication.AuthenticationFlowContext
import org.keycloak.broker.provider.util.SimpleHttp
import ru.mkb.changepassword.constant.ChangePasswordConstants
import ru.mkb.changepassword.dto.RegistrationDTO
import java.util.logging.Logger

class RegistrationException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

class RegistrationService {

    private val logger = Logger.getLogger(RegistrationService::class.java.name)

    fun sendLogin(registrationDTO: RegistrationDTO, context: AuthenticationFlowContext) {
        val registrationServiceUrl = getRegistrationServiceUrl(context)
        val userId = context.user?.id ?: "unknown"

        if (registrationServiceUrl.isBlank()) {
            logger.warning("userId: $userId | Registration service URL is not configured")
            throw RegistrationException("Registration service URL is not configured")
        }

        logger.info("userId: $userId | Making request to: $registrationServiceUrl")

        val simpleHttp = SimpleHttp.doPost(registrationServiceUrl, context.session)
            .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON)
            .json(registrationDTO)
            .connectTimeoutMillis(TIMEOUT_MILLIS)
            .socketTimeOutMillis(TIMEOUT_MILLIS)

        simpleHttp.asResponse().use { response ->
            val statusCode = response.status
            val responseBody = response.asString()
            
            logger.info("userId: $userId | Response status: $statusCode")
            logger.fine("userId: $userId | Response data: $responseBody")

            if (statusCode != HTTP_OK) {
                throw RegistrationException(
                    "Error during registration for userId: $userId, status: $statusCode"
                )
            }
        }
    }

    private fun getRegistrationServiceUrl(context: AuthenticationFlowContext): String =
        context.authenticatorConfig
            ?.config
            ?.get(ChangePasswordConstants.REGISTRATION_SERVICE_URL)
            .orEmpty()

    companion object {
        private const val TIMEOUT_MILLIS = 50_000
        private const val HTTP_OK = 200
    }
}
