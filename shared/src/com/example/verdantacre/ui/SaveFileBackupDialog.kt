package com.example.verdantacre.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.verdantacre.createPlainTextClipEntry
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun SaveFileBackupDialog(
    currentBackupPayload: String,
    onDismiss: () -> Unit,
    onExportToFile: () -> Unit,
    onImportFromFile: () -> Unit,
    onImportFromPayload: (payload: String) -> Unit,
    onOpenResetConfirm: () -> Unit
) {
    val clipboard = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()
    var inputPayloadText by remember { mutableStateOf("") }
    var isCopySuccess by remember { mutableStateOf(false) }

    LaunchedEffect(currentBackupPayload) {
        isCopySuccess = false
    }

    LaunchedEffect(isCopySuccess) {
        if (isCopySuccess) {
            delay(2500.milliseconds)
            isCopySuccess = false
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F8E9))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "💾 Farm Backup & Restore",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = Color(0xFF1B5E20)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Section 1: Export Progress
                Surface(
                    color = Color(0xFFE8F5E9),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "📤 Export Progress",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color(0xFF1B5E20)
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Button(
                            onClick = onExportToFile,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                        ) {
                            Text("💾 Export Save to Local File", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        if (currentBackupPayload.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = currentBackupPayload,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Backup Code Payload", fontSize = 10.sp) },
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Button(
                                onClick = {
                                    coroutineScope.launch {
                                        clipboard.setClipEntry(createPlainTextClipEntry(currentBackupPayload))
                                        isCopySuccess = true
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isCopySuccess) Color(0xFF388E3C) else Color(0xFF1B5E20)
                                )
                            ) {
                                Text(
                                    text = if (isCopySuccess) "✅ Copied to Clipboard!" else "📋 Copy to Clipboard",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Section 2: Import Progress
                Surface(
                    color = Color(0xFFE1F5FE),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "📥 Import Progress",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color(0xFF0277BD)
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Button(
                            onClick = onImportFromFile,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0288D1))
                        ) {
                            Text("📂 Load Backup from Local File", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = inputPayloadText,
                            onValueChange = { inputPayloadText = it },
                            label = { Text("Paste Backup Code Payload", fontSize = 10.sp) },
                            singleLine = false,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Button(
                            onClick = {
                                if (inputPayloadText.isNotBlank()) {
                                    onImportFromPayload(inputPayloadText)
                                }
                            },
                            enabled = inputPayloadText.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF01579B))
                        ) {
                            Text("🔄 Restore Farm from Code", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Section 3: Reset Local Farm
                OutlinedButton(
                    onClick = onOpenResetConfirm,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red)
                ) {
                    Text("⚠️ Reset Local Farm", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Close")
                }
            }
        }
    }
}
