package com.karthik.share

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun KarthikHomeScreen(
    vm: KarthikShareViewModel,
    locationPermissionGranted: Boolean,
    onRequestPermission: () -> Unit,
    onOpenTrack: (String, String) -> Unit
) {
    val ctx = LocalContext.current
    val contacts by vm.contacts.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var codeInput by remember { mutableStateOf("") }
    var nameEditing by remember { mutableStateOf(false) }
    var nameDraft by remember { mutableStateOf(vm.myName) }

    Box(Modifier.fillMaxSize()) {
        KarthikAuroraBackground(Modifier.fillMaxSize())
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                KarthikPulsePin(if (vm.sharing) KarthikTeal else Color.White.copy(alpha = 0.35f), 14.dp, vm.sharing)
                Spacer(Modifier.width(4.dp))
                BasicText(
                    "Karthik Share",
                    style = karthikType(26, Color.White, FontWeight.Bold)
                )
            }
            Spacer(Modifier.height(16.dp))

            // ---- My code card
            Column(
                Modifier
                    .fillMaxWidth()
                    .karthikGlassCard(28.dp, KarthikTeal)
                    .padding(20.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    BasicText(
                        "YOUR CODE",
                        style = karthikType(12, Color.White.copy(alpha = 0.6f), FontWeight.Bold, letterSpacing = androidx.compose.ui.unit.sp(1.5f))
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KarthikPulsePin(if (vm.sharing) KarthikTeal else Color(0xFF8A8FA3), 8.dp, vm.sharing)
                        Spacer(Modifier.width(6.dp))
                        BasicText(
                            if (vm.sharing) "Sharing live" else "Not sharing",
                            style = karthikType(13, if (vm.sharing) KarthikTeal else Color(0xFF8A8FA3), FontWeight.Medium)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                KarthikCodeDisplay(vm.identity.myCode)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KarthikActionChip("Copy") {
                        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Karthik Share code", vm.identity.myCode))
                    }
                    KarthikActionChip("Share") {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Track my live location on Karthik Share. My code: ${vm.identity.myCode}"
                            )
                        }
                        ctx.startActivity(Intent.createChooser(send, "Share your code"))
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        BasicText(
                            if (vm.sharing) "Live location sharing is on" else "Turn on to share your live location",
                            style = karthikType(15, Color.White, FontWeight.Medium)
                        )
                        if (!locationPermissionGranted) {
                            BasicText(
                                "Needs location permission",
                                style = karthikType(12, KarthikDanger)
                            )
                        }
                    }
                    Switch(
                        checked = vm.sharing,
                        onCheckedChange = { on ->
                            if (on && !locationPermissionGranted) {
                                onRequestPermission()
                            } else {
                                vm.setSharing(on)
                            }
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = KarthikTeal)
                    )
                }
                Spacer(Modifier.height(10.dp))
                if (nameEditing) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BasicTextField(
                            value = nameDraft,
                            onValueChange = { nameDraft = it },
                            singleLine = true,
                            textStyle = karthikType(14, Color.White),
                            cursorBrush = SolidColor(KarthikTeal),
                            modifier = Modifier.weight(1f)
                        )
                        KarthikActionChip("Save") {
                            vm.setName(nameDraft.trim())
                            nameEditing = false
                        }
                    }
                } else {
                    Box(Modifier.pointerInput(Unit) { detectTapGestures { nameEditing = true; nameDraft = vm.myName } }) {
                        BasicText(
                            if (vm.myName.isBlank()) "Set your display name" else "Name: ${vm.myName}",
                            style = karthikType(13, Color.White.copy(alpha = 0.6f))
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                BasicText("SAVED PEOPLE", style = karthikType(12, Color.White.copy(alpha = 0.55f), FontWeight.Bold))
                KarthikActionChip(if (showAdd) "Close" else "+ Add") { showAdd = !showAdd }
            }
            Spacer(Modifier.height(10.dp))

            AnimatedVisibility(
                visible = showAdd,
                enter = fadeIn(tween(220)) + expandVertically(tween(260)),
                exit = fadeOut(tween(180)) + shrinkVertically(tween(220))
            ) {
                KarthikAddContactCard(
                    code = codeInput,
                    onCodeChange = { codeInput = it },
                    onSave = { name ->
                        vm.saveContact(codeInput, name)
                        codeInput = ""
                        showAdd = false
                    }
                )
            }
            Spacer(Modifier.height(10.dp))

            if (contacts.isEmpty() && !showAdd) {
                Box(Modifier.fillMaxWidth().padding(top = 30.dp), contentAlignment = Alignment.Center) {
                    BasicText(
                        "No one saved yet. Add a friend's code to see them on the map.",
                        style = karthikType(14, Color.White.copy(alpha = 0.5f))
                    )
                }
            } else {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(contacts, key = { it.code }) { c ->
                        KarthikContactRow(
                            contact = c,
                            onTap = { onOpenTrack(c.code, c.name) },
                            onDelete = { vm.deleteContact(c.code) }
                        )
                    }
                    item { Spacer(Modifier.height(10.dp)) }
                }
            }
        }
    }
}

