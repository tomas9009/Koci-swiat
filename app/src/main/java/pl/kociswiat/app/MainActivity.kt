package pl.kociswiat.app

import android.net.Uri
import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Locale
import android.os.Bundle
import android.widget.ImageView
import android.graphics.BitmapFactory
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.platform.LocalDensity

private var activeTheme by mutableStateOf("Ciemny")
private var activeFontScale by mutableStateOf(1f)
private val Bg: Color get() = when (activeTheme) { "Jasny" -> Color(0xFFF4F0E8); "Pomarańczowy" -> Color(0xFF24160F); else -> Color(0xFF101010) }
private val CardBg: Color get() = when (activeTheme) { "Jasny" -> Color(0xFFFFFFFF); "Pomarańczowy" -> Color(0xFF3A2418); else -> Color(0xFF202020) }
private val Orange: Color get() = when (activeTheme) { "Jasny" -> Color(0xFFB85A12); "Pomarańczowy" -> Color(0xFFFFA044); else -> Color(0xFFFF8A24) }
private val Muted: Color get() = if (activeTheme == "Jasny") Color(0xFF665F58) else Color(0xFFBDBDBD)
private val MainText: Color get() = if (activeTheme == "Jasny") Color(0xFF211B16) else Color.White

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = CatDatabase(this)
        activeTheme = db.loadTheme()
        activeFontScale = db.loadFontScale()
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = LocalDensity.current.density, fontScale = activeFontScale)) {
                val scheme = if (activeTheme == "Jasny") lightColorScheme(primary = Orange, secondary = Orange,
                    background = Bg, surface = CardBg, onSurface = MainText)
                else darkColorScheme(primary = Orange, secondary = Orange, background = Bg, surface = CardBg, onSurface = MainText)
                MaterialTheme(colorScheme = scheme) { KociSwiat(db) }
            }
        }
    }
}

private data class BreedInfo(val name: String, val description: String, val imageName: String)

