package com.example.ui.qr

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.Meal
import com.example.qr.QrCodes
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.mealVisual
import com.example.ui.icons.rounded.PhotoLibrary
import com.example.ui.icons.rounded.QrCode2
import com.example.ui.icons.rounded.QrCodeScanner
import com.google.zxing.common.BitMatrix

/**
 * Tela cheia com o QR code da carteirinha. Enquanto o código está visível, o brilho da tela
 * vai ao máximo e a tela não apaga; ao sair, volta ao que era.
 */
@Composable
fun QrScreen(
    content: String?,
    lunchDone: Boolean,
    dinnerDone: Boolean,
    suggested: Meal,
    busy: Boolean,
    onClose: () -> Unit,
    onMeal: (Meal) -> Unit,
    onScan: () -> Unit,
    onPickPhoto: () -> Unit,
    onRemove: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf(false) }

    if (content != null) MaxBrightness()

    Surface(Modifier.fillMaxSize().testTag("qr_screen"), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose, modifier = Modifier.testTag("qr_close")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fechar")
                }
                Spacer(Modifier.weight(1f))
                if (content != null) {
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, contentDescription = "Mais opções") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(
                                text = { Text("Ler de novo com a câmera") },
                                leadingIcon = { Icon(Icons.Rounded.QrCodeScanner, null) },
                                onClick = { menu = false; onScan() }
                            )
                            DropdownMenuItem(
                                text = { Text("Usar uma foto") },
                                leadingIcon = { Icon(Icons.Rounded.PhotoLibrary, null) },
                                onClick = { menu = false; onPickPhoto() }
                            )
                            DropdownMenuItem(
                                text = { Text("Remover QR code") },
                                leadingIcon = { Icon(Icons.Rounded.Delete, null) },
                                onClick = { menu = false; confirmRemove = true }
                            )
                        }
                    }
                }
            }

            if (content != null) {
                CodeView(content, lunchDone, dinnerDone, suggested, onMeal, Modifier.weight(1f))
            } else {
                EmptyView(busy, onScan, onPickPhoto, Modifier.weight(1f))
            }
        }
    }

    if (confirmRemove) {
        ConfirmDialog(
            title = "Remover o QR code?",
            text = "O código sai deste celular. Para usá-lo de novo, será preciso ler a carteirinha outra vez.",
            confirmLabel = "Remover",
            destructive = true,
            onConfirm = { confirmRemove = false; onRemove() },
            onDismiss = { confirmRemove = false },
        )
    }
}

@Composable
private fun CodeView(
    content: String,
    lunchDone: Boolean,
    dinnerDone: Boolean,
    suggested: Meal,
    onMeal: (Meal) -> Unit,
    modifier: Modifier,
) {
    val matrix = remember(content) { runCatching { QrCodes.encode(content) }.getOrNull() }
    Column(
        modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))
        Text("Carteirinha do RU", style = MaterialTheme.typography.headlineSmallEmphasized)
        Spacer(Modifier.height(4.dp))
        Text(
            "Aponte a tela para o leitor da entrada",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
        // Fundo sempre branco e módulos pretos, também no tema escuro: é o que os leitores esperam.
        Box(
            Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
                .padding(6.dp)
                .semantics { contentDescription = "QR code da carteirinha" }
                .testTag("qr_code"),
            contentAlignment = Alignment.Center
        ) {
            if (matrix != null) QrImage(matrix, Modifier.fillMaxSize())
            else Text("Não foi possível desenhar este código.", color = Color.Black, textAlign = TextAlign.Center)
        }
        if (content.length <= 40 && content.none { it.isISOControl() }) {
            Spacer(Modifier.height(12.dp))
            Text(content, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.weight(1f))
        Text(
            "Registrar e fechar",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MealAction(Meal.LUNCH, lunchDone, highlighted = suggested == Meal.LUNCH, onClick = { onMeal(Meal.LUNCH) }, modifier = Modifier.weight(1f))
            MealAction(Meal.DINNER, dinnerDone, highlighted = suggested == Meal.DINNER, onClick = { onMeal(Meal.DINNER) }, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun MealAction(meal: Meal, done: Boolean, highlighted: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val v = mealVisual(meal)
    val icon = if (done) Icons.Rounded.Check else v.icon
    val label = meal.label
    val tag = if (meal == Meal.LUNCH) "qr_lunch" else "qr_dinner"
    if (highlighted) {
        Button(
            onClick = onClick,
            modifier = modifier.height(64.dp).testTag(tag),
            colors = ButtonDefaults.buttonColors(containerColor = v.container, contentColor = v.content),
            shape = RoundedCornerShape(20.dp)
        ) {
            Icon(icon, null); Spacer(Modifier.width(8.dp)); Text(label, style = MaterialTheme.typography.titleMedium)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(64.dp).testTag(tag),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(20.dp)
        ) {
            Icon(icon, null); Spacer(Modifier.width(8.dp)); Text(label, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun EmptyView(busy: Boolean, onScan: () -> Unit, onPickPhoto: () -> Unit, modifier: Modifier) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(112.dp).clip(RoundedCornerShape(32.dp)).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.QrCode2, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(64.dp))
        }
        Spacer(Modifier.height(24.dp))
        Text("Adicione o QR code da carteirinha", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Text(
            "Leia o código com a câmera ou escolha uma foto ou print em que ele apareça inteiro e nítido. " +
                "O app redesenha o código e o guarda neste celular.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(32.dp))
        if (busy) {
            LoadingIndicator(Modifier.size(64.dp))
        } else {
            Button(onClick = onScan, modifier = Modifier.fillMaxWidth().height(56.dp).testTag("qr_scan")) {
                Icon(Icons.Rounded.QrCodeScanner, null); Spacer(Modifier.width(8.dp)); Text("Ler com a câmera")
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onPickPhoto, modifier = Modifier.fillMaxWidth().height(56.dp).testTag("qr_photo")) {
                Icon(Icons.Rounded.PhotoLibrary, null); Spacer(Modifier.width(8.dp)); Text("Escolher uma foto")
            }
        }
    }
}

/**
 * Desenha os módulos como um único caminho: nítido em qualquer tamanho, sem frestas entre quadrados.
 * Deixa a margem branca de 4 módulos exigida pela norma do QR code.
 */
@Composable
private fun QrImage(matrix: BitMatrix, modifier: Modifier) {
    Canvas(modifier) {
        val n = matrix.width
        val quiet = 4
        val cell = size.minDimension / (n + 2 * quiet)
        val offset = (size.minDimension - n * cell) / 2
        val path = Path()
        for (y in 0 until n) {
            var x = 0
            while (x < n) {
                if (!matrix[x, y]) { x++; continue }
                val start = x
                while (x < n && matrix[x, y]) x++
                path.addRect(Rect(offset + start * cell, offset + y * cell, offset + x * cell, offset + (y + 1) * cell))
            }
        }
        drawPath(path, Color.Black)
    }
}

/** Brilho máximo e tela sempre acesa enquanto este composable estiver visível. */
@Composable
private fun MaxBrightness() {
    if (LocalInspectionMode.current) return
    val activity = LocalContext.current.findActivity() ?: return
    DisposableEffect(activity) {
        val window = activity.window
        val previous = window.attributes.screenBrightness
        window.attributes = window.attributes.apply {
            screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window.attributes = window.attributes.apply { screenBrightness = previous }
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
