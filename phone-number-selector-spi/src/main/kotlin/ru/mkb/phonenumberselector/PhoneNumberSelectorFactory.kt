package ru.mkb.phonenumberselector

import org.keycloak.Config
import org.keycloak.authentication.Authenticator
import org.keycloak.authentication.AuthenticatorFactory
import org.keycloak.models.AuthenticationExecutionModel
import org.keycloak.models.KeycloakSession
import org.keycloak.models.KeycloakSessionFactory
import org.keycloak.models.credential.PasswordCredentialModel
import org.keycloak.provider.ProviderConfigProperty
import ru.mkb.phonenumberselector.authenticator.PhoneNumberSelectorAuthenticator
import ru.mkb.phonenumberselector.constant.PhoneNumberSelectorConstants

class PhoneNumberSelectorFactory : AuthenticatorFactory {

    override fun create(session: KeycloakSession): Authenticator = PhoneNumberSelectorAuthenticator()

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
        const val PROVIDER_ID = "phone-number-selector"
        private const val SPI_NAME = "SPI: phone number selector"

        private val CONFIG_PROPERTIES = listOf(
            ProviderConfigProperty().apply {
                name = PhoneNumberSelectorConstants.ENABLED_AUTH_BY_CERTIFICATE_BUTTON
                label = "Enable auth by certificate button"
                helpText = "Show certificate authentication button (only for authenticate flow)"
                type = ProviderConfigProperty.BOOLEAN_TYPE
                defaultValue = "false"
            },
            ProviderConfigProperty().apply {
                name = PhoneNumberSelectorConstants.USER_DATA_SERVICE_URL
                label = "User data service URL"
                helpText = "URL of the user data service, e.g., http://localhost:8080/"
                type = ProviderConfigProperty.STRING_TYPE
                defaultValue = ""
            },
            ProviderConfigProperty().apply {
                name = PhoneNumberSelectorConstants.USER_DATA_SERVICE_AUTHORIZATION
                label = "Enable authorization"
                helpText = "Enable Basic authentication for the user data service"
                type = ProviderConfigProperty.BOOLEAN_TYPE
                defaultValue = "false"
            },
            ProviderConfigProperty().apply {
                name = PhoneNumberSelectorConstants.USER_DATA_SERVICE_LOGIN
                label = "Login"
                helpText = "Login for user data service Basic auth"
                type = ProviderConfigProperty.STRING_TYPE
                defaultValue = ""
            },
            ProviderConfigProperty().apply {
                name = PhoneNumberSelectorConstants.USER_DATA_SERVICE_PASSWORD
                label = "Password"
                helpText = "Password for user data service Basic auth"
                type = ProviderConfigProperty.STRING_TYPE
                defaultValue = ""
            }
        )
    }
}