private val breedList = listOf(
    BreedInfo("Kot europejski krótkowłosy", "Pochodzenie: naturalna rasa europejska, blisko związana z kotami domowymi. Wygląd: średniej wielkości, muskularne ciało, krótka i gęsta sierść; występuje w wielu kolorach i wzorach. Charakter: zwykle zrównoważony, inteligentny i samodzielny, ale chętnie nawiązuje więź z opiekunem. Pielęgnacja: wystarczy regularne szczotkowanie, kontrola pazurów, uszu i zębów. Aktywność: zapewnij zabawę, drapak i możliwość eksploracji. Zdrowie: dbaj o prawidłową masę ciała, szczepienia i profilaktyczne wizyty u weterynarza.", "breed_european"),
    BreedInfo("Maine Coon", "Pochodzenie: Stany Zjednoczone, stan Maine. Wygląd: jedna z największych ras kotów domowych; długie, muskularne ciało, puszysty ogon, pędzelki na uszach i półdługa wodoodporna sierść. Charakter: przyjazny, łagodny, ciekawski i często bardzo towarzyski. Pielęgnacja: czesz sierść kilka razy w tygodniu, szczególnie pod pachami i za uszami. Aktywność: lubi wspinanie, wysokie drapaki, zabawki logiczne i kontakt z człowiekiem. Zdrowie: warto omawiać z hodowcą i weterynarzem badania kardiologiczne oraz stawów biodrowych.", "breed_maine_coon"),
    BreedInfo("Kot brytyjski krótkowłosy", "Pochodzenie: Wielka Brytania. Wygląd: krępa, mocna sylwetka, okrągła głowa, pełne policzki i bardzo gęsta, sprężysta sierść; popularne jest umaszczenie niebieskie, ale występuje wiele odmian. Charakter: spokojny, cierpliwy i niezależny; zwykle lubi przebywać blisko rodziny, nie zawsze przepada za noszeniem na rękach. Pielęgnacja: szczotkuj regularnie, częściej w okresie linienia. Aktywność: codzienna, umiarkowana zabawa pomaga zapobiegać nadwadze. Zdrowie: kontroluj wagę i uzgadniaj z weterynarzem badania typowe dla rasy, w tym serca.", "breed_british"),
    BreedInfo("Ragdoll", "Pochodzenie: Stany Zjednoczone, Kalifornia. Wygląd: duży kot o półdługiej, jedwabistej sierści, niebieskich oczach i charakterystycznym umaszczeniu point. Charakter: łagodny, kontaktowy i zwykle mocno związany z domownikami; każdy kot ma jednak własny temperament. Pielęgnacja: czesz kilka razy w tygodniu, zwracając uwagę na kołtuny. Aktywność: lubi spokojną zabawę i towarzystwo, potrzebuje też codziennego ruchu. Zdrowie: wybieraj odpowiedzialne hodowle i pytaj o badania serca oraz historię zdrowotną rodziców.", "breed_ragdoll"),
    BreedInfo("Kot syjamski", "Pochodzenie: Tajlandia. Wygląd: smukła sylwetka, długie kończyny, klinowata głowa, duże uszy i niebieskie oczy; jaśniejsze ciało kontrastuje z ciemniejszymi znaczeniami na pysku, uszach, łapach i ogonie. Charakter: bardzo komunikatywny, inteligentny, aktywny i przywiązany do ludzi. Pielęgnacja: krótka sierść jest łatwa w utrzymaniu, ale wymaga zwykłej kontroli skóry, uszu i zębów. Aktywność: potrzebuje codziennej zabawy, zabawek interaktywnych i kontaktu. Nie lubi długiej nudy ani samotności.", "breed_siamese"),
    BreedInfo("Kot perski", "Pochodzenie: historycznie związany z Persją, współczesna rasa rozwijana m.in. w Europie. Wygląd: krępa budowa, okrągła głowa, krótki pyszczek i długa, obfita sierść. Charakter: zwykle spokojny, łagodny i ceniący stabilne otoczenie. Pielęgnacja: wymaga codziennego czesania, kontroli kołtunów oraz regularnego oczyszczania okolic oczu. Aktywność: preferuje krótsze sesje zabawy i wygodne miejsca do odpoczynku. Zdrowie: płaski pyszczek może wiązać się z problemami oddechowymi i okulistycznymi; wybieraj odpowiedzialną hodowlę i konsultuj objawy z weterynarzem.", "breed_persian"),
    BreedInfo("Kot norweski leśny", "Pochodzenie: Norwegia. Wygląd: duży, mocny kot o półdługiej, gęstej sierści z obfitym podszerstkiem, kryzą i puszystym ogonem. Charakter: przyjazny, spokojny, niezależny i ciekawski; często lubi obserwować otoczenie z wysokości. Pielęgnacja: regularnie czesz, szczególnie w okresie linienia. Aktywność: zapewnij stabilne, wysokie drapaki, półki i możliwość wspinania. Zdrowie: utrzymuj prawidłową wagę i rozmawiaj z weterynarzem o badaniach zalecanych dla rasy.", "breed_norwegian"),
    BreedInfo("Sfinks", "Pochodzenie: współczesna rasa rozwijana w Kanadzie. Wygląd: niemal bezwłosa skóra, duże uszy, wyraźne kości policzkowe i smukłe, umięśnione ciało; skóra może mieć różne kolory i wzory. Charakter: zwykle bardzo towarzyski, energiczny i ciepłolubny. Pielęgnacja: brak futra nie oznacza braku pielęgnacji — skórę trzeba delikatnie czyścić zgodnie z zaleceniami weterynarza, kontrolować uszy i chronić przed wychłodzeniem oraz słońcem. Aktywność: lubi zabawę i bliskość człowieka. Zapewnij ciepłe legowiska.", "breed_sphynx"),
    BreedInfo("Kot bengalski", "Pochodzenie: rasa rozwijana w Stanach Zjednoczonych z udziałem kotów domowych i azjatyckiego kota lamparciego w odległych pokoleniach. Wygląd: atletyczna sylwetka, krótka, lśniąca sierść z charakterystycznymi rozetami lub marmurkowym wzorem. Charakter: energiczny, ciekawski, inteligentny i często bardzo aktywny. Pielęgnacja: krótka sierść jest łatwa w utrzymaniu. Aktywność: potrzebuje intensywnej codziennej zabawy, wspinania, zabawek węchowych i zajęć umysłowych. Zdrowie: pytaj o badania genetyczne i kardiologiczne zalecane dla linii hodowlanej.", "breed_bengal"),
    BreedInfo("Kot abisyński", "Pochodzenie: nazwa nawiązuje do Abisynii, choć historia rasy jest złożona. Wygląd: średniej wielkości, smukły i muskularny kot z dużymi uszami; krótka sierść ma charakterystyczne pręgowanie typu ticking, czyli kilka odcieni na pojedynczym włosie. Charakter: żywy, ciekawski, inteligentny i chętny do uczestniczenia w codziennym życiu domowników. Pielęgnacja: krótka sierść nie wymaga skomplikowanych zabiegów. Aktywność: zapewnij wspinaczki, zabawki i zadania umysłowe. Zdrowie: regularne kontrole weterynaryjne i odpowiedzialny dobór hodowli są ważne.", "breed_abyssinian")
);

