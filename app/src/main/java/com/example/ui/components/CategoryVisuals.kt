package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Hardware
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.TransactionType
import com.example.ui.theme.ExpenseSoftBg
import com.example.ui.theme.ExpenseTerracotta
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.IncomeSoftBg
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyLightContainer

data class CategoryVisualStyle(
    val icon: ImageVector,
    val tint: Color,
    val containerColor: Color
)

/**
 * Asigna iconos intuitivos y representativos para cada categoría en Cuba:
 * - Alimentos -> tenedor/cuchillo
 * - Transporte -> autobús
 * - Acero -> martillo (construcción/ferretería)
 * - Necesidades -> bolsa de compras
 */
fun resolveCategoryVisual(category: String, type: TransactionType): CategoryVisualStyle {
    val normalized = category.trim().lowercase()
    val isIncome = type == TransactionType.INCOME

    val icon = when {
        normalized.contains("alimento") || normalized.contains("comida") -> Icons.Rounded.Restaurant
        normalized.contains("transporte") || normalized.contains("guagua") || normalized.contains("taxi") -> Icons.Rounded.DirectionsBus
        normalized.contains("acero") || normalized.contains("ferreter") || normalized.contains("construc") -> Icons.Rounded.Hardware
        normalized.contains("necesidad") || normalized.contains("hogar") || normalized.contains("aseo") -> Icons.Rounded.ShoppingBag
        normalized.contains("salario") || normalized.contains("sueldo") || normalized.contains("pago") -> Icons.Rounded.AccountBalanceWallet
        normalized.contains("negocio") || normalized.contains("venta") || normalized.contains("mipymes") -> Icons.Rounded.Storefront
        normalized.contains("regal") || normalized.contains("bono") || normalized.contains("remesa") -> Icons.Rounded.CardGiftcard
        normalized == "otros" -> Icons.Rounded.Category
        else -> Icons.Rounded.Label
    }

    return if (isIncome) {
        CategoryVisualStyle(
            icon = icon,
            tint = IncomeEmerald,
            containerColor = IncomeSoftBg
        )
    } else {
        CategoryVisualStyle(
            icon = icon,
            tint = if (normalized.contains("acero")) NavyDeep else ExpenseTerracotta,
            containerColor = if (normalized.contains("acero")) NavyLightContainer else ExpenseSoftBg
        )
    }
}
