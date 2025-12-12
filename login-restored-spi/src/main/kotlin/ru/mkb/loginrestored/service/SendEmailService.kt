package ru.mkb.loginrestored.service

import jakarta.ws.rs.core.HttpHeaders
import jakarta.ws.rs.core.MediaType
import org.keycloak.authentication.AuthenticationFlowContext
import org.keycloak.broker.provider.util.SimpleHttp
import ru.mkb.loginrestored.constant.LoginRestoredConstants
import ru.mkb.loginrestored.dto.EmailDetails
import ru.mkb.loginrestored.exception.EmailServiceException
import java.util.logging.Logger

class SendEmailService {

    private val logger = Logger.getLogger(SendEmailService::class.java.name)

    fun send(emailDetails: EmailDetails, context: AuthenticationFlowContext) {
        val emailServiceUrl = getEmailServiceUrl(context)
        val userId = context.user?.id

        if (emailServiceUrl.isBlank()) {
            throw IllegalStateException("Email service URL is empty or missing")
        }

        logger.info("userId: $userId | Making request to: $emailServiceUrl")

        val simpleHttp = SimpleHttp.doPost(emailServiceUrl, context.session)
            .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON)
            .json(emailDetails)

        simpleHttp.asResponse().use { response ->
            val statusCode = response.status
            val body = response.asString()

            logger.info("userId: $userId | Response status: $statusCode")
            logger.fine("userId: $userId | Response data: $body")

            if (statusCode != HTTP_OK) {
                throw EmailServiceException(
                    statusCode = statusCode,
                    url = emailServiceUrl,
                    userId = userId,
                    responseBody = body
                )
            }
        }
    }

    private fun getEmailServiceUrl(context: AuthenticationFlowContext): String =
        context.authenticatorConfig
            ?.config
            ?.get(LoginRestoredConstants.REGISTRATION_SERVICE_URL)
            .orEmpty()

    companion object {
        private const val HTTP_OK = 200
    }
}
