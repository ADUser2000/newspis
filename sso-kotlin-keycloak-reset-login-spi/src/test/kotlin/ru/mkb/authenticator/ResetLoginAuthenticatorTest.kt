package ru.mkb.authenticator

import io.mockk.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.keycloak.models.AuthenticationExecutionModel

class ResetLoginAuthenticatorTest {

    @Test
    fun `requiresUser should return false`() {
        val authenticator = ResetLoginAuthenticator()
        assertFalse(authenticator.requiresUser())
    }

    @Test
    fun `configuredFor should return false`() {
        val authenticator = ResetLoginAuthenticator()
        assertFalse(authenticator.configuredFor(mockk(), mockk(), mockk()))
    }
}

class ResetLoginFactoryTest {

    @Test
    fun `should create authenticator with correct configuration`() {
        val factory = ResetLoginFactory()

        assertEquals("reset-login", factory.id)
        assertEquals("SPI: reset login", factory.displayType)
        assertFalse(factory.isConfigurable)
        assertFalse(factory.isUserSetupAllowed)
        assertTrue(factory.create(mockk()) is ResetLoginAuthenticator)
        assertTrue(factory.configProperties.isEmpty())

        val requirements = factory.requirementChoices
        assertEquals(1, requirements.size)
        assertTrue(requirements.contains(AuthenticationExecutionModel.Requirement.REQUIRED))
    }
}