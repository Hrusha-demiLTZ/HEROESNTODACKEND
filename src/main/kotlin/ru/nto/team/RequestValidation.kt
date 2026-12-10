package ru.nto.team

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

data class ValidatedRequest(
    val fullName: String, val phone: String, val organization: String?,
    val purpose: String, val validFrom: LocalDateTime, val validTo: LocalDateTime,
)

object RequestValidation {
    private val datePattern = Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}")
    private val dateFormatter = DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss")
        .withResolverStyle(ResolverStyle.STRICT)

    fun create(body: CreateRequestBody, now: LocalDateTime): ValidatedRequest {
        val errors = linkedMapOf<String, String>()
        val name = body.fullName?.trim().orEmpty()
        val phone = body.phone?.trim().orEmpty()
        val organization = body.organization?.trim()?.takeIf { it.isNotEmpty() }
        val purpose = body.purpose?.trim().orEmpty()
        if (name.length !in 5..150) errors["fullName"] = "Length must be between 5 and 150"
        if (!Regex("\\+7[0-9]{10}").matches(phone)) errors["phone"] = "Expected +7 and ten digits"
        if (organization != null && organization.length > 150) errors["organization"] = "Maximum length is 150"
        if (purpose.length !in 5..200) errors["purpose"] = "Length must be between 5 and 200"

        fun parse(field: String, value: String?): LocalDateTime? {
            val normalized = value?.trim().orEmpty()
            val parsed = if (datePattern.matches(normalized)) {
                try { LocalDateTime.parse(normalized, dateFormatter) } catch (_: DateTimeParseException) { null }
            } else null
            if (parsed == null) errors[field] = "Expected a valid date in yyyy-MM-dd'T'HH:mm:ss format"
            return parsed
        }

        val from = parse("validFrom", body.validFrom)
        val to = parse("validTo", body.validTo)
        if (from != null && from < now) errors["validFrom"] = "Start must not be in the past"
        if (from != null && to != null && (to <= from || to.toLocalDate() != from.toLocalDate())) {
            errors["validTo"] = "End must follow start on the same day"
        }
        if (errors.isNotEmpty()) throw FieldValidationException(errors)
        return ValidatedRequest(name, phone, organization, purpose, from!!, to!!)
    }

    fun decision(body: DecisionBody): Pair<RequestStatus, String?> {
        val errors = linkedMapOf<String, String>()
        val status = when (body.status?.trim()) {
            "APPROVED" -> RequestStatus.APPROVED
            "REJECTED" -> RequestStatus.REJECTED
            else -> null
        }
        if (status == null) errors["status"] = "Expected APPROVED or REJECTED"
        val comment = body.comment?.trim()
        if (status == RequestStatus.REJECTED && (comment == null || comment.length !in 1..500)) {
            errors["comment"] = "Length must be between 1 and 500"
        }
        if (errors.isNotEmpty()) throw FieldValidationException(errors)
        return status!! to if (status == RequestStatus.REJECTED) comment else null
    }
}