private const val REMINDER_CHANNEL_ID = "koci_swiat_reminders"
private fun reminderTime(date: String, time: String): Long? = try {
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).apply { isLenient = false }.parse("$date $time")?.time
} catch (_: Exception) { null }
private fun scheduleCatReminder(context: Context, reminderId: Long, catName: String, kind: String, title: String, date: String, time: String, leadMinutes: Int) {
    val eventTime = reminderTime(date, time) ?: return
    val triggerAt = eventTime - leadMinutes * 60_000L
    if (triggerAt <= System.currentTimeMillis()) return
    val intent = Intent(context, ReminderReceiver::class.java).apply {
        action = "pl.kociswiat.app.REMINDER_$reminderId"
        putExtra("reminder_id", reminderId.toInt()); putExtra("cat_name", catName)
        putExtra("kind", kind); putExtra("title", title); putExtra("event_date", date); putExtra("event_time", time)
    }
    val pending = PendingIntent.getBroadcast(context, reminderId.toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
}
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(NotificationChannel(REMINDER_CHANNEL_ID, "Przypomnienia o kocie", NotificationManager.IMPORTANCE_HIGH))
        val cat = intent.getStringExtra("cat_name") ?: "Twój kot"
        val kind = intent.getStringExtra("kind") ?: "Ważny termin"
        val title = intent.getStringExtra("title") ?: kind
        val date = intent.getStringExtra("event_date") ?: ""
        val time = intent.getStringExtra("event_time") ?: ""
        val notification = NotificationCompat.Builder(context, REMINDER_CHANNEL_ID).setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("$kind – $cat").setContentText("$title • $date, $time")
            .setStyle(NotificationCompat.BigTextStyle().bigText("$title - $cat - Termin: $date, $time"))
            .setPriority(NotificationCompat.PRIORITY_HIGH).setAutoCancel(true).build()
        manager.notify(intent.getIntExtra("reminder_id", 1), notification)
    }
}
class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        CatDatabase(context).reminders().forEach { r -> scheduleCatReminder(context, r.id, r.catName, r.kind, r.title, r.date, r.time, r.leadMinutes) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KociSwiat(db: CatDatabase) {
    var cats by remember { mutableStateOf(db.cats()) }
    var selected by remember { mutableStateOf<Cat?>(null) }
    var add by remember { mutableStateOf(false) }
    var entry by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf("Koty") }
    var breedSearch by remember { mutableStateOf("") }
    var expandedBreed by remember { mutableStateOf<String?>(null) }
    var settingsOpen by remember { mutableStateOf(false) }
    var aboutOpen by remember { mutableStateOf(false) }
    var reminderCat by remember { mutableStateOf<Cat?>(null) }
    var reminders by remember { mutableStateOf(db.reminders()) }
    val appContext = androidx.compose.ui.platform.LocalContext.current

    fun refresh() {
        cats = db.cats()
        selected = selected?.let { old -> cats.firstOrNull { it.id == old.id } }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val cat = selected
        if (uri != null && cat != null) {
            try {
                db.keepPhotoPermission(uri)
                db.updateCatPhoto(cat.id, uri.toString())
                refresh()
            } catch (_: Exception) { }
        }
    }

