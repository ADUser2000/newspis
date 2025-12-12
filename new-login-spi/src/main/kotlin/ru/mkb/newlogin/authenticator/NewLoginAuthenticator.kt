package ru.mkb.newlogin.authenticator

import jakarta.ws.rs.core.Response
import org.keycloak.authentication.AuthenticationFlowContext
import org.keycloak.authentication.AuthenticationFlowError
import org.keycloak.authentication.Authenticator
import org.keycloak.models.KeycloakSession
import org.keycloak.models.RealmModel
import org.keycloak.models.UserModel
import ru.mkb.newlogin.dto.PersonDTO
import ru.mkb.newlogin.service.LoginGenerator
import ru.mkb.newlogin.service.UserDataService
import java.util.logging.Logger

class NewLoginAuthenticator(
    private val userDataService: UserDataService = UserDataService(),
    private val loginGenerator: LoginGenerator = LoginGenerator()
) : Authenticator {

    private val logger = Logger.getLogger(NewLoginAuthenticator::class.java.name)

    override fun authenticate(context: AuthenticationFlowContext) {
        val lastNameTranslit = getLastNameTranslit(context)

        if (lastNameTranslit == null) {
            showErrorPage(context)
            return
        }

        val initialLogin = loginGenerator.generateOne(lastNameTranslit) { login ->
            isLoginAvailable(context, login)
        }

        setLoginFormAttributes(context, initialLogin, lastNameTranslit)
        context.challenge(context.form().createForm(NEW_LOGIN_PAGE))
    }

    override fun action(context: AuthenticationFlowContext) {
        val formData = context.httpRequest.decodedFormParameters
        val login = formData.getFirst(FORM_PARAM_LOGIN)
            ?.trim()
            ?.lowercase()
            .orEmpty()

        if (login.isNotEmpty() && isLoginAvailable(context, login)) {
            handleValidLogin(context, login)
        } else {
            handleInvalidLogin(context, login)
        }
    }

    private fun handleValidLogin(context: AuthenticationFlowContext, login: String) {
        context.authenticationSession.setAuthNote(AUTH_NOTE_LOGIN, login)

        val hasMagicLinkToken = context.user
            ?.attributes
            ?.get(ATTR_MAGIC_LINK_TOKEN)
            ?.firstOrNull() != null

        if (hasMagicLinkToken) {
            context.success()
        } else {
            context.resetFlow()
        }
    }

    private fun handleInvalidLogin(context: AuthenticationFlowContext, login: String) {
        val lastNameTranslit = getLastNameTranslit(context)

        if (lastNameTranslit == null) {
            showErrorPage(context)
            return
        }

        setLoginFormAttributes(context, login, lastNameTranslit)
        context.forceChallenge(
            context.form()
                .setError(ERROR_NOT_AVAILABLE_LOGIN)
                .createForm(NEW_LOGIN_PAGE)
        )
    }

    private fun getLastNameTranslit(context: AuthenticationFlowContext): String? {
        val userId = context.user?.id ?: return null
        val person = PersonDTO.Request.Person(personKeycloakId = userId)

        return userDataService.requestUserData(person, context)
            ?.result
            ?.person
            ?.lastNameTranslit
    }

    private fun setLoginFormAttributes(
        context: AuthenticationFlowContext,
        currentLogin: String,
        lastNameTranslit: String
    ) {
        val loginOptions = loginGenerator.generateUnique(lastNameTranslit) { login ->
            isLoginAvailable(context, login)
        }

        context.form().apply {
            setAttribute(ATTR_OLD_LOGIN, currentLogin)
            setAttribute(ATTR_LOGIN_OPTIONS, loginOptions)
        }
    }

    private fun isLoginAvailable(context: AuthenticationFlowContext, login: String): Boolean =
        context.session.users()
            .getUserByUsername(context.realm, login) == null

    private fun showErrorPage(context: AuthenticationFlowContext) {
        context.resetFlow()
        context.failureChallenge(
            AuthenticationFlowError.INTERNAL_ERROR,
            context.form()
                .setError(ERROR_INTERNAL)
                .createErrorPage(Response.Status.BAD_REQUEST)
        )
        context.clearUser()
    }

    override fun requiresUser(): Boolean = false

    override fun configuredFor(session: KeycloakSession, realm: RealmModel, user: UserModel): Boolean = false

    override fun setRequiredActions(session: KeycloakSession, realm: RealmModel, user: UserModel) {}

    override fun close() {}

    companion object {
        private const val NEW_LOGIN_PAGE = "new-login.ftl"
        private const val FORM_PARAM_LOGIN = "login"
        private const val ATTR_OLD_LOGIN = "oldLogin"
        private const val ATTR_LOGIN_OPTIONS = "loginOptions"
        private const val AUTH_NOTE_LOGIN = "login"
        private const val ATTR_MAGIC_LINK_TOKEN = "magic_link_token"
        private const val ERROR_NOT_AVAILABLE_LOGIN = "notAvailableLogin"
        private const val ERROR_INTERNAL = "internalError"
    }
}
