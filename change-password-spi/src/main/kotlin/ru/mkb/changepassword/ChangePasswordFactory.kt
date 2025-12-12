package ru.mkb.changepassword

import org.keycloak.Config
import org.keycloak.authentication.Authenticator
import org.keycloak.authentication.AuthenticatorFactory
import org.keycloak.models.AuthenticationExecutionModel
import org.keycloak.models.KeycloakSession
import org.keycloak.models.KeycloakSessionFactory
import org.keycloak.models.credential.PasswordCredentialModel
import org.keycloak.provider.ProviderConfigProperty
import ru.mkb.changepassword.authenticator.ChangePasswordAuthenticator
import ru.mkb.changepassword.constant.ChangePasswordConstants

class ChangePasswordFactory : AuthenticatorFactory {

    override fun create(session: KeycloakSession): Authenticator = ChangePasswordAuthenticator()

    override fun getId(): String = PROVIDER_ID

    override fun getDisplayType(): String = "SPI: change password"

    override fun getHelpText(): String = "SPI: change password"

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
        const val PROVIDER_ID = "change-password"

        private val CONFIG_PROPERTIES = listOf(
            ProviderConfigProperty().apply {
                name = ChangePasswordConstants.REGISTRATION_SERVICE_URL
                label = "Registration service URL"
                helpText = "URL of the registration service, e.g., http://localhost:8080/"
                type = ProviderConfigProperty.STRING_TYPE
                defaultValue = ""
            },
            ProviderConfigProperty().apply {
                name = ChangePasswordConstants.DEV_MODE
                label = "Dev mode"
                helpText = "Turn off sending requests to registration service"
                type = ProviderConfigProperty.BOOLEAN_TYPE
                defaultValue = "false"
            }
        )
    }
}
