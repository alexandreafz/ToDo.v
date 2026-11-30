package com.alexandre.todov.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = ColorVencimento,
    secondary = ColorCheckedGreen,
    background = ColorAppBg,
    surface = ColorCardActive,
    onPrimary = Color.White,
    onBackground = ColorTextPrimary,
    onSurface = ColorTextPrimary
)

/**
 * O app original (desktop) tem uma única paleta fixa, sem variante escura.
 * Por isso o tema aqui NUNCA segue o modo escuro do sistema: seguir o
 * esquema escuro do Material3 deixaria texto claro sobre os fundos claros
 * fixos (ex.: barras de busca, Timeline), tornando-o ilegível.
 */
@Composable
fun ToDoVTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = Typography,
        content = content
    )
}
