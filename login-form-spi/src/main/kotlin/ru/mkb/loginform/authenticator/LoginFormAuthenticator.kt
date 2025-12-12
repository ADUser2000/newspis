package ru.mkb.loginform.authenticator

import jakarta.ws.rs.core.MultivaluedMap
import jakarta.ws.rs.core.Response
import org.keycloak.authentication.AuthenticationFlowContext
import org.keycloak.authentication.AuthenticationFlowError
import org.keycloak.authentication.Authenticator
import org.keycloak.common.util.Time
import org.keycloak.credential.CredentialInput
import org.keycloak.events.Details
import org.keycloak.events.Errors
import org.keycloak.events.EventType
import org.keycloak.models.KeycloakSession
import org.keycloak.models.RealmModel
import org.keycloak.models.UserCredentialModel
import org.keycloak.models.UserModel
import org.keycloak.models.utils.KeycloakModelUtils
import org.keycloak.services.managers.BruteForceProtector
import ru.mkb.loginform.constant.LoginFormConstants
import java.util.logging.Logger

class LoginFormAuthenticator : Authenticator {

    private val logger = Logger.getLogger(LoginFormAuthenticator::class.java.name)

    override fun authenticate(context: AuthenticationFlowContext) {
        val twoFactorType = context.authenticationSession.getClientNote(CLIENT_NOTE_TWO_FACTOR_TYPE)

        if (twoFactorType != null) {
            context.success()
            return
        }

        showLoginForm(context, null)
    }

    override fun action(context: AuthenticationFlowContext) {
        val formData = context.httpRequest.decodedFormParameters

        when {
            formData.containsKey(FORM_PARAM_RECOVERY) -> handleRecovery(context)
            formData.containsKey(FORM_PARAM_AUTH_BY_CERTIFICATE) -> handleAuthByCertificate(context)
            else -> handleLogin(context, formData)
        }
    }

    private fun handleRecovery(context: AuthenticationFlowContext) {
        context.authenticationSession.setClientNote(CLIENT_NOTE_TWO_FACTOR_TYPE, TWO_FACTOR_TYPE_RECOVERY)
        context.resetFlow()
    }

    private fun handleAuthByCertificate(context: AuthenticationFlowContext) {
        context.authenticationSession.setClientNote(CLIENT_NOTE_TWO_FACTOR_TYPE, TWO_FACTOR_TYPE_CERTIFICATE)
        context.resetFlow()
    }

    private fun handleLogin(context: AuthenticationFlowContext, formData: MultivaluedMap<String, String>) {
        val username = formData.getFirst(FORM_PARAM_USERNAME)?.trim()?.lowercase().orEmpty()
        val password = formData.getFirst(FORM_PARAM_PASSWORD).orEmpty()

        if (username.isEmpty() || password.isEmpty()) {
            showLoginFormWithError(context, ERROR_INVALID_CREDENTIALS, username)
            return
        }

        val user = findUser(context, username)

        if (user == null) {
            logInvalidUser(context, username)
            showLoginFormWithError(context, ERROR_INVALID_CREDENTIALS, username)
            return
        }

        if (!user.isEnabled) {
            logDisabledUser(context, user)
            showLoginFormWithError(context, ERROR_ACCOUNT_DISABLED, username)
            return
        }

        if (isTemporarilyDisabled(context, user)) {
            showTemporarilyDisabledError(context, user)
            return
        }

        if (!validatePassword(context, user, password)) {
            logInvalidPassword(context, user)
            handleInvalidPassword(context, user, username)
            return
        }

        context.setUser(user)
        context.authenticationSession.setAuthNote(AUTH_NOTE_PASSWORD, password)
        context.success()
    }

    private fun findUser(context: AuthenticationFlowContext, username: String): UserModel? =
        KeycloakModelUtils.findUserByNameOrEmail(context.session, context.realm, username)

    private fun validatePassword(context: AuthenticationFlowContext, user: UserModel, password: String): Boolean {
        val credentialInput: CredentialInput = UserCredentialModel.password(password)
        return user.credentialManager().isValid(credentialInput)
    }

    private fun isTemporarilyDisabled(context: AuthenticationFlowContext, user: UserModel): Boolean {
        val bruteForceProtector = context.session.getProvider(BruteForceProtector::class.java)
        return bruteForceProtector.isTemporarilyDisabled(context.session, context.realm, user)
    }

    private fun handleInvalidPassword(context: AuthenticationFlowContext, user: UserModel, username: String) {
        val bruteForceProtector = context.session.getProvider(BruteForceProtector::class.java)
        bruteForceProtector.failedLogin(context.realm, user, context.connection)

        if (isTemporarilyDisabled(context, user)) {
            showTemporarilyDisabledError(context, user)
        } else {
            showLoginFormWithError(context, ERROR_INVALID_CREDENTIALS, username)
        }
    }

