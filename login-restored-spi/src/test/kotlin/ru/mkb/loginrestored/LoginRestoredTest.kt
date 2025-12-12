package ru.mkb.loginrestored

import io.mockk.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.keycloak.authentication.AuthenticationFlowContext
import org.keycloak.models.UserModel
import ru.mkb.loginrestored.authenticator.LoginRestoredAuthenticator
import ru.mkb.loginrestored.constant.LoginRestoredConstants
import ru.mkb.loginrestored.dto.EmailDetails
import ru.mkb.loginrestored.exception.EmailServiceException
import ru.mkb.loginrestored.service.SendEmailService

class SendEmailServiceTest {

    @Test
    fun `should throw exception when URL is not configured`() {
        val service = SendEmailService()
        val context = mockk<AuthenticationFlowContext> {
            every { authenticatorConfig } returns null
            every { user } returns mockk<UserModel> { every { id } returns "user-123" }
        }

        val emailDetails = EmailDetails(
            subject = "Test",
            body = "<html></html>",
            from = "test@example.com",
            to = "user@example.com",
            siebelId = "siebel-123"
        )

        assertThrows(IllegalStateException::class.java) {
            service.send(emailDetails, context)
        }
    }
}

class LoginRestoredAuthenticatorTest {

    @Test
    fun `should generate login table correctly`() {
        val logins = listOf("user1", "user2", "user3")

        val result = LoginRestoredAuthenticator.generateLoginTable(logins)

        assertTrue(result.contains("user1"))
        assertTrue(result.contains("user2"))
        assertTrue(result.contains("user3"))
        assertTrue(result.contains("<tr>"))
        assertTrue(result.contains("<td"))
    }

    @Test
    fun `should parse logins string correctly`() {
        assertEquals(listOf("user1", "user2", "user3"), LoginRestoredAuthenticator.parseLogins("user1,user2,user3"))
        assertEquals(listOf("user1", "user2"), LoginRestoredAuthenticator.parseLogins("user1, user2"))
        assertEquals(emptyList<String>(), LoginRestoredAuthenticator.parseLogins(null))
        assertEquals(emptyList<String>(), LoginRestoredAuthenticator.parseLogins(""))
    }

    @Test
    fun `requiresUser should return false`() {
        val authenticator = LoginRestoredAuthenticator()
        assertFalse(authenticator.requiresUser())
    }

    @Test
    fun `configuredFor should return false`() {
        val authenticator = LoginRestoredAuthenticator()
        assertFalse(authenticator.configuredFor(mockk(), mockk(), mockk()))
    }
}

class LoginRestoredFactoryTest {

    @Test
    fun `should create authenticator with correct configuration`() {
        val factory = LoginRestoredFactory()

        assertEquals("login-restored", factory.id)
        assertTrue(factory.isConfigurable)
        assertTrue(factory.create(mockk()) is LoginRestoredAuthenticator)
        assertEquals(5, factory.configProperties.size)

        val propNames = factory.configProperties.map { it.name }
        assertTrue(propNames.contains(LoginRestoredConstants.DEV_MODE))
        assertTrue(propNames.contains(LoginRestoredConstants.REGISTRATION_SERVICE_URL))
        assertTrue(propNames.contains(LoginRestoredConstants.EMAIL_FROM))
        assertTrue(propNames.contains(LoginRestoredConstants.SUBJECT))
        assertTrue(propNames.contains(LoginRestoredConstants.BUTTON_LINK))
    }
}

class EmailDetailsTest {

    @Test
    fun `should create email details with default values`() {
        val details = EmailDetails(
            subject = "Test Subject",
            body = "<html>Body</html>",
            from = "sender@example.com",
            to = "recipient@example.com",
            siebelId = "siebel-123"
        )

        assertEquals("Test Subject", details.subject)
        assertEquals("<html>Body</html>", details.body)
        assertEquals("sender@example.com", details.from)
        assertEquals("recipient@example.com", details.to)
        assertNull(details.cc)
        assertNull(details.bcc)
        assertTrue(details.isHtml)
        assertEquals(0, details.clientCode)
        assertEquals("siebel-123", details.siebelId)
    }
}

class EmailServiceExceptionTest {

    @Test
    fun `should create exception with all fields`() {
        val exception = EmailServiceException(
            statusCode = 500,
            url = "http://example.com/api",
            userId = "user-123",
            responseBody = "Internal Server Error"
        )

        assertEquals(500, exception.statusCode)
        assertEquals("http://example.com/api", exception.url)
        assertEquals("user-123", exception.userId)
        assertEquals("Internal Server Error", exception.responseBody)
        assertTrue(exception.message!!.contains("500"))
        assertTrue(exception.message!!.contains("user-123"))
    }
}
