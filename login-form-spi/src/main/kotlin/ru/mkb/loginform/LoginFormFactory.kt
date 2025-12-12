package ru.mkb.loginform

import org.keycloak.Config
import org.keycloak.authentication.Authenticator
import org.keycloak.authentication.AuthenticatorFactory
import org.keycloak.models.AuthenticationExecutionModel
import org.keycloak.models.KeycloakSession
import org.keycloak.models.KeycloakSessionFactory
import org.keycloak.models.credential.PasswordCredentialModel
import org.keycloak.provider.ProviderConfigProperty
import ru.mkb.loginform.authenticator.LoginFormAuthenticator
import ru.mkb.loginform.constant.LoginFormConstants

class LoginFormFactory : AuthenticatorFactory {

    override fun create(session: KeycloakSession): Authenticator = LoginFormAuthenticator()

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
        const val PROVIDER_ID = "custom-login-form"
        private const val SPI_NAME = "SPI: custom login form"

        private val CONFIG_PROPERTIES = listOf(
            ProviderConfigProperty().apply {
                name = LoginFormConstants.ENABLED_AUTH_BY_CERTIFICATE_BUTTON
                label = "Enable auth by certificate button"
                helpText = "Show certificate authentication button on login form"
                type = ProviderConfigProperty.BOOLEAN_TYPE
                defaultValue = "false"
            },
            ProviderConfigProperty().apply {
                name = LoginFormConstants.ENABLED_RECOVERY_BUTTON
                label = "Enable recovery button"
                helpText = "Show password/login recovery button on login form"
                type = ProviderConfigProperty.BOOLEAN_TYPE
                defaultValue = "true"
            }
        )
    }
}
