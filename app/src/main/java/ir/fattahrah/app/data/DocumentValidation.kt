package ir.fattahrah.app.data

import java.net.URI

data class ValidationResult(
    val isValid: Boolean,
    val errors: List<String>
)

object DocumentValidation {
    fun validateForPublication(document: DocumentEntity): ValidationResult {
        val errors = mutableListOf<String>()
        if (document.title.isBlank()) errors += "عنوان سند الزامی است."
        if (document.category.isBlank()) errors += "دسته‌بندی سند الزامی است."
        if (document.issuer.isBlank()) errors += "مرجع صادرکننده یا تصویب‌کننده الزامی است."
        if (document.bodyText.isBlank()) errors += "متن کامل سند الزامی است."
        if (document.sourceName.isBlank()) errors += "نام منبع رسمی الزامی است."

        val allowedStatuses = setOf(
            DocumentStatus.VERIFIED,
            DocumentStatus.AMENDED,
            DocumentStatus.REPEALED
        )
        if (document.status !in allowedStatuses) {
            errors += "وضعیت سند برای انتشار معتبر نیست."
        }

        val source = document.sourceUrl.trim()
        val validHttps = runCatching {
            val uri = URI(source)
            uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
        }.getOrDefault(false)
        if (!validHttps) errors += "نشانی منبع باید یک نشانی معتبر HTTPS باشد."

        return ValidationResult(errors.isEmpty(), errors)
    }
}
