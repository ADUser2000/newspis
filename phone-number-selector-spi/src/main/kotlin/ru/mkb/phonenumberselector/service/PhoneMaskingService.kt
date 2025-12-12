package ru.mkb.phonenumberselector.service

import ru.mkb.phonenumberselector.dto.PhoneDTO

object PhoneMaskingService {

    fun mask(phone: String): String {
        if (phone.length <= 6) return phone

        val prefix = phone.take(4)
        val suffix = phone.takeLast(2)
        return "$prefix*****$suffix"
    }

    fun maskPhoneDTO(phoneDTO: PhoneDTO): PhoneDTO =
        PhoneDTO(
            value = phoneDTO.value,
            title = mask(phoneDTO.title)
        )
}
