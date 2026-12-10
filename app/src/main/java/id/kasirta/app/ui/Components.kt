package id.kasirta.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.kasirta.app.logic.Money
import id.kasirta.app.ui.theme.K

@Composable
fun TopBar(title: String, onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().background(K.Tinta).padding(horizontal = 8.dp, vertical = 6.dp).height(52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = K.KepalaTeks)
            }
        } else {
            Box(Modifier.size(12.dp))
        }
        Text(
            title, color = K.KepalaTeks, style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f).padding(start = 4.dp),
        )
        actions()
    }
}

@Composable
fun KCard(modifier: Modifier = Modifier, padding: PaddingValues = PaddingValues(18.dp), content: @Composable () -> Unit) {
    Box(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(K.Putih).padding(padding)
    ) { content() }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    container: Color = K.Kunyit,
    content: Color = K.Tinta,
    height: Int = 56,
) {
    Button(
        onClick = onClick, enabled = enabled,
        modifier = modifier.height(height.dp),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = container, contentColor = content,
            disabledContainerColor = Color(0xFFD5D9D2), disabledContentColor = K.Redup,
        ),
    ) { Text(text, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    PrimaryButton(text, onClick, modifier, enabled, container = K.Putih, content = K.Tinta, height = 52)
}

/** Kolom isian nominal rupiah dengan pemisah ribuan otomatis. */
@Composable
fun RupiahField(
    value: Long,
    onChange: (Long) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    var tf by remember(value) {
        val s = if (value == 0L) "" else Money.plain(value)
        mutableStateOf(TextFieldValue(s, TextRange(s.length)))
    }
    OutlinedTextField(
        value = tf,
        onValueChange = {
            val v = Money.parse(it.text)
            val s = if (v == 0L) "" else Money.plain(v)
            tf = TextFieldValue(s, TextRange(s.length))
            onChange(v)
        },
        label = { Text(label) },
        prefix = { Text("Rp") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier.fillMaxWidth(),
    )
}

/** Dialog PIN supervisor/pemilik, dengan alasan opsional. */
@Composable
fun PinDialog(
    title: String,
    message: String,
    reasons: List<String>? = null,
    onDismiss: () -> Unit,
    onConfirm: (pin: String, reason: String) -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf(reasons?.firstOrNull() ?: "") }
    var other by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(message, style = MaterialTheme.typography.bodyMedium)
                if (reasons != null) {
                    reasons.forEach { r ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .background(if (r == reason) K.KuningMuda else K.Isi)
                                .padding(0.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(onClick = { reason = r }, modifier = Modifier.fillMaxWidth()) {
                                Text(r, color = K.Tinta, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                    if (reason == "Lainnya") {
                        OutlinedTextField(other, { other = it }, label = { Text("Catatan") }, singleLine = true)
                    }
                }
                OutlinedTextField(
                    value = pin, onValueChange = { pin = it.filter(Char::isDigit).take(8) },
                    label = { Text("PIN") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(pin, if (reason == "Lainnya") "Lainnya: $other" else reason) },
                enabled = pin.length >= 4 && (reasons == null || reason != "Lainnya" || other.isNotBlank()),
            ) { Text("Setujui") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}

@Composable
fun Badge(text: String, bg: Color, fg: Color) {
    Text(
        text, color = fg, fontSize = 11.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(bg).padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontSize = 18.sp, modifier = modifier)
}
