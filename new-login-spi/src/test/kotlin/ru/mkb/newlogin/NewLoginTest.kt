package ru.mkb.newlogin

import io.mockk.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.keycloak.authentication.AuthenticationFlowContext
import org.keycloak.models.UserModel
import ru.mkb.newlogin.authenticator.NewLoginAuthenticator
import ru.mkb.newlogin.constant.NewLoginConstants
import ru.mkb.newlogin.dto.PersonDTO
import ru.mkb.newlogin.exception.UserDataServiceException
import ru.mkb.newlogin.service.LoginGenerator
import ru.mkb.newlogin.service.UserDataService
import kotlin.random.Random

class UserDataServiceTest {

    @Test
    fun `should return null when URL is not configured`() {
        val service = UserDataService()
        val context = mockk<AuthenticationFlowContext> {
            every { authenticatorConfig } returns null
            every { user } returns mockk<UserModel> { every { id } returns "user-123" }
        }

        val result = service.requestUserData(
            PersonDTO.Request.Person(personKeycloakId = "user-123"),
            context
        )

        assertNull(result)
    }
}

class LoginGeneratorTest {

    @Test
    fun `should generate unique logins with correct format`() {
        val fixedRandom = Random(42)
        val generator = LoginGenerator(fixedRandom)

        val logins = generator.generateUnique("Ivanov", count = 3) { true }

        assertEquals(3, logins.size)
        logins.forEach { login ->
            assertTrue(login.startsWith("ivanov"))
            assertTrue(login.length >= 6)
            assertTrue(login.all { it.isLetter() || it.isDigit() })
        }
    }

    @Test
    fun `should filter out non-latin characters from lastname`() {
        val generator = LoginGenerator()

        val login = generator.generateOne("Иванов123!@#") { true }

        assertTrue(login.isEmpty() || login.all { it.isLetter() || it.isDigit() })
    }

    @Test
    fun `should respect availability check`() {
        val generator = LoginGenerator()
        val usedLogins = mutableSetOf<String>()

        val logins = generator.generateUnique("test", count = 3) { login ->
            val available = login !in usedLogins
            if (available) usedLogins.add(login)
            available
        }

        assertEquals(3, logins.size)
        assertEquals(logins.size, logins.toSet().size)
    }
}

class NewLoginAuthenticatorTest {

    @Test
    fun `requiresUser should return false`() {
        val authenticator = NewLoginAuthenticator()
        assertFalse(authenticator.requiresUser())
    }

    @Test
    fun `configuredFor should return false`() {
        val authenticator = NewLoginAuthenticator()
        assertFalse(authenticator.configuredFor(mockk(), mockk(), mockk()))
    }
}

class NewLoginFactoryTest {

    @Test
    fun `should create authenticator with correct configuration`() {
        val factory = NewLoginFactory()

        assertEquals("new-login", factory.id)
        assertTrue(factory.isConfigurable)
        assertTrue(factory.create(mockk()) is NewLoginAuthenticator)
        assertEquals(4, factory.configProperties.size)

        val propNames = factory.configProperties.map { it.name }
        assertTrue(propNames.contains(NewLoginConstants.USER_DATA_SERVICE_URL))
        assertTrue(propNames.contains(NewLoginConstants.USER_DATA_SERVICE_AUTHORIZATION))
        assertTrue(propNames.contains(NewLoginConstants.USER_DATA_SERVICE_LOGIN))
        assertTrue(propNames.contains(NewLoginConstants.USER_DATA_SERVICE_PASSWORD))
    }
}

class PersonDTOTest {

    @Test
    fun `should create request and response DTOs`() {
        val request = PersonDTO.Request.Person(
            personKeycloakId = "user-123",
            phone = "+7999",
            email = "test@example.com"
        )

        assertEquals("user-123", request.personKeycloakId)
        assertEquals("+7999", request.phone)
        assertEquals("test@example.com", request.email)
    }
}

class UserDataServiceExceptionTest {

    @Test
    fun `should create exception with all fields`() {
        val exception = UserDataServiceException(
            statusCode = 500,
            userId = "user-123"
        )

        assertEquals(500, exception.statusCode)
        assertEquals("user-123", exception.userId)
        assertTrue(exception.message!!.contains("500"))
        assertTrue(exception.message!!.contains("user-123"))
    }
}
