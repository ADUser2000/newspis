package ru.mkb.authenticator

import org.keycloak.Config
import org.keycloak.authentication.Authenticator
import org.keycloak.authentication.AuthenticatorFactory
import org.keycloak.models.AuthenticationExecutionModel
import org.keycloak.models.KeycloakSession
import org.keycloak.models.KeycloakSessionFactory
import org.keycloak.models.credential.PasswordCredentialModel
import org.keycloak.provider.ProviderConfigProperty

class ResetLoginFactory : AuthenticatorFactory {

    override fun create(session: KeycloakSession): Authenticator = ResetLoginAuthenticator()

    override fun getId(): String = PROVIDER_ID

    override fun getDisplayType(): String = SPI_NAME

    override fun getHelpText(): String = SPI_NAME

    override fun getReferenceCategory(): String = PasswordCredentialModel.TYPE

    override fun isConfigurable(): Boolean = false

    override fun isUserSetupAllowed(): Boolean = false

    override fun getRequirementChoices(): Array<AuthenticationExecutionModel.Requirement> =
        arrayOf(AuthenticationExecutionModel.Requirement.REQUIRED)

    override fun getConfigProperties(): List<ProviderConfigProperty> = emptyList()

    override fun init(config: Config.Scope) {}

    override fun postInit(factory: KeycloakSessionFactory) {}

    override fun close() {}

    companion object {
        const val PROVIDER_ID = "reset-login"
        private const val SPI_NAME = "SPI: reset login"
    }
}