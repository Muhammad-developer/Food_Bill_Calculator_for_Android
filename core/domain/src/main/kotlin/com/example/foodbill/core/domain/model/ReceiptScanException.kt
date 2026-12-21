package com.example.foodbill.core.domain.model

class ReceiptScanException(val reason: Reason, cause: Throwable? = null) : Exception(reason.name, cause) {

    enum class Reason {
        UnreadableImage,
        ModelUnavailable,
        EmptyText,
    }
}
