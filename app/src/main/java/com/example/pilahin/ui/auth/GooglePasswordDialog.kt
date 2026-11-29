package com.example.pilahin.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.pilahin.ui.theme.ChipBg
import com.example.pilahin.ui.theme.GreenDark
import com.example.pilahin.ui.theme.Lime
import com.example.pilahin.ui.theme.TextDark
import com.example.pilahin.ui.theme.TextMuted

/**
 * Muncul saat daftar dengan Google untuk akun BARU.
 * Pengguna membuat sandi PILAHIN (bukan sandi Google), supaya nanti juga bisa
 * masuk lewat form username / email + sandi.
 */
@Composable
fun GooglePasswordDialog(
    email: String,
    loading: Boolean,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var confirmError by remember { mutableStateOf<String?>(null) }

    fun submit() {
        passwordError = if (password.length < 6) "Sandi minimal 6 karakter" else null
        confirmError = if (confirm != password) "Sandi tidak sama" else null
        if (passwordError == null && confirmError == null) onSubmit(password)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false),
        containerColor = Color.White,
        shape = RoundedCornerShape(28.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(ChipBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = GreenDark)
            }
        },
        title = {
            Text(
                text = "Buat sandi PILAHIN",
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
        },
        text = {
            Column {
                Text(
                    text = "Akun Google: $email",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = GreenDark
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Buat sandi untuk akun PILAHIN kamu. Ini bukan sandi Google. " +
                            "Sandi ini dipakai kalau kamu mau masuk lewat username/email dan sandi.",
                    fontSize = 13.sp,
                    color = TextMuted
                )
                Spacer(Modifier.height(14.dp))
                AuthTextField(
                    value = password,
                    onValueChange = { password = it; passwordError = null },
                    label = "Sandi baru",
                    icon = Icons.Rounded.LockOpen,
                    isPassword = true,
                    error = passwordError
                )
                Spacer(Modifier.height(8.dp))
                AuthTextField(
                    value = confirm,
                    onValueChange = { confirm = it; confirmError = null },
                    label = "Ulangi sandi",
                    icon = Icons.Rounded.Lock,
                    isPassword = true,
                    imeAction = ImeAction.Done,
                    error = confirmError,
                    onDone = { if (!loading) submit() }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { submit() },
                enabled = !loading,
                colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = TextDark),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = TextDark
                    )
                } else {
                    Text("Buat akun", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !loading) {
                Text("Batal", color = TextMuted)
            }
        },
        modifier = Modifier.padding(horizontal = 8.dp)
    )
}
