package ru.mkb.phonenumberselector

import io.mockk.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.keycloak.authentication.AuthenticationFlowContext
import org.keycloak.models.UserModel
import ru.mkb.phonenumberselector.authenticator.PhoneNumberSelectorAuthenticator
import ru.mkb.phonenumberselector.constant.PhoneNumberSelectorConstants
import ru.mkb.phonenumberselector.dto.PersonDTO
import ru.mkb.phonenumberselector.dto.PhoneDTO
import ru.mkb.phonenumberselector.exception.UserDataServiceException
import ru.mkb.phonenumberselector.service.PhoneMaskingService
import ru.mkb.phonenumberselector.service.UserDataService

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

class PhoneMaskingServiceTest {

    @Test
    fun `should mask phone numbers correctly`() {
        assertEquals("+799*****67", PhoneMaskingService.mask("+79991234567"))
        assertEquals("+7(9*****89", PhoneMaskingService.mask("+7(999)123-45-89"))
        assertEquals("12345", PhoneMaskingService.mask("12345"))
        assertEquals("123456", PhoneMaskingService.mask("123456"))
    }

    @Test
    fun `should mask PhoneDTO correctly`() {
        val original = PhoneDTO(value = "1", title = "+79991234567")
        
        val masked = PhoneMaskingService.maskPhoneDTO(original)
        
        assertEquals("1", masked.value)
        assertEquals("+799*****67", masked.title)
    }
}

class PhoneNumberSelectorAuthenticatorTest {

    @Test
    fun `requiresUser should return false`() {
        val authenticator = PhoneNumberSelectorAuthenticator()
        assertFalse(authenticator.requiresUser())
    }

    @Test
    fun `configuredFor should return false`() {
        val authenticator = PhoneNumberSelectorAuthenticator()
        assertFalse(authenticator.configuredFor(mockk(), mockk(), mockk()))
    }
}

class PhoneNumberSelectorFactoryTest {

    @Test
    fun `should create authenticator with correct configuration`() {
        val factory = PhoneNumberSelectorFactory()

        assertEquals("phone-number-selector", factory.id)
        assertTrue(factory.isConfigurable)
        assertTrue(factory.create(mockk()) is PhoneNumberSelectorAuthenticator)
        assertEquals(5, factory.configProperties.size)

        val propNames = factory.configProperties.map { it.name }
        assertTrue(propNames.contains(PhoneNumberSelectorConstants.ENABLED_AUTH_BY_CERTIFICATE_BUTTON))
        assertTrue(propNames.contains(PhoneNumberSelectorConstants.USER_DATA_SERVICE_URL))
        assertTrue(propNames.contains(PhoneNumberSelectorConstants.USER_DATA_SERVICE_AUTHORIZATION))
        assertTrue(propNames.contains(PhoneNumberSelectorConstants.USER_DATA_SERVICE_LOGIN))
        assertTrue(propNames.contains(PhoneNumberSelectorConstants.USER_DATA_SERVICE_PASSWORD))
    }
}

class PhoneDTOTest {

    @Test
    fun `should create PhoneDTO correctly`() {
        val dto = PhoneDTO(value = "1", title = "+79991234567")

        assertEquals("1", dto.value)
        assertEquals("+79991234567", dto.title)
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
