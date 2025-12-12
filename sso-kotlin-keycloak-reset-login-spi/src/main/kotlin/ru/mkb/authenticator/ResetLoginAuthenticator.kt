package ru.mkb.authenticator

import jakarta.ws.rs.core.Response
import org.keycloak.authentication.AuthenticationFlowContext
import org.keycloak.authentication.AuthenticationFlowError
import org.keycloak.authentication.Authenticator
import org.keycloak.events.Details
import org.keycloak.events.Errors
import org.keycloak.models.KeycloakSession
import org.keycloak.models.RealmModel
import org.keycloak.models.UserModel
import org.keycloak.models.utils.FormMessage
import org.keycloak.services.messages.Messages
import org.keycloak.services.validation.Validation
import java.util.logging.Logger

class ResetLoginAuthenticator : Authenticator {

    private val logger = Logger.getLogger(ResetLoginAuthenticator::class.java.name)

    override fun authenticate(context: AuthenticationFlowContext) {
        context.authenticationSession.removeAuthNote(AUTH_NOTE_RECOVERY_TYPE)
        context.challenge(context.form().createForm(RESET_CREDENTIALS_PAGE))
    }

    override fun action(context: AuthenticationFlowContext) {
        val event = context.event
        val formData = context.httpRequest.decodedFormParameters

        if (formData.containsKey(FORM_PARAM_BACK_BUTTON)) {
            context.resetFlow()
            return
        }

        val login = formData.getFirst(FORM_PARAM_LOGIN).orEmpty().trim()
        val recoveryType = formData.getFirst(FORM_PARAM_RECOVERY_TYPE).orEmpty()

        if (recoveryType.isNotBlank()) {
            context.authenticationSession.setAuthNote(AUTH_NOTE_RECOVERY_TYPE, recoveryType)
            context.success()
            return
        }

        if (login.isBlank()) {
            event.error(Errors.USERNAME_MISSING)
            val challenge = context.form()
                .addError(FormMessage(Validation.FIELD_USERNAME, Messages.MISSING_USERNAME))
                .createPasswordReset()
            context.failureChallenge(AuthenticationFlowError.INVALID_USER, challenge)
            return
        }

        val user = context.session.users().getUserByUsername(context.realm, login)

        if (user == null) {
            event.clone()
                .detail(Details.USERNAME, login)
                .error(Errors.USER_NOT_FOUND)

            context.form().setAttribute(FORM_ATTR_OLD_LOGIN, login)
            context.forceChallenge(
                context.form()
                    .setError(ERROR_USER_NOT_FOUND)
                    .createForm(RESET_CREDENTIALS_PAGE)
            )
            return
        }

        context.user = user
        context.authenticationSession.apply {
            setAuthNote(AUTH_NOTE_EVENT_RECOVERY_TYPE, RECOVERY_TYPE_PASSWORD)
            setAuthNote(AUTH_NOTE_LOGIN, login)
            setAuthNote(AUTH_NOTE_ROOT_SIEBEL_ID, user.getFirstAttribute(ATTR_ROOT_SIEBEL_ID).orEmpty())
            setAuthNote(AUTH_NOTE_ATTEMPTED_USERNAME, "")
        }
        context.success()
    }

    override fun requiresUser(): Boolean = false

    override fun configuredFor(session: KeycloakSession, realm: RealmModel, user: UserModel): Boolean = false

    override fun setRequiredActions(session: KeycloakSession, realm: RealmModel, user: UserModel) {}

    override fun close() {}

    companion object {
        private const val RESET_CREDENTIALS_PAGE = "access-recovery.ftl"
        private const val FORM_PARAM_LOGIN = "login"
        private const val FORM_PARAM_RECOVERY_TYPE = "recoveryType"
        private const val FORM_PARAM_BACK_BUTTON = "backButton"
        private const val FORM_ATTR_OLD_LOGIN = "oldLogin"
        private const val AUTH_NOTE_LOGIN = "login"
        private const val AUTH_NOTE_RECOVERY_TYPE = "recoveryType"
        private const val AUTH_NOTE_EVENT_RECOVERY_TYPE = "event_recovery_type"
        private const val AUTH_NOTE_ROOT_SIEBEL_ID = "rootSiebelId"
        private const val AUTH_NOTE_ATTEMPTED_USERNAME = "ATTEMPTED_USERNAME"
        private const val ATTR_ROOT_SIEBEL_ID = "rootSiebelId"
        private const val RECOVERY_TYPE_PASSWORD = "password_recovery"
        private const val ERROR_USER_NOT_FOUND = "User not found"
    }
}