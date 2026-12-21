package com.example.foodbill.feature.bill

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Group
import androidx.compose.ui.graphics.vector.ImageVector

enum class BillTab(@param:StringRes val label: Int, val icon: ImageVector) {
    Dishes(R.string.bill_tab_dishes, Icons.AutoMirrored.Filled.ReceiptLong),
    People(R.string.bill_tab_people, Icons.Default.Group),
    Split(R.string.bill_tab_split, Icons.AutoMirrored.Filled.CallSplit),
    Summary(R.string.bill_tab_summary, Icons.Default.AutoAwesome),
}