    Scaffold(
        containerColor = Bg,
        topBar = { Column {
            TopAppBar(title = { Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(38.dp).background(Orange, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Pets, contentDescription = null, tint = Color.Black)
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Koci Świat", fontWeight = FontWeight.Black)
                    Text("TWÓJ KOCI PAMIĘTNIK", color = Muted, style = MaterialTheme.typography.labelSmall)
                }
            } }, actions = {
                IconButton(onClick = { settingsOpen = true }) { Icon(Icons.Filled.Settings, contentDescription = "Ustawienia", tint = Orange) }
            }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Bg, titleContentColor = MainText))
        } },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF080808)) {
                val items = listOf("Koty", "Opieka", "Waga", "Historia", "Rasy")
                val labels = listOf("Koty", "Karmienie", "Waga", "Więcej", "Rasy")
                val icons = listOf(Icons.Filled.Pets, Icons.Filled.Restaurant, Icons.Filled.MonitorWeight, Icons.Filled.History, Icons.Filled.MenuBook)
                items.forEachIndexed { index, destination ->
                    NavigationBarItem(
                        selected = tab == destination,
                        onClick = { tab = destination },
                        icon = { Icon(icons[index], contentDescription = labels[index]) },
                        label = { Text(labels[index], maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Orange, selectedTextColor = Orange, indicatorColor = Orange.copy(alpha = 0.14f), unselectedIconColor = Muted, unselectedTextColor = Muted)
                    )
                }
            }
        },
        floatingActionButton = {
            if (tab == "Koty") FloatingActionButton(onClick = { add = true },
                containerColor = Orange, contentColor = Color.Black) { Icon(Icons.Filled.Add, contentDescription = "Dodaj kota") }
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF382517)),
                    shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("WITAJ W KOCI-ŚWIECIE", color = Orange, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                            Spacer(Modifier.height(7.dp))
                            Text("Dbaj o swojego\nmruczka każdego dnia.", fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(6.dp))
                            Text("Wszystko o Twoich kotach w jednym miejscu.", color = Muted)
                        }
                        Box(Modifier.size(68.dp).background(Color(0xFF59391F), CircleShape),
                            contentAlignment = Alignment.Center) { Icon(Icons.Filled.Pets, contentDescription = null, tint = Orange, modifier = Modifier.size(38.dp)) }
                    }
                }
            }
            item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tile("MOJE KOTY", cats.size.toString(), "🐾", Modifier.weight(1f))
                Tile("Z WAGĄ", cats.count { it.weight.isNotBlank() }.toString(), "⚖️", Modifier.weight(1f))
                Tile("OFFLINE", "TAK", "📱", Modifier.weight(1f))
            } }
            item { Text(when(tab) {
                "Koty" -> "Twoje koty"; "Opieka" -> "Centrum opieki"
                "Historia" -> "Historia"; else -> "Katalog ras kotów"
            }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }

            when (tab) {
                "Koty" -> {
                    if (cats.isEmpty()) item { InfoCard("Nie masz jeszcze kotów", "Naciśnij +, aby dodać pierwszego mruczka.") }
                    items(cats, key = { it.id }) { cat ->
                        Card(onClick = { selected = if (selected?.id == cat.id) null else cat },
                            colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(18.dp)) {
                            Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                                CatPhoto(cat.photoPath, Modifier.size(64.dp))
                                Spacer(Modifier.width(13.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(cat.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Text(if (cat.breed.isBlank()) "Rasa niepodana" else cat.breed, color = Muted)
                                    Text(if (cat.weight.isBlank()) "Waga: brak pomiaru" else "Waga: ${cat.weight}", color = Orange)
                                }
                                Text("›", color = Orange, style = MaterialTheme.typography.headlineMedium)
                            }
                        }
                        if (selected?.id == cat.id) {
                            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF292929)),
                                shape = RoundedCornerShape(16.dp)) {
                                Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("PROFIL KOTA", color = Orange, fontWeight = FontWeight.Bold)
                                    CatPhoto(cat.photoPath, Modifier.fillMaxWidth().height(180.dp))
                                    if (cat.birth.isNotBlank()) Text("Data urodzenia: ${cat.birth}")
                                    if (cat.notes.isNotBlank()) Text(cat.notes, color = Muted)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { photoPicker.launch(arrayOf("image/*")) }) { Text("Dodaj zdjęcie") }
                                        OutlinedButton(onClick = { entry = true }) { Text("Dodaj wpis") }
                                    }
                                    Text("Historia", fontWeight = FontWeight.Bold)
                                    val history = db.history(cat.id)
                                    if (history.isEmpty()) Text("Brak wpisów", color = Muted)
                                    history.forEach { Text("• $it", color = Muted) }
                                    val weights = db.weightHistory(cat.id)
                                    if (weights.size > 1) {
                                        Text("Wykres wagi", color = Orange, fontWeight = FontWeight.Bold)
                                        WeightChart(weights)
                                    }
                                }
                            }
                        }
                    }
                }
                "Opieka" -> {
                    item { InfoCard("Codzienna opieka", "Dodawaj pomiary wagi, karmienie i informacje o zdrowiu. Wszystkie wpisy są zapisywane na tym urządzeniu.") }
                    item { Button(onClick = { tab = "Przypomnienia" }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Color.Black)) { Text("Wizyty u weterynarza i szczepienia") } }
                    items(cats, key = { "care-${it.id}" }) { cat ->
                        Card(colors = CardDefaults.cardColors(containerColor = CardBg)) {
                            Column(Modifier.padding(14.dp)) {
                                Text(cat.name, fontWeight = FontWeight.Bold)
                                Text(if (cat.weight.isBlank()) "Brak pomiaru wagi" else "Ostatnia waga: ${cat.weight}", color = Muted)
                                TextButton(onClick = { selected = cat; tab = "Koty"; entry = true }) { Text("Dodaj wpis", color = Orange) }
                            }
                        }
                    }
                }
                "Przypomnienia" -> {
                    item { InfoCard("Ważne terminy", "Dodaj wizytę u weterynarza lub szczepienie. Telefon przypomni Ci przed wybranym terminem.") }
                    if (cats.isEmpty()) item { InfoCard("Dodaj kota", "Najpierw utwórz profil kota.") }
                    items(cats, key = { "reminder-cat-" + it.id }) { cat ->
                        Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp)) {
                            Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                                CatPhoto(cat.photoPath, Modifier.size(52.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(cat.name, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                                Button(onClick = { reminderCat = cat }, colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Color.Black)) { Text("Dodaj termin") }
                            }
                        }
                    }
                    item { Text("Zapisane terminy", color = Orange, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium) }
                    items(reminders, key = { "reminder-" + it.id }) { r ->
                        Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp)) {
                            Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(r.kind + ": " + r.catName, fontWeight = FontWeight.Bold)
                                    Text(r.title, color = Muted)
                                    Text(r.date + " • " + r.time, color = Orange)
                                    Text("Powiadomienie: " + r.leadMinutes + " min wcześniej", color = Muted, style = MaterialTheme.typography.labelSmall)
                                }
                                TextButton(onClick = { db.deleteReminder(r.id); reminders = db.reminders() }) { Text("Usuń", color = Orange) }
                            }
                        }
                    }
                }
                "Historia" -> {
                    val rows = cats.flatMap { c -> db.history(c.id).map { c.name to it } }
                    if (rows.isEmpty()) item { InfoCard("Historia jest pusta", "Dodane pomiary i notatki pojawią się tutaj.") }
                    items(rows) { (name, value) ->
                        Card(colors = CardDefaults.cardColors(containerColor = CardBg)) {
                            Column(Modifier.padding(14.dp)) { Text(name, color = Orange, fontWeight = FontWeight.Bold); Text(value, color = Muted) }
                        }
                    }
                }
                else -> {
                    item {
                        OutlinedTextField(value = breedSearch, onValueChange = { breedSearch = it },
                            modifier = Modifier.fillMaxWidth(), label = { Text("Szukaj rasy") }, singleLine = true)
                    }
                    items(breedList.filter { it.name.contains(breedSearch, ignoreCase = true) }.chunked(2)) { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            pair.forEach { breed ->
                                Card(onClick = { expandedBreed = if (expandedBreed == breed.name) null else breed.name },
                                    modifier = Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = CardBg),
                                    shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Orange.copy(alpha = 0.45f))) {
                                    Column(Modifier.padding(7.dp)) {
                                        BreedPhoto(breed.imageName, Modifier.fillMaxWidth().height(220.dp))
                                        Spacer(Modifier.height(8.dp))
                                        Text(breed.name, fontWeight = FontWeight.Bold, color = MainText,
                                            style = MaterialTheme.typography.titleSmall, minLines = 2)
                                        if (expandedBreed == breed.name) {
                                            Spacer(Modifier.height(6.dp))
                                            Text(breed.description, color = Muted, style = MaterialTheme.typography.bodySmall)
                                        } else Text("Zobacz opis  ›", color = Orange, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
    if (settingsOpen) SettingsDialog(
        theme = activeTheme, fontScale = activeFontScale,
        onTheme = { activeTheme = it; db.saveTheme(it) },
        onFontScale = { activeFontScale = it; db.saveFontScale(it) },
        onAbout = { settingsOpen = false; aboutOpen = true },
        onDismiss = { settingsOpen = false }
    )
    if (aboutOpen) AboutDialog(onDismiss = { aboutOpen = false })
    reminderCat?.let { cat ->
        ReminderDialog(cat = cat, onDismiss = { reminderCat = null }) { kind, title, date, time, lead ->
            val id = db.addReminder(cat.id, kind, title, date, time, lead)
            if (id > 0) scheduleCatReminder(appContext, id, cat.name, kind, title, date, time, lead)
            reminders = db.reminders()
            reminderCat = null
        }
    }
    if (add) AddCatDialog({ add = false }) { n,b,d,note -> db.addCat(n,b,d,note); refresh(); add = false }
    if (entry && selected != null) EntryDialog({ entry = false }) { kind,value ->
        selected?.let { db.addEntry(it.id,kind,value) }; refresh(); entry = false
    }
}



@Composable
private fun SettingsDialog(theme: String, fontScale: Float, onTheme: (String) -> Unit,
                           onFontScale: (Float) -> Unit, onAbout: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ustawienia aplikacji") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Motyw", fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Ciemny", "Jasny", "Pomarańczowy").forEach { option ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = theme == option, onClick = { onTheme(option) })
                            Text(option)
                        }
                    }
                }
                Divider()
                Text("Wielkość czcionki", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Mała" to 0.9f, "Normalna" to 1f, "Duża" to 1.15f).forEach { (label, scale) ->
                        FilterChip(selected = fontScale == scale, onClick = { onFontScale(scale) }, label = { Text(label) })
                    }
                }
            }
        },
        confirmButton = { Row(verticalAlignment = Alignment.CenterVertically) { TextButton(onClick = onAbout) { Text("O aplikacji") }; TextButton(onClick = onDismiss) { Text("Gotowe") } } }
    )
}


