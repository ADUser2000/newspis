package ru.mkb.phonenumberselector.authenticator

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import jakarta.ws.rs.core.Response
import org.keycloak.authentication.AuthenticationFlowContext
import org.keycloak.authentication.AuthenticationFlowError
import org.keycloak.authentication.Authenticator
import org.keycloak.common.util.Time
import org.keycloak.models.KeycloakSession
import org.keycloak.models.RealmModel
import org.keycloak.models.UserModel
import org.keycloak.services.managers.BruteForceProtector
import ru.mkb.phonenumberselector.constant.PhoneNumberSelectorConstants
import ru.mkb.phonenumberselector.dto.PersonDTO
import ru.mkb.phonenumberselector.dto.PhoneDTO
import ru.mkb.phonenumberselector.service.PhoneMaskingService
import ru.mkb.phonenumberselector.service.UserDataService
import java.util.logging.Logger

class PhoneNumberSelectorAuthenticator(
    private val userDataService: UserDataService = UserDataService()
) : Authenticator {

    private val logger = Logger.getLogger(PhoneNumberSelectorAuthenticator::class.java.name)

    override fun authenticate(context: AuthenticationFlowContext) {
        if (isTemporarilyDisabled(context)) {
            showTemporarilyDisabledError(context)
            return
        }

        val userId = context.user?.id ?: run {
            showInternalError(context)
            return
        }

        val personData = userDataService.requestUserData(
            PersonDTO.Request.Person(personKeycloakId = userId),
            context
        )

        if (personData == null) {
            showInternalError(context)
            return
        }

        val officials = personData.result?.person?.officials
        if (officials.isNullOrEmpty()) {
            showInternalError(context)
            return
        }

        val phones = officials.mapNotNull { official ->
            official.phone?.also { phone ->
                context.authenticationSession.apply {
                    setAuthNote(phone + AUTH_NOTE_SUFFIX_CLIENT_CODE, official.organizationClientCode.orEmpty())
                    setAuthNote(phone + AUTH_NOTE_SUFFIX_ORG_SHORT_NAME, official.organizationShortName.orEmpty())
                }
            }
        }.toSet()

        if (phones.isEmpty()) {
            showInternalError(context)
            return
        }

        val phoneDTOList = phones.mapIndexed { index, phone ->
            PhoneDTO(value = (index + 1).toString(), title = phone)
        }

        val maskedPhones = phoneDTOList.map(PhoneMaskingService::maskPhoneDTO)

        context.authenticationSession.apply {
            setAuthNote(AUTH_NOTE_FIO, buildFIO(personData))
            setAuthNote(AUTH_NOTE_PHONES, objectMapper.writeValueAsString(phoneDTOList))
        }

        val authByCertEnabled = getConfigValue(context, PhoneNumberSelectorConstants.ENABLED_AUTH_BY_CERTIFICATE_BUTTON)
            .toBooleanStrictOrNull() ?: false

        context.challenge(
            context.form()
                .setAttribute(FORM_ATTR_PHONES, maskedPhones)
                .setAttribute(FORM_ATTR_AUTH_BY_CERT_BUTTON, authByCertEnabled)
                .createForm(PHONE_NUMBER_SELECTOR_PAGE)
        )
    }

    override fun action(context: AuthenticationFlowContext) {
        val formData = context.httpRequest.decodedFormParameters

        if (formData.containsKey(FORM_PARAM_BACK_BUTTON)) {
            context.resetFlow()
            return
        }

        val twoFactorType = formData.getFirst(FORM_PARAM_TWO_FACTOR_TYPE)
        if (twoFactorType != null) {
            context.authenticationSession.apply {
                setClientNote(CLIENT_NOTE_TWO_FACTOR_TYPE, twoFactorType)
                setClientNote(CLIENT_NOTE_CHANGED_TWO_FACTOR_TYPE, true.toString())
                setClientNote(CLIENT_NOTE_USER_ID, context.user?.id)
            }
            context.resetFlow()
            return
        }

        val selectedPhoneValue = formData.getFirst(FORM_PARAM_PHONE)
        if (selectedPhoneValue != null) {
            val phones = getStoredPhones(context)
            val selectedPhone = phones.find { it.value == selectedPhoneValue }
                ?: throw IllegalStateException("Phone not selected or invalid")

            context.authenticationSession.apply {
                setAuthNote(AUTH_NOTE_PHONE, selectedPhone.title)
                setAuthNote(AUTH_NOTE_PREV_STEP, context.execution.id)
            }
            context.success()
        }
    }

    private fun isTemporarilyDisabled(context: AuthenticationFlowContext): Boolean {
        val user = context.user ?: return false
        val bruteForceProtector = context.session.getProvider(BruteForceProtector::class.java)
        return bruteForceProtector.isTemporarilyDisabled(context.session, context.realm, user)
    }

    private fun showTemporarilyDisabledError(context: AuthenticationFlowContext) {
        val userId = context.user?.id ?: ""
        val blockSeconds = calculateTemporaryBlockSeconds(context, userId)

        context.resetFlow()
        context.failureChallenge(
            AuthenticationFlowError.USER_TEMPORARILY_DISABLED,
            context.form()
                .setError(ERROR_TEMPORARILY_DISABLED)
                .setAttribute(FORM_ATTR_BLOCK_SECONDS, blockSeconds)
                .createErrorPage(Response.Status.BAD_REQUEST)
        )
        context.clearUser()
    }

    private fun calculateTemporaryBlockSeconds(context: AuthenticationFlowContext, userId: String): Long {
        val failure = context.session.loginFailures().getUserLoginFailure(context.realm, userId)
            ?: return 0L

        val currentTimeSeconds = Time.currentTimeMillis() / 1000
        return maxOf(failure.failedLoginNotBefore - currentTimeSeconds, 0L)
    }

    private fun showInternalError(context: AuthenticationFlowContext) {
        context.resetFlow()
        context.failureChallenge(
            AuthenticationFlowError.INTERNAL_ERROR,
            context.form()
                .setError(ERROR_INTERNAL)
                .createErrorPage(Response.Status.BAD_REQUEST)
        )
        context.clearUser()
    }

    private fun buildFIO(personData: PersonDTO.Response.PersonData): String {
        val person = personData.result?.person
            ?: throw IllegalStateException("User not found in person data")

        return listOfNotNull(
            person.lastName,
            person.firstName,
            person.middleName
        ).joinToString(" ")
    }

    private fun getStoredPhones(context: AuthenticationFlowContext): List<PhoneDTO> {
        val jsonString = context.authenticationSession.getAuthNote(AUTH_NOTE_PHONES)
            ?: return emptyList()

        return objectMapper.readValue(jsonString, object : TypeReference<List<PhoneDTO>>() {})
    }

    private fun getConfigValue(context: AuthenticationFlowContext, key: String): String =
        context.authenticatorConfig
            ?.config
            ?.get(key)
            .orEmpty()

    override fun requiresUser(): Boolean = false

    override fun configuredFor(session: KeycloakSession, realm: RealmModel, user: UserModel): Boolean = false

    override fun setRequiredActions(session: KeycloakSession, realm: RealmModel, user: UserModel) {}

    override fun close() {}

    companion object {
        private val objectMapper = jacksonObjectMapper()

        private const val PHONE_NUMBER_SELECTOR_PAGE = "phone-number-selector.ftl"

        private const val FORM_PARAM_PHONE = "phone"
        private const val FORM_PARAM_BACK_BUTTON = "backButton"
        private const val FORM_PARAM_TWO_FACTOR_TYPE = "two_factor_type"

        private const val FORM_ATTR_PHONES = "phones"
        private const val FORM_ATTR_AUTH_BY_CERT_BUTTON = "authByCertificateButton"
        private const val FORM_ATTR_BLOCK_SECONDS = "temporarilyBlockSecond"

        private const val AUTH_NOTE_PHONE = "phone"
        private const val AUTH_NOTE_PHONES = "phones"
        private const val AUTH_NOTE_FIO = "FIO"
        private const val AUTH_NOTE_PREV_STEP = "prev_step"
        private const val AUTH_NOTE_SUFFIX_CLIENT_CODE = "clientCode"
        private const val AUTH_NOTE_SUFFIX_ORG_SHORT_NAME = "organizationShortName"

        private const val CLIENT_NOTE_TWO_FACTOR_TYPE = "two_factor_type"
        private const val CLIENT_NOTE_CHANGED_TWO_FACTOR_TYPE = "changed_two_factor_type"
        private const val CLIENT_NOTE_USER_ID = "userId"

        private const val ERROR_TEMPORARILY_DISABLED = "temporarilyDisabled"
        private const val ERROR_INTERNAL = "internalError"
    }
}
