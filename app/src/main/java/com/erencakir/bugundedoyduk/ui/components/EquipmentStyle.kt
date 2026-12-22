package com.erencakir.bugundedoyduk.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Microwave
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.ui.theme.EquipKettleEnd
import com.erencakir.bugundedoyduk.ui.theme.EquipKettleStart
import com.erencakir.bugundedoyduk.ui.theme.EquipMicrowaveEnd
import com.erencakir.bugundedoyduk.ui.theme.EquipMicrowaveStart
import com.erencakir.bugundedoyduk.ui.theme.EquipNoCookEnd
import com.erencakir.bugundedoyduk.ui.theme.EquipNoCookStart

data class EquipmentVisual(
    val icon: ImageVector,
    val shortLabel: String,
    val gradientStart: Color,
    val gradientEnd: Color
)

fun EquipmentType.visual(): EquipmentVisual = when (this) {
    EquipmentType.PISIRMESIZ -> EquipmentVisual(
        icon = Icons.Rounded.Eco,
        shortLabel = "Pişirmesiz",
        gradientStart = EquipNoCookStart,
        gradientEnd = EquipNoCookEnd
    )
    EquipmentType.KETTLE -> EquipmentVisual(
        icon = Icons.Rounded.LocalCafe,
        shortLabel = "Kettle",
        gradientStart = EquipKettleStart,
        gradientEnd = EquipKettleEnd
    )
    EquipmentType.MIKRODALGA_ORTAK_MUTFAK -> EquipmentVisual(
        icon = Icons.Rounded.Microwave,
        shortLabel = "Mikrodalga",
        gradientStart = EquipMicrowaveStart,
        gradientEnd = EquipMicrowaveEnd
    )
    EquipmentType.OCAK_TAVA -> EquipmentVisual(
        icon = Icons.Rounded.LocalFireDepartment,
        shortLabel = "Ocak & Tava",
        gradientStart = Color(0xFFD96534),
        gradientEnd = Color(0xFFF5C869)
    )
}
