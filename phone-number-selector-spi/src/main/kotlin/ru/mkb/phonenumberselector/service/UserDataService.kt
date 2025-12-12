package ru.mkb.phonenumberselector.service

import jakarta.ws.rs.core.HttpHeaders
import jakarta.ws.rs.core.MediaType
import org.keycloak.authentication.AuthenticationFlowContext
import org.keycloak.broker.provider.util.SimpleHttp
import ru.mkb.phonenumberselector.constant.PhoneNumberSelectorConstants
import ru.mkb.phonenumberselector.dto.PersonDTO
import ru.mkb.phonenumberselector.exception.UserDataServiceException
import java.util.Base64
import java.util.logging.Logger

class UserDataService {

    private val logger = Logger.getLogger(UserDataService::class.java.name)

    fun requestUserData(
        person: PersonDTO.Request.Person,
        context: AuthenticationFlowContext
    ): PersonDTO.Response.PersonData? {
        val userDataServiceUrl = getConfigValue(context, PhoneNumberSelectorConstants.USER_DATA_SERVICE_URL)
        val userId = context.user?.id

        if (userDataServiceUrl.isBlank()) {
            logger.warning("userId: $userId | User data service URL is not configured")
            return null
        }

        logger.info("userId: $userId | Making request to: $userDataServiceUrl")

        val simpleHttp = SimpleHttp.doPost(userDataServiceUrl, context.session)
            .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON)
            .apply {
                val authHeader = buildBasicAuthHeader(context)
                if (authHeader.isNotEmpty()) {
                    header(HttpHeaders.AUTHORIZATION, authHeader)
                }
            }
            .json(person)

        return simpleHttp.asResponse().use { response ->
            val statusCode = response.status
            logger.info("userId: $userId | Response status: $statusCode")

            when (statusCode) {
                HTTP_OK -> response.asJson(PersonDTO.Response.PersonData::class.java)
                HTTP_BAD_REQUEST -> null
                else -> throw UserDataServiceException(statusCode, userId)
            }
        }
    }

    private fun buildBasicAuthHeader(context: AuthenticationFlowContext): String {
        val isAuthEnabled = getConfigValue(context, PhoneNumberSelectorConstants.USER_DATA_SERVICE_AUTHORIZATION)
            .toBooleanStrictOrNull() ?: false

        if (!isAuthEnabled) return ""

        val login = getConfigValue(context, PhoneNumberSelectorConstants.USER_DATA_SERVICE_LOGIN)
        val password = getConfigValue(context, PhoneNumberSelectorConstants.USER_DATA_SERVICE_PASSWORD)

        val credentials = "$login:$password"
        return "Basic ${Base64.getEncoder().encodeToString(credentials.toByteArray())}"
    }

    private fun getConfigValue(context: AuthenticationFlowContext, key: String): String =
        context.authenticatorConfig
            ?.config
            ?.get(key)
            .orEmpty()

    companion object {
        private const val HTTP_OK = 200
        private const val HTTP_BAD_REQUEST = 400
    }
}
