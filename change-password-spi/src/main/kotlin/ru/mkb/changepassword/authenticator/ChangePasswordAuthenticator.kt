package ru.mkb.changepassword.authenticator

import jakarta.ws.rs.core.Response
import org.keycloak.authentication.AuthenticationFlowContext
import org.keycloak.authentication.AuthenticationFlowError
import org.keycloak.authentication.Authenticator
import org.keycloak.credential.CredentialProvider
import org.keycloak.credential.PasswordCredentialProvider
import org.keycloak.credential.PasswordCredentialProviderFactory
import org.keycloak.events.EventType
import org.keycloak.models.KeycloakSession
import org.keycloak.models.RealmModel
import org.keycloak.models.UserCredentialModel
import org.keycloak.models.UserModel
import ru.mkb.changepassword.constant.ChangePasswordConstants
import ru.mkb.changepassword.dto.RegistrationDTO
import ru.mkb.changepassword.service.RegistrationService
import ru.mkb.changepassword.validator.PasswordValidator
import java.util.logging.Logger

class ChangePasswordAuthenticator(
    private val passwordValidator: PasswordValidator = PasswordValidator(),
    private val registrationService: RegistrationService = RegistrationService()
) : Authenticator {

    private val logger = Logger.getLogger(ChangePasswordAuthenticator::class.java.name)

    override fun authenticate(context: AuthenticationFlowContext) {
        val password = context.authenticationSession.getAuthNote(AUTH_NOTE_PASSWORD)

        val validationError = passwordValidator.validatePassword(password)
        if (validationError != null) {
            handleValidationError(context, validationError)
            return
        }

        updatePassword(context, password!!)
        logEvent(context, EventType.RESET_PASSWORD, RESET_PASSWORD, RESULT_SUCCESS)

        if (isNewUserWithTwoFactor(context)) {
            handleNewUser(context)
        }

        context.user.removeAttribute(ATTR_MAGIC_LINK_TOKEN)
        
        context.success()
    }

    private fun handleValidationError(context: AuthenticationFlowContext, errorMessage: String) {
        logEvent(context, EventType.RESET_PASSWORD_ERROR, errorMessage, RESULT_FAILURE)
        
        val response = context.form()
            .setError(errorMessage)
            .createErrorPage(Response.Status.BAD_REQUEST)
        
        context.failureChallenge(AuthenticationFlowError.INVALID_CREDENTIALS, response)
    }

    private fun updatePassword(context: AuthenticationFlowContext, password: String) {
        val passwordProvider = context.session
            .getProvider(CredentialProvider::class.java, PasswordCredentialProviderFactory.PROVIDER_ID)
            as PasswordCredentialProvider

        passwordProvider.updateCredential(
            context.realm,
            context.user,
            UserCredentialModel.password(password)
        )
    }

    private fun handleNewUser(context: AuthenticationFlowContext) {
        val login = context.authenticationSession.getAuthNote(AUTH_NOTE_LOGIN)
            ?: throw IllegalStateException("New user login wasn't set in auth session")

        context.user.username = login

        if (isDevModeDisabled(context)) {
            val demandId = getDemandId(context.user)
            val registrationDTO = RegistrationDTO(
                login = login,
                personSsoId = context.user.id,
                demandId = demandId
            )
            registrationService.sendLogin(registrationDTO, context)
        }
    }

    private fun isNewUserWithTwoFactor(context: AuthenticationFlowContext): Boolean =
        context.authenticationSession
            ?.getClientNote(CLIENT_NOTE_TWO_FACTOR_TYPE) == TWO_FACTOR_NEW_USER

    private fun isDevModeDisabled(context: AuthenticationFlowContext): Boolean {
        val devMode = context.authenticatorConfig
            ?.config
            ?.get(ChangePasswordConstants.DEV_MODE)
            ?.toBooleanStrictOrNull()
            ?: false
        return !devMode
    }

    private fun getDemandId(user: UserModel): String =
        user.attributes[ATTR_DEMAND_ID]
            ?.firstOrNull()
            ?: throw IllegalStateException("DemandId not found for user: ${user.id}")

    private fun logEvent(
        context: AuthenticationFlowContext,
        eventType: EventType,
        details: String,
        result: String
    ) {
        context.newEvent().apply {
            event(eventType)
            user(context.user?.id)
            session(context.authenticationSession.parentSession.id)
            detail(details, result)
            success()
        }
    }

    override fun action(context: AuthenticationFlowContext) {}

    override fun requiresUser(): Boolean = false

    override fun configuredFor(session: KeycloakSession, realm: RealmModel, user: UserModel): Boolean = false

    override fun setRequiredActions(session: KeycloakSession, realm: RealmModel, user: UserModel) {}

    override fun close() {}

    companion object {
        private const val AUTH_NOTE_PASSWORD = "password"
        private const val AUTH_NOTE_LOGIN = "login"
        private const val CLIENT_NOTE_TWO_FACTOR_TYPE = "two_factor_type"
        private const val TWO_FACTOR_NEW_USER = "new_user"
        private const val ATTR_MAGIC_LINK_TOKEN = "magic_link_token"
        private const val ATTR_DEMAND_ID = "demandId"
        private const val RESET_PASSWORD = "reset-password"
        private const val RESULT_SUCCESS = "success"
        private const val RESULT_FAILURE = "failure"
    }
}
