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
import androidx.compose.material.icons.rounded.Phone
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.pilahin.ui.theme.ChipBg
import com.example.pilahin.ui.theme.GreenDark
import com.example.pilahin.ui.theme.Lime
import com.example.pilahin.ui.theme.TextDark
import com.example.pilahin.ui.theme.TextMuted

/**
 * Muncul sekali saat pengguna pertama kali request jemput dan nomor HP masih kosong.
 * Nomor disimpan ke akun, jadi tidak ditanya lagi.
 */
@Composable
fun PhoneDialog(
    loading: Boolean,
    serverError: String?,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var phone by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun submit() {
        error = if (phone.length !in 9..15) "No HP harus 9-15 angka" else null
        if (error == null && !loading) onSubmit(phone)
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
                Icon(Icons.Rounded.Phone, contentDescription = null, tint = GreenDark)
            }
        },
        title = {
            Text("Isi nomor HP", fontWeight = FontWeight.Bold, color = TextDark)
        },
        text = {
            Column {
                Text(
                    text = "Petugas butuh nomor ini untuk menghubungimu saat menjemput sampah. " +
                            "Cukup diisi sekali.",
                    fontSize = 13.sp,
                    color = TextMuted
                )
                Spacer(Modifier.height(14.dp))
                AuthTextField(
                    value = phone,
                    onValueChange = { input -> phone = input.filter { it.isDigit() }; error = null },
                    label = "No HP",
                    icon = Icons.Rounded.Phone,
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Done,
                    error = error,
                    onDone = { submit() }
                )
                if (serverError != null) {
                    Text(
                        text = serverError,
                        fontSize = 12.sp,
                        color = Color(0xFFC62828),
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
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
                    Text("Simpan & lanjut", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !loading) {
                Text("Nanti", color = TextMuted)
            }
        },
        modifier = Modifier.padding(horizontal = 8.dp)
    )
}