    private fun showLoginForm(context: AuthenticationFlowContext, username: String?) {
        val authByCertEnabled = getConfigBoolean(context, LoginFormConstants.ENABLED_AUTH_BY_CERTIFICATE_BUTTON)
        val recoveryEnabled = getConfigBoolean(context, LoginFormConstants.ENABLED_RECOVERY_BUTTON)

        val form = context.form()
            .setAttribute(FORM_ATTR_AUTH_BY_CERT_BUTTON, authByCertEnabled)
            .setAttribute(FORM_ATTR_RECOVERY_BUTTON, recoveryEnabled)

        if (!username.isNullOrEmpty()) {
            form.setAttribute(FORM_ATTR_USERNAME, username)
        }

        context.challenge(form.createForm(LOGIN_FORM_PAGE))
    }

    private fun showLoginFormWithError(context: AuthenticationFlowContext, error: String, username: String?) {
        val authByCertEnabled = getConfigBoolean(context, LoginFormConstants.ENABLED_AUTH_BY_CERTIFICATE_BUTTON)
        val recoveryEnabled = getConfigBoolean(context, LoginFormConstants.ENABLED_RECOVERY_BUTTON)

        val form = context.form()
            .setError(error)
            .setAttribute(FORM_ATTR_AUTH_BY_CERT_BUTTON, authByCertEnabled)
            .setAttribute(FORM_ATTR_RECOVERY_BUTTON, recoveryEnabled)

        if (!username.isNullOrEmpty()) {
            form.setAttribute(FORM_ATTR_USERNAME, username)
        }

        context.failureChallenge(
            AuthenticationFlowError.INVALID_CREDENTIALS,
            form.createForm(LOGIN_FORM_PAGE)
        )
    }

    private fun showTemporarilyDisabledError(context: AuthenticationFlowContext, user: UserModel) {
        val blockSeconds = calculateTemporaryBlockSeconds(context, user.id)

        context.resetFlow()
        context.failureChallenge(
            AuthenticationFlowError.USER_TEMPORARILY_DISABLED,
            context.form()
                .setError(ERROR_TEMPORARILY_DISABLED)
                .setAttribute(FORM_ATTR_BLOCK_SECONDS, blockSeconds)
                .createErrorPage(Response.Status.BAD_REQUEST)
        )
        context.clearUser()
    }

    private fun calculateTemporaryBlockSeconds(context: AuthenticationFlowContext, userId: String): Long {
        val failure = context.session.loginFailures().getUserLoginFailure(context.realm, userId)
            ?: return 0L

        val currentTimeSeconds = Time.currentTimeMillis() / 1000
        return maxOf(failure.failedLoginNotBefore - currentTimeSeconds, 0L)
    }

    private fun logInvalidUser(context: AuthenticationFlowContext, username: String) {
        logger.warning("Invalid user attempt: $username")
        context.newEvent().apply {
            event(EventType.LOGIN_ERROR)
            error(Errors.USER_NOT_FOUND)
            detail(Details.USERNAME, username)
        }
    }

    private fun logDisabledUser(context: AuthenticationFlowContext, user: UserModel) {
        logger.warning("Disabled user login attempt: ${user.username}")
        context.newEvent().apply {
            event(EventType.LOGIN_ERROR)
            user(user.id)
            error(Errors.USER_DISABLED)
        }
    }

    private fun logInvalidPassword(context: AuthenticationFlowContext, user: UserModel) {
        logger.warning("Invalid password for user: ${user.username}")
        context.newEvent().apply {
            event(EventType.LOGIN_ERROR)
            user(user.id)
            error(Errors.INVALID_USER_CREDENTIALS)
        }
    }

    private fun getConfigBoolean(context: AuthenticationFlowContext, key: String): Boolean =
        context.authenticatorConfig
            ?.config
            ?.get(key)
            ?.toBooleanStrictOrNull() ?: false

    override fun requiresUser(): Boolean = false

    override fun configuredFor(session: KeycloakSession, realm: RealmModel, user: UserModel): Boolean = true

    override fun setRequiredActions(session: KeycloakSession, realm: RealmModel, user: UserModel) {}

    override fun close() {}

    companion object {
        private const val LOGIN_FORM_PAGE = "login.ftl"

        private const val FORM_PARAM_USERNAME = "username"
        private const val FORM_PARAM_PASSWORD = "password"
        private const val FORM_PARAM_RECOVERY = "recovery"
        private const val FORM_PARAM_AUTH_BY_CERTIFICATE = "authByCertificate"

        private const val FORM_ATTR_USERNAME = "username"
        private const val FORM_ATTR_AUTH_BY_CERT_BUTTON = "authByCertificateButton"
        private const val FORM_ATTR_RECOVERY_BUTTON = "recoveryButton"
        private const val FORM_ATTR_BLOCK_SECONDS = "temporarilyBlockSecond"

        private const val CLIENT_NOTE_TWO_FACTOR_TYPE = "two_factor_type"
        private const val TWO_FACTOR_TYPE_RECOVERY = "recovery"
        private const val TWO_FACTOR_TYPE_CERTIFICATE = "certificate"

        private const val AUTH_NOTE_PASSWORD = "password"

        private const val ERROR_INVALID_CREDENTIALS = "invalidCredentials"
        private const val ERROR_ACCOUNT_DISABLED = "accountDisabled"
        private const val ERROR_TEMPORARILY_DISABLED = "temporarilyDisabled"
    }
}