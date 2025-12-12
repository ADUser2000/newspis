package ru.mkb.loginform

import io.mockk.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import ru.mkb.loginform.authenticator.LoginFormAuthenticator
import ru.mkb.loginform.constant.LoginFormConstants

class LoginFormAuthenticatorTest {

    @Test
    fun `requiresUser should return false`() {
        val authenticator = LoginFormAuthenticator()
        assertFalse(authenticator.requiresUser())
    }

    @Test
    fun `configuredFor should return true`() {
        val authenticator = LoginFormAuthenticator()
        assertTrue(authenticator.configuredFor(mockk(), mockk(), mockk()))
    }
}

class LoginFormFactoryTest {

    @Test
    fun `should create authenticator with correct configuration`() {
        val factory = LoginFormFactory()

        assertEquals("custom-login-form", factory.id)
        assertTrue(factory.isConfigurable)
        assertTrue(factory.create(mockk()) is LoginFormAuthenticator)
        assertEquals(2, factory.configProperties.size)

        val propNames = factory.configProperties.map { it.name }
        assertTrue(propNames.contains(LoginFormConstants.ENABLED_AUTH_BY_CERTIFICATE_BUTTON))
        assertTrue(propNames.contains(LoginFormConstants.ENABLED_RECOVERY_BUTTON))
    }

    @Test
    fun `should have correct display type`() {
        val factory = LoginFormFactory()
        assertEquals("SPI: custom login form", factory.displayType)
    }

    @Test
    fun `should not allow user setup`() {
        val factory = LoginFormFactory()
        assertFalse(factory.isUserSetupAllowed)
    }
}

class LoginFormConstantsTest {

    @Test
    fun `should have correct constant values`() {
        assertEquals("enabledAuthByCertificateButton", LoginFormConstants.ENABLED_AUTH_BY_CERTIFICATE_BUTTON)
        assertEquals("enabledRecoveryButton", LoginFormConstants.ENABLED_RECOVERY_BUTTON)
    }
}