@Composable
private fun KarthikActionChip(label: String, onTap: () -> Unit) {
    Box(
        Modifier
            .karthikGlassCard(14.dp, KarthikViolet)
            .karthikSquishy(onTap)
            .padding(horizontal = 16.dp, vertical = 9.dp)
    ) {
        BasicText(label, style = karthikType(13, Color.White, FontWeight.SemiBold))
    }
}

@Composable
private fun KarthikAddContactCard(code: String, onCodeChange: (String) -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxWidth().karthikGlassCard(22.dp, KarthikViolet).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BasicText("Friend's code", style = karthikType(13, Color.White.copy(alpha = 0.6f)))
        BasicTextField(
            value = code,
            onValueChange = { onCodeChange(it.uppercase()) },
            singleLine = true,
            textStyle = karthikType(18, Color.White, FontWeight.Bold),
            cursorBrush = SolidColor(KarthikTeal),
            modifier = Modifier.fillMaxWidth()
        )
        BasicText("Their name", style = karthikType(13, Color.White.copy(alpha = 0.6f)))
        BasicTextField(
            value = name,
            onValueChange = { name = it },
            singleLine = true,
            textStyle = karthikType(16, Color.White),
            cursorBrush = SolidColor(KarthikTeal),
            modifier = Modifier.fillMaxWidth()
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            val valid = KarthikCode.isValidShape(code) && name.isNotBlank()
            Box(
                Modifier
                    .karthikGlassCard(14.dp, if (valid) KarthikTeal else Color.White.copy(alpha = 0.2f))
                    .karthikSquishy { if (valid) onSave(name) }
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                BasicText("Save", style = karthikType(14, Color.White, FontWeight.SemiBold))
            }
        }
    }
}

@Composable
private fun KarthikContactRow(contact: KarthikContact, onTap: () -> Unit, onDelete: () -> Unit) {
    var confirmDelete by remember { mutableStateOf(false) }
    val color = KarthikPalette[contact.colorIndex.coerceIn(0, KarthikPalette.size - 1)]
    Row(
        Modifier
            .fillMaxWidth()
            .karthikGlassCard(20.dp, color)
            .karthikSquishy(onTap)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(ColorPatch(color)),
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                contact.name.trim().take(1).uppercase().ifBlank { "?" },
                style = karthikType(18, Color.White, FontWeight.Bold)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            BasicText(contact.name, style = karthikType(16, Color.White, FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicText(contact.code, style = karthikType(12, Color.White.copy(alpha = 0.5f)))
        }
        if (confirmDelete) {
            Box(
                Modifier
                    .karthikGlassCard(12.dp, KarthikDanger)
                    .karthikSquishy { onDelete() }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                BasicText("Remove?", style = karthikType(12, KarthikDanger, FontWeight.SemiBold))
            }
        } else {
            Box(
                Modifier
                    .karthikSquishy { confirmDelete = true }
                    .padding(8.dp)
            ) {
                BasicText("\u2715", style = karthikType(14, Color.White.copy(alpha = 0.4f)))
            }
        }
    }
}

private fun ColorPatch(color: Color): androidx.compose.ui.graphics.Brush =
    androidx.compose.ui.graphics.Brush.linearGradient(listOf(color, color.copy(alpha = 0.6f)))
