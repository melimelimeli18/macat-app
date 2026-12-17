package com.macat.app.feature.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.macat.app.container
import com.macat.app.data.MacatSettings
import com.macat.app.ui.components.ButtonKind
import com.macat.app.ui.components.ChunkyButton
import com.macat.app.ui.components.MacatSheet
import com.macat.app.ui.components.PawLoader
import com.macat.app.ui.theme.MacatPalette
import com.macat.app.ui.theme.MacatType
import kotlinx.coroutines.launch

@Composable
fun SettingsSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val c = context.container
    val scope = rememberCoroutineScope()
    val settings by c.settings.settings.collectAsState(MacatSettings())
    var name by remember(settings.userName) { mutableStateOf(settings.userName) }
    val seeding by c.demo.progress.collectAsState()
    var cleared by remember { mutableStateOf(false) }
    val locLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        scope.launch { c.settings.setLocationEnabled(res.values.any { it }) }
    }

    MacatSheet(onDismiss = { scope.launch { c.settings.setUserName(name.ifBlank { "Pemburu Kucing" }) }; onDismiss() }) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text("Pengaturan", style = MacatType.headlineMd, color = MacatPalette.Ink900)
            Spacer(Modifier.height(16.dp))
            Text("Nama panggilan", style = MacatType.labelMd, color = MacatPalette.Ink500)
            Spacer(Modifier.height(6.dp))
            BasicTextField(
                value = name, onValueChange = { name = it.take(24) }, singleLine = true,
                textStyle = MacatType.bodyLg.copy(color = MacatPalette.Ink900),
                modifier = Modifier.fillMaxWidth().height(52.dp).background(MacatPalette.White, RoundedCornerShape(16.dp))
                    .border(2.dp, MacatPalette.Cream300, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
            )
            Spacer(Modifier.height(16.dp))
            ToggleRow("Catat lokasi foto", "Buat Peta Kucing. Lokasi cuma disimpan di HP.", settings.locationEnabled) { on ->
                if (on && !c.location.hasPermission()) {
                    locLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                } else scope.launch { c.settings.setLocationEnabled(on) }
            }
            ToggleRow("Lokasi kira-kira", "Dibulatkan ±100 m.", settings.approximateLocation) { scope.launch { c.settings.setApproximate(it) } }
            ToggleRow("Outline putih stiker", "Gaya stiker klasik dengan tepi putih tebal.", settings.stickerOutline) { scope.launch { c.settings.setStickerOutline(it) } }
            Spacer(Modifier.height(12.dp))
            ChunkyButton(
                if (cleared) "Data lokasi sudah dihapus" else "Hapus semua data lokasi",
                { scope.launch { c.repo.clearLocations(); cleared = true } },
                Modifier.fillMaxWidth(), kind = ButtonKind.Soft, height = 48.dp, textStyle = MacatType.labelMd, enabled = !cleared,
            )
            Spacer(Modifier.height(8.dp))
            if (seeding != null) {
                Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    PawLoader(tint = MacatPalette.Honey500)
                    Spacer(Modifier.padding(4.dp))
                    Text(seeding!!, style = MacatType.bodyMd, color = MacatPalette.Ink500)
                }
            } else {
                ChunkyButton(
                    if (settings.demoLoaded) "Kucing contoh sudah dimuat" else "Muat 12 kucing contoh",
                    {
                        c.appScope.launch {
                            val center = if (c.location.hasPermission()) c.location.current() else null
                            c.demo.seed(center)
                        }
                    },
                    Modifier.fillMaxWidth(), kind = ButtonKind.Brand, height = 48.dp, textStyle = MacatType.labelMd, enabled = !settings.demoLoaded,
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Semua pemrosesan foto dilakukan di HP. Tidak ada foto yang diunggah ke server. Peta: © OpenStreetMap contributors · OpenFreeMap.",
                style = MacatType.caption, color = MacatPalette.Ink400,
            )
        }
    }
}

@Composable
private fun ToggleRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MacatType.titleMd, color = MacatPalette.Ink900)
            Text(sub, style = MacatType.caption, color = MacatPalette.Ink400)
        }
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = MacatPalette.Green400, checkedThumbColor = MacatPalette.White,
                uncheckedTrackColor = MacatPalette.Cream200, uncheckedThumbColor = MacatPalette.White, uncheckedBorderColor = MacatPalette.Cream300,
            ),
        )
    }
}
