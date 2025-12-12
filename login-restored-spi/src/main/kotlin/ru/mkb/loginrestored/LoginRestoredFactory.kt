package ru.mkb.loginrestored

import org.keycloak.Config
import org.keycloak.authentication.Authenticator
import org.keycloak.authentication.AuthenticatorFactory
import org.keycloak.models.AuthenticationExecutionModel
import org.keycloak.models.KeycloakSession
import org.keycloak.models.KeycloakSessionFactory
import org.keycloak.models.credential.PasswordCredentialModel
import org.keycloak.provider.ProviderConfigProperty
import ru.mkb.loginrestored.authenticator.LoginRestoredAuthenticator
import ru.mkb.loginrestored.constant.LoginRestoredConstants

class LoginRestoredFactory : AuthenticatorFactory {

    override fun create(session: KeycloakSession): Authenticator = LoginRestoredAuthenticator()

    override fun getId(): String = PROVIDER_ID

    override fun getDisplayType(): String = SPI_NAME

    override fun getHelpText(): String = SPI_NAME

    override fun getReferenceCategory(): String = PasswordCredentialModel.TYPE

    override fun isConfigurable(): Boolean = true

    override fun isUserSetupAllowed(): Boolean = false

    override fun getRequirementChoices(): Array<AuthenticationExecutionModel.Requirement> =
        arrayOf(AuthenticationExecutionModel.Requirement.REQUIRED)

    override fun getConfigProperties(): List<ProviderConfigProperty> = CONFIG_PROPERTIES

    override fun init(config: Config.Scope) {}

    override fun postInit(factory: KeycloakSessionFactory) {}

    override fun close() {}

    companion object {
        const val PROVIDER_ID = "login-restored"
        private const val SPI_NAME = "SPI: login restored"

        private val CONFIG_PROPERTIES = listOf(
            ProviderConfigProperty().apply {
                name = LoginRestoredConstants.DEV_MODE
                label = "Dev mode"
                helpText = "Disable sending email in development mode"
                type = ProviderConfigProperty.BOOLEAN_TYPE
                defaultValue = "false"
            },
            ProviderConfigProperty().apply {
                name = LoginRestoredConstants.REGISTRATION_SERVICE_URL
                label = "Email service URL"
                helpText = "URL of the email service, e.g., http://localhost:8080/"
                type = ProviderConfigProperty.STRING_TYPE
                defaultValue = ""
            },
            ProviderConfigProperty().apply {
                name = LoginRestoredConstants.EMAIL_FROM
                label = "Email from"
                helpText = "Sender email address, e.g., noreply@example.com"
                type = ProviderConfigProperty.STRING_TYPE
                defaultValue = ""
            },
            ProviderConfigProperty().apply {
                name = LoginRestoredConstants.SUBJECT
                label = "Subject"
                helpText = "Email subject line"
                type = ProviderConfigProperty.STRING_TYPE
                defaultValue = ""
            },
            ProviderConfigProperty().apply {
                name = LoginRestoredConstants.BUTTON_LINK
                label = "Button link"
                helpText = "URL for the button in the email template"
                type = ProviderConfigProperty.STRING_TYPE
                defaultValue = ""
            }
        )
    }
}
