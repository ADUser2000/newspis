package ru.mkb.loginrestored.authenticator

import jakarta.ws.rs.core.MultivaluedMap
import org.keycloak.authentication.AuthenticationFlowContext
import org.keycloak.authentication.Authenticator
import org.keycloak.events.EventType
import org.keycloak.models.KeycloakSession
import org.keycloak.models.RealmModel
import org.keycloak.models.UserModel
import ru.mkb.loginrestored.constant.LoginRestoredConstants
import ru.mkb.loginrestored.dto.EmailDetails
import ru.mkb.loginrestored.service.SendEmailService
import java.util.logging.Logger

class LoginRestoredAuthenticator(
    private val sendEmailService: SendEmailService = SendEmailService()
) : Authenticator {

    private val logger = Logger.getLogger(LoginRestoredAuthenticator::class.java.name)

    override fun authenticate(context: AuthenticationFlowContext) {
        val buttonLink = getConfigValue(context, LoginRestoredConstants.BUTTON_LINK)
        val logins = context.authenticationSession?.getAuthNote(AUTH_NOTE_LOGINS).orEmpty()

        val loginTable = generateLoginTable(parseLogins(logins))
        val htmlTemplate = loadEmailTemplate()
            .replace(PLACEHOLDER_LOGIN, loginTable)
            .replace(PLACEHOLDER_BUTTON_LINK, buttonLink)

        if (isNotDevMode(context)) {
            val emailTo = context.authenticationSession?.getAuthNote(AUTH_NOTE_EMAIL_TO).orEmpty()
            val emailDetails = createEmailDetails(context, htmlTemplate, emailTo)
            sendEmailService.send(emailDetails, context)
        }

        logEvent(context, EventType.RESET_PASSWORD, EVENT_DETAIL_LOGIN_RECOVERY)

        context.challenge(context.form().createForm(RESET_CREDENTIALS_PAGE))
    }

    override fun action(context: AuthenticationFlowContext) {
        val formParams: MultivaluedMap<String, String> = context.httpRequest.decodedFormParameters

        when {
            formParams.containsKey(FORM_PARAM_BACK_BUTTON) -> context.resetFlow()
            formParams.containsKey(FORM_PARAM_RESET_FLOW) -> context.resetFlow()
            else -> context.fork()
        }
    }

    private fun createEmailDetails(
        context: AuthenticationFlowContext,
        htmlTemplate: String,
        emailTo: String
    ): EmailDetails {
        val user = context.user
            ?: throw IllegalStateException("User is required for email details")

        return EmailDetails(
            subject = getConfigValue(context, LoginRestoredConstants.SUBJECT),
            body = htmlTemplate,
            from = getConfigValue(context, LoginRestoredConstants.EMAIL_FROM),
            to = emailTo,
            siebelId = getRootSiebelId(user)
        )
    }

    private fun loadEmailTemplate(): String {
        val inputStream = javaClass.classLoader.getResourceAsStream(TEMPLATES_EMAIL_HTML)
            ?: throw IllegalStateException("Email template not found: $TEMPLATES_EMAIL_HTML")

        return inputStream.bufferedReader().use { it.readText() }
    }

    private fun getRootSiebelId(user: UserModel): String =
        user.attributes[ATTR_ROOT_SIEBEL_ID]
            ?.firstOrNull()
            ?: throw IllegalStateException("rootSiebelId not found for user: ${user.id}")

    private fun logEvent(
        context: AuthenticationFlowContext,
        eventType: EventType,
        details: String
    ) {
        context.newEvent().apply {
            event(eventType)
            user(context.user?.id)
            session(context.authenticationSession?.parentSession?.id)
            detail(details, RESULT_SUCCESS)
            success()
        }
    }

    private fun isNotDevMode(context: AuthenticationFlowContext): Boolean {
        val devMode = getConfigValue(context, LoginRestoredConstants.DEV_MODE)
            .toBooleanStrictOrNull() ?: false
        return !devMode
    }

    private fun getConfigValue(context: AuthenticationFlowContext, key: String): String =
        context.authenticatorConfig
            ?.config
            ?.get(key)
            .orEmpty()

    override fun requiresUser(): Boolean = false

    override fun configuredFor(session: KeycloakSession, realm: RealmModel, user: UserModel): Boolean = false

    override fun setRequiredActions(session: KeycloakSession, realm: RealmModel, user: UserModel) {}

    override fun close() {}

    companion object {
        private const val RESET_CREDENTIALS_PAGE = "login-restored.ftl"
        private const val TEMPLATES_EMAIL_HTML = "templates/email.html"

        private const val PLACEHOLDER_LOGIN = "%login%"
        private const val PLACEHOLDER_BUTTON_LINK = "%redirect_url%"

        private const val LOGIN_ROW_TEMPLATE = 
            """<tr>
<td style="padding:0pt 0.0pt 08.0pt 0.0pt; font-size: 14pt">%s</td>
</tr>"""

        private const val AUTH_NOTE_LOGINS = "LOGINS"
        private const val AUTH_NOTE_EMAIL_TO = "emailTo"

        private const val ATTR_ROOT_SIEBEL_ID = "rootSiebelId"

        private const val FORM_PARAM_BACK_BUTTON = "backButton"
        private const val FORM_PARAM_RESET_FLOW = "resetFlow"

        private const val EVENT_DETAIL_LOGIN_RECOVERY = "login_recovery"
        private const val RESULT_SUCCESS = "success"

        fun generateLoginTable(logins: List<String>): String =
            logins.joinToString(separator = "") { login ->
                LOGIN_ROW_TEMPLATE.format(login)
            }

        fun parseLogins(loginsString: String?): List<String> =
            loginsString
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?: emptyList()
    }
}
