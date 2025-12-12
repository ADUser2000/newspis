package ru.mkb.changepassword

import io.mockk.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.keycloak.authentication.AuthenticationFlowContext
import org.keycloak.credential.CredentialProvider
import org.keycloak.credential.PasswordCredentialProvider
import org.keycloak.credential.PasswordCredentialProviderFactory
import org.keycloak.events.EventBuilder
import org.keycloak.models.UserModel
import org.keycloak.sessions.AuthenticationSessionModel
import org.keycloak.sessions.RootAuthenticationSessionModel
import ru.mkb.changepassword.authenticator.ChangePasswordAuthenticator
import ru.mkb.changepassword.dto.RegistrationDTO
import ru.mkb.changepassword.service.RegistrationException
import ru.mkb.changepassword.service.RegistrationService
import ru.mkb.changepassword.validator.PasswordValidator

class PasswordValidatorTest {

    @Test
    fun `should validate password correctly`() {
        val validator = PasswordValidator()

        assertNull(validator.validatePassword("ValidPass1!"))

        assertNotNull(validator.validatePassword(null))
        assertNotNull(validator.validatePassword(""))
        assertNotNull(validator.validatePassword("short1!"))
        assertNotNull(validator.validatePassword("NoDigits!"))
        assertNotNull(validator.validatePassword("NOLOWER1!"))
        assertNotNull(validator.validatePassword("noupper1!"))
        assertNotNull(validator.validatePassword("NoSpecial1"))
    }
}

class RegistrationServiceTest {

    @Test
    fun `should throw exception when URL is not configured`() {
        val service = RegistrationService()
        val context = mockk<AuthenticationFlowContext> {
            every { authenticatorConfig } returns null
            every { user } returns mockk<UserModel> { every { id } returns "user-123" }
        }

        assertThrows(RegistrationException::class.java) {
            service.sendLogin(RegistrationDTO("login", "personId", "demandId"), context)
        }
    }
}

class ChangePasswordAuthenticatorTest {

    @Test
    fun `should update password for valid input`() {
        val passwordProvider = mockk<PasswordCredentialProvider> {
            every { updateCredential(any(), any(), any()) } returns true
        }

        val context = mockk<AuthenticationFlowContext> {
            every { authenticationSession } returns mockk<AuthenticationSessionModel> {
                every { getAuthNote("password") } returns "ValidPass1!"
                every { getClientNote("two_factor_type") } returns null
                every { parentSession } returns mockk<RootAuthenticationSessionModel> { every { id } returns "sid" }
            }
            every { user } returns mockk<UserModel> {
                every { id } returns "user-123"
                every { removeAttribute(any()) } just Runs
            }
            every { realm } returns mockk()
            every { session } returns mockk {
                every { getProvider(CredentialProvider::class.java, PasswordCredentialProviderFactory.PROVIDER_ID) } returns passwordProvider
            }
            every { newEvent() } returns mockk<EventBuilder>(relaxed = true)
            every { success() } just Runs
        }

        ChangePasswordAuthenticator().authenticate(context)

        verify { passwordProvider.updateCredential(any(), any(), any()) }
        verify { context.success() }
    }
}

class ChangePasswordFactoryTest {

    @Test
    fun `should create authenticator with correct configuration`() {
        val factory = ChangePasswordFactory()

        assertEquals("change-password", factory.id)
        assertTrue(factory.isConfigurable)
        assertTrue(factory.create(mockk()) is ChangePasswordAuthenticator)
        assertEquals(2, factory.configProperties.size)
    }
}

class RegistrationDTOTest {

    @Test
    fun `should create DTO with correct values`() {
        val dto = RegistrationDTO(
            login = "testuser",
            personSsoId = "person-123",
            demandId = "demand-456"
        )

        assertEquals("testuser", dto.login)
        assertEquals("person-123", dto.personSsoId)
        assertEquals("demand-456", dto.demandId)
    }
}