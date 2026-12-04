package com.handleliste.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.FilterChip
import com.handleliste.app.data.ListRepo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.handleliste.app.BuildConfig
import com.handleliste.app.data.Settings
import com.handleliste.app.update.Updater
import com.handleliste.app.util.Lang
import com.handleliste.app.util.tr
import com.handleliste.app.watch.StoreAlert
import com.handleliste.app.watch.StoreWatchService
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val enableWatch = rememberEnableWatch()
    var refresh by remember { mutableIntStateOf(0) }
    val bgLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        refresh++
        if (!it) openAppSettings(ctx)
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(tr("Settings", "Innstillinger"), style = MaterialTheme.typography.headlineMedium)

        Section(tr("Language", "Språk")) {
            val modes = listOf(Lang.Mode.AUTO to tr("Phone", "Telefon"), Lang.Mode.NO to "Norsk", Lang.Mode.EN to "English")
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                modes.forEachIndexed { i, (m, label) ->
                    SegmentedButton(
                        selected = Lang.mode == m, onClick = { Lang.set(ctx, m); StoreAlert.channels(ctx) },
                        shape = SegmentedButtonDefaults.itemShape(i, modes.size)
                    ) { Text(label) }
                }
            }
        }

        Section(tr("Look and list", "Utseende og liste")) {
            Text(tr("App design", "Appdesign"), fontWeight = FontWeight.SemiBold)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf(true to tr("Everyday", "Hverdag"), false to tr("Classic", "Klassisk")).forEachIndexed { i, (enabled, label) ->
                    SegmentedButton(selected = ThemeMode.everyday == enabled, onClick = { ThemeMode.setEveryday(ctx, enabled) },
                        shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(label) }
                }
            }
            Text(tr("Switch designs any time. Your lists and settings stay intact.", "Bytt design når du vil. Lister og innstillinger beholdes."),
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            val themes = listOf(0 to tr("Phone", "Telefon"), 1 to tr("Light", "Lys"), 2 to tr("Dark", "Mørk"))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                themes.forEachIndexed { i, (m, label) ->
                    SegmentedButton(selected = ThemeMode.mode == m, onClick = { ThemeMode.set(ctx, m) },
                        shape = SegmentedButtonDefaults.itemShape(i, themes.size)) { Text(label) }
                }
            }
            Spacer(Modifier.height(8.dp))
            var aisle by remember { mutableStateOf(Settings.byAisle(ctx)) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("Sort by store section", "Sorter etter avdeling"), fontWeight = FontWeight.SemiBold)
                    Text(tr("Fruit & veg first, frozen last, like walking through the store.", "Frukt og grønt først, frys til slutt, slik du går gjennom butikken."),
                        fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = aisle, onCheckedChange = { aisle = it; Settings.setByAisle(ctx, it) })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("Extra large text in the store", "Ekstra stor tekst i butikken"), fontWeight = FontWeight.SemiBold)
                    Text(tr("Easier to read with one hand on the trolley. Also the Aa button in the store.", "Lettere å lese med én hånd på vogna. Også Aa-knappen i butikken."),
                        fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = InStoreUi.huge, onCheckedChange = { InStoreUi.huge = it; Settings.setBigText(ctx, it) })
            }
        }

        Section(tr("Store reminder", "Butikkvarsel")) {
            key(refresh) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("Show my list when I'm in a store", "Vis listen når jeg er i en butikk"), fontWeight = FontWeight.SemiBold)
                        Text(tr("Uses your location and free OpenStreetMap data. Nothing is sent anywhere except the map lookup.",
                            "Bruker posisjonen din og gratis kartdata fra OpenStreetMap. Ingenting sendes noe sted utenom kartoppslaget."),
                            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = WatchState.on, onCheckedChange = { on ->
                        if (on) enableWatch() else {
                            Settings.setWatch(ctx, false); StoreWatchService.stop(ctx); WatchState.refresh(ctx)
                        }
                    })
                }
                if (WatchState.on) {
                    Spacer(Modifier.height(8.dp))
                    if (!StoreWatchService.hasBackground(ctx) && Build.VERSION.SDK_INT >= 29) {
                        Text(tr("Tip: choose \"Allow all the time\" so the reminder keeps working after the phone restarts.",
                            "Tips: velg «Tillat hele tiden», så fortsetter varselet å virke etter at telefonen starter på nytt."),
                            fontSize = 13.sp)
                        TextButton(onClick = { bgLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION) }) {
                            Text(tr("Allow all the time", "Tillat hele tiden"))
                        }
                    }
                    Text(tr("Samsung and some other phones stop apps in the background. If the reminder stops, set Handleliste's battery to \"Unrestricted\".",
                        "Samsung og noen andre telefoner stopper apper i bakgrunnen. Hvis varselet slutter å komme, sett batteriet for Handleliste til «Ubegrenset»."),
                        fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { openBatterySettings(ctx) }) { Text(tr("Battery settings", "Batteriinnstillinger")) }
                    // Android 14+: the full-screen in-store deals page needs this one switch.
                    if (Build.VERSION.SDK_INT >= 34 &&
                        !ctx.getSystemService(android.app.NotificationManager::class.java).canUseFullScreenIntent()) {
                        Text(tr("To open the big deals screen by itself when you walk into a store, allow full-screen notifications.",
                            "For at den store tilbudsskjermen skal åpne seg selv når du går inn i en butikk, tillat varsler i fullskjerm."),
                            fontSize = 13.sp)
                        TextButton(onClick = {
                            runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                android.net.Uri.parse("package:" + ctx.packageName))) }
                        }) { Text(tr("Allow full screen", "Tillat fullskjerm")) }
                    }
                }
                // Which list's deals the in-store screen shows first.
                if (ListRepo.lists.size > 1) {
                    var only by remember { mutableStateOf(Settings.splashList(ctx)) }
                    Text(tr("In the store, show deals from", "I butikken, vis tilbud fra"), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                        item { FilterChip(selected = only.isEmpty(), onClick = { only = ""; Settings.setSplashList(ctx, "") }, label = { Text(tr("All lists", "Alle lister")) }) }
                        items(ListRepo.lists.size) { i -> val l = ListRepo.lists[i]
                            FilterChip(selected = only == l.id, onClick = { only = l.id; Settings.setSplashList(ctx, l.id) }, label = { Text(l.name) })
                        }
                    }
                }
                OutlinedButton(onClick = { StoreAlert.show(ctx, "KIWI (test)") }) {
                    Text(tr("Test the notification", "Test varselet"))
                }
            }
        }

        // See the in-store screen for any store, with this week's real deals, without going there.
        Section(tr("Preview the store screen", "Forhåndsvis butikkskjermen")) {
            val withDeals = com.handleliste.app.data.Deals.bestStores()
            val stores = withDeals.ifEmpty { listOf("KIWI", "REMA 1000", "MENY", "Coop Extra", "SPAR").map { it to 0 } }
            Text(tr("Tap a store to see exactly what pops up when you walk in.", "Trykk på en butikk for å se akkurat det som dukker opp når du går inn."),
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                items(stores.size) { i ->
                    val (st, n) = stores[i]
                    Surface(onClick = { StoreAlert.preview(st) }, shape = RoundedCornerShape(50),
                        color = storeColors(st).first()) {
                        Text(st + if (n > 0) " · 🏷️ $n" else "", Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }

        Section(tr("Deals", "Tilbud")) {
            var km by remember { mutableFloatStateOf(Settings.radiusKm(ctx).toFloat()) }
            Text(tr("Search stores within ${km.toInt()} km", "Søk i butikker innen ${km.toInt()} km"))
            Slider(value = km, onValueChange = { km = it }, valueRange = 25f..100f,
                onValueChangeFinished = { Settings.setRadiusKm(ctx, km.toInt()) })
            Spacer(Modifier.height(6.dp))
            KeyField(
                title = tr("Kassalapp key (optional, free)", "Kassalapp-nøkkel (valgfri, gratis)"),
                help = tr("Adds today's normal shelf prices per chain, so you can compare beyond flyer deals.",
                    "Legger til dagens vanlige hyllepriser per kjede, så du kan sammenligne utover tilbudsavisene."),
                initial = Settings.kassalKey(ctx), url = "https://kassal.app/api",
                onSave = { Settings.setKassalKey(ctx, it) }
            )
        }

        Section(tr("About", "Om appen")) {
            Text(tr("Version ${BuildConfig.VERSION_NAME}", "Versjon ${BuildConfig.VERSION_NAME}"))
            Text(tr("Updates install themselves from GitHub.", "Oppdateringer installeres automatisk fra GitHub."),
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = { scope.launch { Updater.check(ctx, force = true) } }) { Text(tr("Check for update", "Se etter oppdatering")) }
            Text(tr("Map data © OpenStreetMap contributors. Deals: eTilbudsavis/Tjek. Prices: Kassalapp.",
                "Kartdata © OpenStreetMap-bidragsytere. Tilbud: eTilbudsavis/Tjek. Priser: Kassalapp."),
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun KeyField(title: String, help: String, initial: String, url: String, onSave: (String) -> Unit) {
    val ctx = LocalContext.current
    var value by remember { mutableStateOf(initial) }
    var saved by remember { mutableStateOf(initial) }
    Text(title, fontWeight = FontWeight.SemiBold)
    Text(help, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(6.dp))
    OutlinedTextField(value, { value = it }, Modifier.fillMaxWidth(), singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        placeholder = { Text(tr("Paste key", "Lim inn nøkkel")) })
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { openUrl(ctx, url) }) { Text(tr("Get a key", "Hent nøkkel")) }
        Spacer(Modifier.width(4.dp))
        TextButton(onClick = { onSave(value); saved = value }, enabled = value != saved) {
            Text(if (value == saved && saved.isNotBlank()) tr("Saved ✓", "Lagret ✓") else tr("Save", "Lagre"))
        }
    }
}