@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Pets, contentDescription = null, tint = Orange) },
        title = { Text("Koci Świat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("Twój pomocnik w codziennej opiece nad kotem.")
                Divider()
                Text("Twórca", color = Muted, style = MaterialTheme.typography.labelMedium)
                Text("Tomasz Zwierzchowski", fontWeight = FontWeight.Bold, color = Orange,
                    style = MaterialTheme.typography.titleMedium)
                Text("Wersja aplikacji 1.0", color = Muted)
                Text("Aplikacja pomaga prowadzić profile kotów, zapisywać wagę, karmienie i informacje o zdrowiu oraz korzystać z katalogu ras.")
                Text("Dane kotów są przechowywane lokalnie na urządzeniu.", color = Muted,
                    style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Zamknij") } }
    )
}

@Composable
private fun ReminderDialog(cat: Cat, onDismiss: () -> Unit, onSave: (String, String, String, String, Int) -> Unit) {
    var kind by remember { mutableStateOf("Szczepienie") }
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("10:00") }
    var lead by remember { mutableStateOf(1440) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nowy termin – " + cat.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("Rodzaj terminu", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Szczepienie", "Wizyta u weterynarza").forEach { option ->
                        FilterChip(selected = kind == option, onClick = { kind = option }, label = { Text(option) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Opis (np. szczepienie przeciw wściekliźnie)") }, singleLine = true)
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Data (RRRR-MM-DD)") }, placeholder = { Text("2027-03-15") }, singleLine = true)
                OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Godzina (GG:MM)") }, placeholder = { Text("10:00") }, singleLine = true)
                Text("Powiadom mnie", fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    listOf("Tydzień wcześniej" to 10080, "Dzień wcześniej" to 1440, "Godzinę wcześniej" to 60, "W chwili terminu" to 0).forEach { (label, minutes) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = lead == minutes, onClick = { lead = minutes })
                            Text(label)
                        }
                    }
                }
                Text("Włącz powiadomienia aplikacji w telefonie, aby otrzymywać przypomnienia.", color = Muted, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(enabled = title.isNotBlank() && date.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) && time.matches(Regex("\\d{2}:\\d{2}")), onClick = { onSave(kind, title.trim(), date, time, lead) }) { Text("Zapisz termin") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Anuluj") } }
    )
}

@Composable
private fun BreedPhoto(imageName: String, modifier: Modifier = Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val resId = remember(imageName) { context.resources.getIdentifier(imageName, "drawable", context.packageName) }
    if (resId != 0) {
        val bitmap = remember(resId) { BitmapFactory.decodeResource(context.resources, resId)?.asImageBitmap() }
        if (bitmap != null) {
            Image(bitmap = bitmap, contentDescription = "Zdjęcie rasy kota", modifier = modifier,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        } else BreedPhotoPlaceholder(modifier)
    } else BreedPhotoPlaceholder(modifier)
}

@Composable
private fun BreedPhotoPlaceholder(modifier: Modifier) {
    Box(modifier.background(Color(0xFF49301B), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
        Icon(Icons.Filled.Pets, contentDescription = "Brak zdjęcia", tint = Orange, modifier = Modifier.size(52.dp))
    }
}

@Composable
private fun CatPhoto(path: String, modifier: Modifier = Modifier) {
    if (path.isNotBlank()) {
        AndroidView(modifier = modifier, factory = { context ->
            ImageView(context).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
        }, update = { view ->
            try { view.setImageURI(Uri.parse(path)) } catch (_: Exception) { view.setImageDrawable(null) }
        })
    } else {
        Box(modifier.background(Color(0xFF49301B), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            Text("🐈", style = MaterialTheme.typography.displaySmall)
        }
    }
}

@Composable
private fun WeightChart(values: List<Float>) {
    Canvas(Modifier.fillMaxWidth().height(130.dp).padding(8.dp)) {
        if (values.size < 2) return@Canvas
        val low = (values.minOrNull() ?: 0f) - 0.2f
        val high = (values.maxOrNull() ?: 1f) + 0.2f
        val range = (high - low).coerceAtLeast(0.1f)
        val points = values.mapIndexed { index, value ->
            androidx.compose.ui.geometry.Offset(
                x = size.width * index / (values.size - 1),
                y = size.height - ((value - low) / range * size.height)
            )
        }
        val path = Path().apply {
            moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(path, Orange, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 5f))
        points.forEach { drawCircle(Orange, radius = 6f, center = it) }
    }
}

@Composable
private fun Tile(title: String, value: String, emoji: String, modifier: Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = CardBg),
        shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Orange.copy(alpha = 0.18f))) {
        Column(Modifier.fillMaxWidth().padding(vertical = 13.dp, horizontal = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji); Text(value, color = Orange, fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleLarge)
            Text(title, color = Muted, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(17.dp)) { Text(title, color = Orange, fontWeight = FontWeight.Bold); Spacer(Modifier.height(7.dp)); Text(body, color = Muted) }
    }
}

@Composable
fun AddCatDialog(onDismiss: () -> Unit, onSave: (String,String,String,String) -> Unit) {
    var name by remember { mutableStateOf("") }; var breed by remember { mutableStateOf("") }
    var birth by remember { mutableStateOf("") }; var notes by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Dodaj kota") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name,{name=it},label={Text("Imię kota *")},singleLine=true)
            OutlinedTextField(breed,{breed=it},label={Text("Rasa")},singleLine=true)
            OutlinedTextField(birth,{birth=it},label={Text("Data urodzenia")},singleLine=true)
            OutlinedTextField(notes,{notes=it},label={Text("Opis / notatki")})
        }
    }, confirmButton = { TextButton(enabled=name.isNotBlank(),onClick={onSave(name.trim(),breed,birth,notes)}) { Text("Zapisz") } },
        dismissButton = { TextButton(onClick=onDismiss) { Text("Anuluj") } })
}

@Composable
fun EntryDialog(onDismiss: () -> Unit, onSave: (String,String) -> Unit) {
    var kind by remember { mutableStateOf("Waga") }; var value by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest=onDismiss,title={Text("Nowy wpis")},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text("Rodzaj wpisu")
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                listOf("Waga","Karmienie","Zdrowie").forEach { label ->
                    FilterChip(selected=kind==label,onClick={kind=label},label={Text(label)})
                }
            }
            OutlinedTextField(value,{value=it},label={Text(if(kind=="Waga") "Waga (np. 4,2 kg)" else "Opis wpisu")})
        }
    },confirmButton={TextButton(enabled=value.isNotBlank(),onClick={onSave(kind,value.trim())}){Text("Zapisz")}},
        dismissButton={TextButton(onClick=onDismiss){Text("Anuluj")}})
}
