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
import androidx.compose.ui.draw.clip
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
    BreedInfo("Kot europejski krótkowłosy", "Pochodzenie: Europa. Średniej wielkości, muskularny kot o krótkiej, gęstej sierści i wielu odmianach umaszczenia. Zwykle zrównoważony, inteligentny i samodzielny. Wymaga regularnej zabawy, szczotkowania i kontroli masy ciała.", "breed_european"),
    BreedInfo("Kot europejski długowłosy", "Pochodzenie: Europa. Kot o półdługiej lub długiej sierści, często z obfitą kryzą i puszystym ogonem. Nazwa bywa używana opisowo dla kotów domowych długowłosych, a nie jako jedna jednolicie uznana rasa. Sierść wymaga regularnego czesania, zwłaszcza za uszami i pod pachami.", "breed_european_longhair"),
    BreedInfo("Maine Coon", "Pochodzenie: USA. Duży, mocny kot z półdługą sierścią, pędzelkami na uszach i puszystym ogonem. Zwykle przyjazny, ciekawski i towarzyski. Potrzebuje miejsca do wspinania, zabawy i regularnego czesania.", "breed_maine_coon"),
    BreedInfo("Kot brytyjski krótkowłosy", "Pochodzenie: Wielka Brytania. Krępa sylwetka, okrągła głowa i gęsta, pluszowa sierść. Zwykle spokojny i niezależny, ale lubi obecność rodziny. Kontroluj wagę i zapewniaj codzienną umiarkowaną aktywność.", "breed_british"),
    BreedInfo("Kot brytyjski długowłosy", "Pochodzenie: Wielka Brytania. Odmiana o mocnej budowie i półdługiej, gęstej sierści. Zazwyczaj łagodny i spokojny. Wymaga częstego czesania oraz pilnowania prawidłowej masy ciała.", "breed_british_longhair"),
    BreedInfo("Ragdoll", "Pochodzenie: USA. Duży kot o półdługiej sierści, niebieskich oczach i umaszczeniu point. Często łagodny i kontaktowy. Regularnie czesz sierść i zapewniaj mu codzienną zabawę oraz towarzystwo.", "breed_ragdoll"),
    BreedInfo("Kot syjamski", "Pochodzenie: Tajlandia. Smukły, elegancki kot o niebieskich oczach i ciemniejszych znaczeniach na kończynach, pysku i ogonie. Bardzo komunikatywny, inteligentny i aktywny. Potrzebuje kontaktu z ludźmi i zajęć.", "breed_siamese"),
    BreedInfo("Kot perski", "Pochodzenie: Iran / Persja. Krępa budowa, okrągła głowa i długa, obfita sierść. Zwykle spokojny. Wymaga codziennego czesania i pielęgnacji okolic oczu. Płaski pyszczek może zwiększać ryzyko problemów oddechowych.", "breed_persian"),
    BreedInfo("Kot norweski leśny", "Pochodzenie: Norwegia. Duży, silny kot o półdługiej sierści, kryzie i puszystym ogonie. Ciekawski i niezależny. Potrzebuje drapaków, wspinania i regularnego czesania, szczególnie w okresie linienia.", "breed_norwegian"),
    BreedInfo("Sfinks", "Pochodzenie: Kanada. Niemal bezwłosy kot o dużych uszach i muskularnej sylwetce. Zwykle ciepłolubny, energiczny i towarzyski. Wymaga delikatnej pielęgnacji skóry, czyszczenia uszu oraz ochrony przed zimnem i słońcem.", "breed_sphynx"),
    BreedInfo("Kot bengalski", "Pochodzenie: USA. Atletyczny kot z krótką, lśniącą sierścią w cętki lub rozety. Bardzo aktywny, ciekawski i inteligentny. Potrzebuje intensywnej zabawy, wspinania i stymulacji umysłowej.", "breed_bengal"),
    BreedInfo("Kot abisyński", "Pochodzenie: Afryka / rozwój rasy w Wielkiej Brytanii. Smukły, muskularny kot z krótką sierścią o charakterystycznym cieniowaniu włosa. Żywy, ciekawski i aktywny. Lubi wspinanie, zabawki i kontakt z opiekunem.", "breed_abyssinian"),
    BreedInfo("Kot szkocki zwisłouchy (Scottish Fold)", "Pochodzenie: Szkocja. Rozpoznawalny po złożonych do przodu uszach i okrągłej głowie. Gen odpowiedzialny za kształt uszu wiąże się z chorobami chrząstek i kości, dlatego rasa budzi poważne zastrzeżenia dobrostanowe.", "breed_scottish_fold"),
    BreedInfo("Kot szkocki prostouchy (Scottish Straight)", "Pochodzenie: Szkocja. Podobny typem do Scottish Fold, ale z prostymi uszami. Zwykle spokojny i towarzyski. Warto wybierać odpowiedzialne hodowle i pytać o zdrowie układu kostno-stawowego.", "breed_scottish_straight"),
    BreedInfo("Kot rosyjski niebieski", "Pochodzenie: Rosja. Elegancki kot o srebrzystoniebieskiej, krótkiej sierści i zielonych oczach. Często nieśmiały wobec obcych, ale przywiązany do domowników. Ceni spokojne otoczenie i regularną zabawę.", "breed_russian_blue"),
    BreedInfo("Kot syberyjski", "Pochodzenie: Rosja. Mocny kot o półdługiej, gęstej sierści przystosowanej do chłodu. Zwykle przyjazny i aktywny. Wymaga regularnego czesania oraz możliwości wspinania i zabawy.", "breed_siberian"),
    BreedInfo("Kot birmański", "Pochodzenie: Birma / Mjanma. Półdługa, jedwabista sierść, niebieskie oczy i charakterystyczne białe „rękawiczki”. Zwykle łagodny i towarzyski. Czesanie kilka razy w tygodniu pomaga utrzymać sierść w dobrej kondycji.", "breed_birman"),
    BreedInfo("Kot burmski", "Pochodzenie: Mjanma. Średniej wielkości, muskularny kot o krótkiej, satynowej sierści. Często bardzo kontaktowy, ciekawski i energiczny. Potrzebuje codziennej zabawy i obecności człowieka.", "breed_burmese"),
    BreedInfo("Kot orientalny krótkowłosy", "Pochodzenie: Wielka Brytania. Smukły kot o dużych uszach, klinowatej głowie i krótkiej sierści. Inteligentny, rozmowny i aktywny. Wymaga zajęć, zabawy i kontaktu z domownikami.", "breed_oriental"),
    BreedInfo("Kot balijski", "Pochodzenie: USA. Smukły kot typu syjamskiego z półdługą, jedwabistą sierścią i niebieskimi oczami. Zwykle inteligentny i rozmowny. Potrzebuje towarzystwa i codziennej aktywności.", "breed_balinese"),
    BreedInfo("Kot somalijski", "Pochodzenie: Rozwój rasy w USA. Długowłosa odmiana typu abisyńskiego, z puszystym ogonem i cieniowaną sierścią. Żywiołowy, ciekawski i zwinny. Lubi wspinanie oraz zabawki logiczne.", "breed_somali"),
    BreedInfo("Kot korat", "Pochodzenie: Tajlandia. Średniej wielkości kot o srebrzystoniebieskiej sierści, zielonych oczach i sercowatej głowie. Zwykle mocno przywiązuje się do opiekuna i lubi spokojne, stabilne otoczenie.", "breed_korat"),
    BreedInfo("Kot singapurski", "Pochodzenie: Singapur. Jedna z najmniejszych ras, o delikatnej budowie i krótkiej sierści z cieniowaniem. Ciekawski, wesoły i towarzyski. Zapewnij mu bezpieczne miejsca do zabawy i wspinania.", "breed_singapura"),
    BreedInfo("Kot devon rex", "Pochodzenie: Wielka Brytania. Ma duże uszy, krótką falistą sierść i smukłą sylwetkę. Zwykle figlarny, inteligentny i bardzo kontaktowy. Wymaga delikatnej pielęgnacji skóry i uszu.", "breed_devon_rex"),
    BreedInfo("Kot cornish rex", "Pochodzenie: Wielka Brytania. Smukły, atletyczny kot z krótką, falistą sierścią. Energiczny i ciekawski, często lubi ciepło oraz kontakt z ludźmi. Potrzebuje aktywnej zabawy i delikatnej pielęgnacji.", "breed_cornish_rex"),
    BreedInfo("Kot amerykański krótkowłosy", "Pochodzenie: USA. Mocny, proporcjonalny kot o krótkiej sierści i wielu umaszczeniach. Zwykle zrównoważony i łatwy w codziennym życiu. Regularna zabawa i kontrola wagi pomagają utrzymać dobrą kondycję.", "breed_american_shorthair"),
    BreedInfo("Kot amerykański szorstkowłosy", "Pochodzenie: USA. Rasa o charakterystycznej, sprężystej i szorstkiej w dotyku sierści. Zwykle przyjazny i ciekawski. Pielęgnuj sierść delikatnie, aby nie uszkodzić jej struktury.", "breed_american_wirehair"),
    BreedInfo("Kot egipski mau", "Pochodzenie: Egipt / rozwój rasy w USA. Atletyczny kot z naturalnie wyglądającymi cętkami i często zielonymi oczami. Szybki, czujny i aktywny. Potrzebuje ruchu, zabaw łowieckich i bezpiecznej przestrzeni.", "breed_egyptian_mau"),
    BreedInfo("Kot ocicat", "Pochodzenie: USA. Krótka sierść z wyraźnymi cętkami i muskularna sylwetka. Towarzyski, inteligentny i energiczny. Lubi trening, zabawki i interakcje z rodziną.", "breed_ocicat"),
    BreedInfo("Kot savannah", "Pochodzenie: USA. Wysoki, smukły kot o cętkowanej sierści, powstały z udziałem serwala w przodkach. Bardzo aktywny i wymagający. Przed zakupem sprawdź lokalne przepisy, potrzeby behawioralne i warunki utrzymania.", "breed_savannah"),
    BreedInfo("Kot chausie", "Pochodzenie: USA. Duży, atletyczny kot wywodzący się z krzyżowania kotów domowych z kotem błotnym w odległych pokoleniach. Aktywny i ciekawski, potrzebuje dużo ruchu oraz doświadczonej opieki.", "breed_chausie"),
    BreedInfo("Kot manx", "Pochodzenie: Wyspa Man. Znany z bardzo krótkiego lub nieobecnego ogona. Mocny, zaokrąglony kot, zwykle przywiązany do rodziny. Gen bezogonowości może wiązać się z problemami kręgosłupa, dlatego ważna jest ocena zdrowia.", "breed_manx"),
    BreedInfo("Kot japoński bobtail", "Pochodzenie: Japonia. Rozpoznawalny po krótkim, pomponowatym ogonie. Smukły i aktywny, często komunikatywny. Lubi zabawę i kontakt z domownikami.", "breed_japanese_bobtail"),
    BreedInfo("Kot amerykański bobtail", "Pochodzenie: USA. Mocny kot z naturalnie krótkim ogonem i często półdługą sierścią. Zwykle przyjazny i inteligentny. Zapewnij mu ruch, drapaki i regularną pielęgnację.", "breed_american_bobtail"),
    BreedInfo("Kot turecki van", "Pochodzenie: Turcja. Półdługa, wodoodporna sierść, często białe ciało z barwnymi znaczeniami na głowie i ogonie. Aktywny i ciekawski; niektóre osobniki chętnie bawią się wodą.", "breed_turkish_van"),
    BreedInfo("Kot angora turecka", "Pochodzenie: Turcja. Elegancki kot o delikatnej budowie i jedwabistej półdługiej sierści. Zwykle żywy, inteligentny i towarzyski. Regularne czesanie utrzymuje sierść w dobrej kondycji.", "breed_turkish_angora"),
    BreedInfo("Kot chartreux (kartuski)", "Pochodzenie: Francja. Mocny kot o niebieskoszarej, wełnistej sierści i miedzianych lub złotych oczach. Zwykle spokojny i cichy, ale lubi zabawę oraz kontakt z rodziną.", "breed_chartreux"),
    BreedInfo("Kot havana brown", "Pochodzenie: Wielka Brytania. Średniej wielkości kot o jednolicie czekoladowej sierści i zielonych oczach. Ciekawski i kontaktowy. Krótka sierść wymaga niewielkiej pielęgnacji.", "breed_havana_brown"),
    BreedInfo("Kot tonkijski", "Pochodzenie: Kanada / USA. Kot średniej wielkości o krótkiej sierści i charakterystycznym umaszczeniu pośrednim między burmskim a syjamskim. Towarzyski, aktywny i inteligentny.", "breed_tonkinese"),
    BreedInfo("Kot snowshoe", "Pochodzenie: USA. Kot o umaszczeniu point, często z białymi łapami i niebieskimi oczami. Zwykle przyjazny i aktywny. Potrzebuje zabawy, kontaktu i regularnej pielęgnacji krótkiej sierści.", "breed_snowshoe"),
    BreedInfo("Kot laPerm", "Pochodzenie: USA. Rozpoznawalny po miękkiej, kręconej sierści. Zwykle przyjazny i ciekawski. Czesz delikatnie, by nie rozprostować loków i nie uszkodzić włosa.", "breed_laperm"),
    BreedInfo("Kot selkirk rex", "Pochodzenie: USA. Mocniejsza budowa i charakterystyczna kręcona sierść, zarówno krótka, jak i długa. Zwykle cierpliwy i łagodny. Wymaga regularnej, delikatnej pielęgnacji futra.", "breed_selkirk_rex"),
    BreedInfo("Kot peterbald", "Pochodzenie: Rosja. Smukły kot o dużych uszach; może mieć różny stopień owłosienia. Towarzyski i energiczny. Skóra wymaga ochrony i odpowiedniej pielęgnacji, zależnie od typu sierści.", "breed_peterbald"),
    BreedInfo("Kot don sphynx", "Pochodzenie: Rosja. Rasa bezwłosa lub z niewielką ilością sierści, o muskularnej sylwetce. Zwykle ciepłolubny i kontaktowy. Wymaga pielęgnacji skóry oraz ochrony przed chłodem i słońcem.", "breed_donskoy"),
    BreedInfo("Kot lykoi", "Pochodzenie: USA. Rzadka rasa o częściowym owłosieniu i charakterystycznym wyglądzie przypominającym wilkołaka. Ciekawski i aktywny. Skóra i sierść wymagają łagodnej pielęgnacji.", "breed_lykoi"),
    BreedInfo("Kot neva masquerade", "Pochodzenie: Rosja. Odmiana syberyjska o umaszczeniu point i niebieskich oczach. Półdługa, gęsta sierść wymaga regularnego czesania. Zwykle aktywny i przyjazny.", "breed_neva_masquerade"),
    BreedInfo("Kot bambino", "Pochodzenie: USA. Krótkonożna, zwykle bezwłosa rasa eksperymentalna. Budzi zastrzeżenia dobrostanowe ze względu na celowe łączenie cech mogących ograniczać ruch i zdrowie. Nie jest polecana jako wybór hodowlany.", "breed_bambino"),
    BreedInfo("Kot toyger", "Pochodzenie: USA. Kot o pręgowaniu przypominającym umaszczenie tygrysa, ale o domowym pochodzeniu. Zwykle ciekawski i aktywny. Potrzebuje zabawy, drapaków i kontaktu z opiekunem.", "breed_toyger")
)

private const val REMINDER_CHANNEL_ID = "koci_swiat_reminders"
private fun reminderTime(date: String, time: String): Long? = try {
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).apply { isLenient = false }.parse("$date $time")?.time
} catch (_: Exception) { null }
private fun reminderLeadLabel(minutes: Int): String = when (minutes) {
    10080 -> "1 tydzień przed"
    1440 -> "1 dzień przed"
    60 -> "1 godzinę przed"
    0 -> "w chwili terminu"
    else -> "$minutes min przed"
}
private fun scheduleCatReminder(context: Context, reminderId: Long, catName: String, kind: String, title: String, date: String, time: String, leadMinutes: Int) {
    val eventTime = reminderTime(date, time) ?: return
    val triggerAt = eventTime - leadMinutes * 60_000L
    val intent = Intent(context, ReminderReceiver::class.java).apply {
        action = "pl.kociswiat.app.REMINDER_$reminderId"
        putExtra("reminder_id", reminderId.toInt()); putExtra("cat_name", catName)
        putExtra("kind", kind); putExtra("title", title); putExtra("event_date", date); putExtra("event_time", time)
    }
    val pending = PendingIntent.getBroadcast(context, reminderId.toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    if (triggerAt <= System.currentTimeMillis()) {
        alarm.cancel(pending)
        return
    }
    // Exact alarms are used only when Android allows them; otherwise keep a Doze-aware fallback.
    try {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarm.canScheduleExactAlarms()) {
            alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        } else {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }
    } catch (_: SecurityException) {
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
    }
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
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        CatDatabase(context).reminders().forEach { r ->
            scheduleCatReminder(context, r.id, r.catName, r.kind, r.title, r.date, r.time, r.leadMinutes)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KociSwiat(db: CatDatabase) {
    var cats by remember { mutableStateOf(db.cats()) }
    var selected by remember { mutableStateOf<Cat?>(null) }
    var add by remember { mutableStateOf(false) }
    var entry by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf("Start") }
    var breedSearch by remember { mutableStateOf("") }
    var expandedBreed by remember { mutableStateOf<String?>(null) }
    var settingsOpen by remember { mutableStateOf(false) }
    var aboutOpen by remember { mutableStateOf(false) }
    var reminderCat by remember { mutableStateOf<Cat?>(null) }
    var reminders by remember { mutableStateOf(db.reminders()) }
    val appContext = androidx.compose.ui.platform.LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        appContext.getSharedPreferences("koci_swiat_settings", Context.MODE_PRIVATE)
            .edit().putBoolean("notifications_permission_granted", granted).apply()
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) {
            val prefs = appContext.getSharedPreferences("koci_swiat_settings", Context.MODE_PRIVATE)
            val alreadyAsked = prefs.getBoolean("notifications_permission_requested", false)
            val granted = ContextCompat.checkSelfPermission(
                appContext, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted && !alreadyAsked) {
                prefs.edit().putBoolean("notifications_permission_requested", true).apply()
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        // Restore pending reminders when the app is opened after an update or a stopped process.
        db.reminders().forEach { r ->
            scheduleCatReminder(appContext, r.id, r.catName, r.kind, r.title, r.date, r.time, r.leadMinutes)
        }
    }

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
        topBar = { if (tab != "Start") {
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
                val items = listOf("Start", "Koty", "Karmienie", "Waga", "Więcej")
                val labels = items
                val icons = listOf(Icons.Filled.Home, Icons.Filled.Pets, Icons.Filled.Restaurant, Icons.Filled.MonitorWeight, Icons.Filled.MoreHoriz)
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
            if (tab == "Start") {
                item {
                    val heroId = appContext.resources.getIdentifier("breed_maine_coon", "drawable", appContext.packageName)
                    BoxWithConstraints(Modifier.fillMaxWidth().heightIn(min = 560.dp, max = 760.dp)) {
                        val heroHeight = maxHeight * 0.43f
                        Box(Modifier.fillMaxWidth().height(heroHeight).clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))) {
                            if (heroId != 0) {
                                Image(bitmap = BitmapFactory.decodeResource(appContext.resources, heroId)!!.asImageBitmap(),
                                    contentDescription = "Kot na stronie głównej", modifier = Modifier.fillMaxSize(),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                            } else Box(Modifier.fillMaxSize().background(Color(0xFF382517)))
                            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.20f)))
                            Row(Modifier.align(Alignment.TopStart).padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(42.dp).background(Orange, CircleShape), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Pets, contentDescription = null, tint = Color.Black, modifier = Modifier.size(27.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Text("Koci Świat", color = Color.White, fontWeight = FontWeight.Black, style = MaterialTheme.typography.headlineSmall)
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { settingsOpen = true }) { Icon(Icons.Filled.Settings, contentDescription = "Ustawienia", tint = Color.White) }
                            }
                            Text("Twój pomocnik w opiece nad kotem", color = Color.White,
                                modifier = Modifier.align(Alignment.BottomStart).padding(17.dp),
                                style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                        }
                        Column(Modifier.fillMaxWidth().padding(top = heroHeight - 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    HomeTile("Moje koty", "🐈", Modifier.weight(1f).height(82.dp)) { tab = "Koty" }
                                    HomeTile("Karmienie", "🥣", Modifier.weight(1f).height(82.dp)) { tab = "Karmienie" }
                                    HomeTile("Waga", "⚖️", Modifier.weight(1f).height(82.dp)) { tab = "Waga" }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    HomeTile("Zdrowie", "💗", Modifier.weight(1f).height(82.dp)) { tab = "Zdrowie" }
                                    HomeTile("Przypomnienia", "🔔", Modifier.weight(1f).height(82.dp)) { tab = "Przypomnienia" }
                                    HomeTile("Rasy kotów", "🐾", Modifier.weight(1f).height(82.dp)) { tab = "Rasy" }
                                }
                            }
                            Box(Modifier.fillMaxWidth().height(112.dp).clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF160E09)), contentAlignment = Alignment.BottomEnd) {
                                Text("🐈", modifier = Modifier.padding(end = 34.dp, bottom = 8.dp), fontSize = 74.sp)
                                Text("KOCI ŚWIAT", modifier = Modifier.align(Alignment.BottomStart).padding(14.dp),
                                    color = Orange, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            } else {
                item { Text(when(tab) {
                    "Koty" -> "Moje koty"; "Karmienie" -> "Karmienie"; "Waga" -> "Waga"
                    "Więcej" -> "Więcej"; "Zdrowie" -> "Zdrowie"; "Przypomnienia" -> "Przypomnienia"
                    "Historia" -> "Historia"; else -> "Rasy kotów"
                }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            }
            if (tab != "Start") {
                item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tile("MOJE KOTY", cats.size.toString(), "🐾", Modifier.weight(1f))
                    Tile("Z WAGĄ", cats.count { it.weight.isNotBlank() }.toString(), "⚖️", Modifier.weight(1f))
                    Tile("OFFLINE", "TAK", "📱", Modifier.weight(1f))
                } }
                item { Text(when(tab) {
                    "Koty" -> "Twoje koty"; "Opieka" -> "Centrum opieki"
                    "Historia" -> "Historia"; "Rasy" -> "Katalog ras kotów"
                    else -> tab
                }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            }

            when (tab) {
                "Start" -> { }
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
                "Karmienie" -> {
                    if (cats.isEmpty()) item { InfoCard("Dodaj kota", "Utwórz profil kota, aby zapisywać karmienie.") }
                    items(cats, key = { "feeding-${it.id}" }) { cat ->
                        val feed = db.history(cat.id).filter { it.startsWith("Karmienie:") }
                        Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CatPhoto(cat.photoPath, Modifier.size(52.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Text(cat.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    Button(onClick = { selected = cat; entry = true }, colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Color.Black)) { Text("Dodaj wpis") }
                                }
                                if (feed.isEmpty()) Text("Brak zapisanych karmień", color = Muted)
                                else feed.take(4).forEach { Text(it, color = Muted) }
                            }
                        }
                    }
                }
                "Waga" -> {
                    if (cats.isEmpty()) item { InfoCard("Dodaj kota", "Utwórz profil, aby zapisywać pomiary wagi.") }
                    items(cats, key = { "weight-${it.id}" }) { cat ->
                        val weights = db.weightHistory(cat.id)
                        Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CatPhoto(cat.photoPath, Modifier.size(52.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(cat.name, fontWeight = FontWeight.Bold)
                                        Text(if (cat.weight.isBlank()) "Brak pomiaru" else cat.weight, color = Orange)
                                    }
                                    Button(onClick = { selected = cat; entry = true }, colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Color.Black)) { Text("Dodaj pomiar") }
                                }
                                if (weights.size > 1) WeightChart(weights)
                            }
                        }
                    }
                }
                "Więcej" -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            MoreTile("Zdrowie", "Notatki zdrowotne i profilaktyka") { tab = "Zdrowie" }
                            MoreTile("Przypomnienia", "Wizyty u weterynarza i szczepienia") { tab = "Przypomnienia" }
                            MoreTile("Rasy kotów", "Zdjęcia i opisy ras") { tab = "Rasy" }
                            MoreTile("Historia", "Wszystkie zapisane wpisy") { tab = "Historia" }
                            MoreTile("Ustawienia", "Wygląd i wielkość czcionki") { settingsOpen = true }
                        }
                    }
                }
                "Zdrowie" -> {
                    item { InfoCard("Zdrowie kota", "Zapisuj informacje o zdrowiu i dodawaj terminy wizyt oraz szczepień.") }
                    item { Button(onClick = { tab = "Przypomnienia" }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Color.Black)) { Text("Wizyty i szczepienia") } }
                    items(cats, key = { "health-${it.id}" }) { cat ->
                        val health = db.history(cat.id).filter { it.startsWith("Zdrowie:") }
                        Card(colors = CardDefaults.cardColors(containerColor = CardBg)) {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Text(cat.name, fontWeight = FontWeight.Bold)
                                if (health.isEmpty()) Text("Brak notatek zdrowotnych", color = Muted)
                                else health.forEach { Text(it, color = Muted) }
                                TextButton(onClick = { selected = cat; entry = true }) { Text("Dodaj notatkę", color = Orange) }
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
                                    Text("Powiadomienie: " + reminderLeadLabel(r.leadMinutes), color = Muted, style = MaterialTheme.typography.labelSmall)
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
                "Rasy" -> {
                    item {
                        OutlinedTextField(value = breedSearch, onValueChange = { breedSearch = it },
                            modifier = Modifier.fillMaxWidth(), label = { Text("Szukaj rasy") }, singleLine = true)
                    }
                    items(breedList.filter { it.name.contains(breedSearch, ignoreCase = true) && appContext.resources.getIdentifier(it.imageName, "drawable", appContext.packageName) != 0 }.chunked(2)) { pair ->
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
        shape = RoundedCornerShape(28.dp),
        containerColor = CardBg,
        titleContentColor = Orange,
        textContentColor = MainText,
        tonalElevation = 12.dp,
        
        onDismissRequest = onDismiss,
        title = { Text("Ustawienia aplikacji") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Motyw", fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf("Ciemny", "Jasny", "Pomarańczowy").forEach { option ->
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .background(if (theme == option) Orange.copy(alpha = 0.13f) else Color.Transparent, RoundedCornerShape(14.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = theme == option, onClick = { onTheme(option) })
                            Text(option, color = if (theme == option) Orange else MainText,
                                fontWeight = if (theme == option) FontWeight.SemiBold else FontWeight.Normal)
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
        shape = RoundedCornerShape(28.dp),
        containerColor = CardBg,
        titleContentColor = Orange,
        textContentColor = MainText,
        tonalElevation = 12.dp,
        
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
    var datePickerOpen by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()
    AlertDialog(
        shape = RoundedCornerShape(28.dp), containerColor = CardBg,
        titleContentColor = Orange, textContentColor = MainText, tonalElevation = 12.dp,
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
                OutlinedTextField(value = title, onValueChange = { title = it },
                    label = { Text("Opis terminu") }, placeholder = { Text("Np. szczepienie przypominające") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = date, onValueChange = {}, readOnly = true,
                    label = { Text("Data wizyty") }, placeholder = { Text("Wybierz dzień z kalendarza") },
                    trailingIcon = { IconButton(onClick = { datePickerOpen = true }) { Icon(Icons.Filled.History, contentDescription = "Otwórz kalendarz", tint = Orange) } },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = time, onValueChange = { input -> time = input.filter { it.isDigit() || it == ':' }.take(5) },
                    label = { Text("Godzina") }, placeholder = { Text("10:00") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Kiedy przypomnieć?", fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    listOf("Tydzień wcześniej" to 10080, "Dzień wcześniej" to 1440, "Godzinę wcześniej" to 60, "W chwili terminu" to 0).forEach { (label, minutes) ->
                        Row(verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().background(if (lead == minutes) Orange.copy(alpha = 0.10f) else Color.Transparent, RoundedCornerShape(12.dp)).padding(horizontal = 8.dp)) {
                            RadioButton(selected = lead == minutes, onClick = { lead = minutes })
                            Text(label, color = if (lead == minutes) Orange else MainText, fontWeight = if (lead == minutes) FontWeight.SemiBold else FontWeight.Normal)
                        }
                    }
                }
                Text("Włącz powiadomienia aplikacji w telefonie, aby otrzymywać przypomnienia.", color = Muted, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(enabled = title.isNotBlank() && date.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) && time.matches(Regex("\\d{2}:\\d{2}")),
                onClick = { onSave(kind, title.trim(), date, time, lead) }) { Text("Zapisz termin") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Anuluj") } }
    )
    if (datePickerOpen) {
        DatePickerDialog(
            onDismissRequest = { datePickerOpen = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        date = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.format(java.util.Date(millis))
                    }
                    datePickerOpen = false
                }) { Text("Wybierz", color = Orange) }
            },
            dismissButton = { TextButton(onClick = { datePickerOpen = false }) { Text("Anuluj") } }
        ) { DatePicker(state = datePickerState, showModeToggle = false) }
    }
}

@Composable
private fun BreedPhoto(imageName: String, modifier: Modifier = Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val resId = remember(imageName) { context.resources.getIdentifier(imageName, "drawable", context.packageName) }
    if (resId != 0) {
        val bitmap = remember(resId) { BitmapFactory.decodeResource(context.resources, resId)?.asImageBitmap() }
        if (bitmap != null) {
            Image(bitmap = bitmap, contentDescription = "Zdjęcie rasy kota", modifier = modifier,
                contentScale = androidx.compose.ui.layout.ContentScale.Fit)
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
private fun HomeTile(title: String, emoji: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = modifier.height(94.dp), colors = CardDefaults.cardColors(containerColor = CardBg),
        shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Orange.copy(alpha = 0.55f))) {
        Column(Modifier.fillMaxSize().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(emoji, style = MaterialTheme.typography.headlineSmall)
            Text(title, color = MainText, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun MoreTile(title: String, subtitle: String, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = CardBg),
        shape = RoundedCornerShape(14.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Orange.copy(alpha = 0.28f))) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = MainText, fontWeight = FontWeight.Bold)
                Text(subtitle, color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            Text("›", color = Orange, style = MaterialTheme.typography.headlineSmall)
        }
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
    var name by remember { mutableStateOf("") }
    var breed by remember { mutableStateOf("") }
    var birth by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var birthPickerOpen by remember { mutableStateOf(false) }
    val birthPickerState = rememberDatePickerState()
    AlertDialog(
        shape = RoundedCornerShape(28.dp), containerColor = CardBg,
        titleContentColor = Orange, textContentColor = MainText, tonalElevation = 12.dp,
        onDismissRequest = onDismiss,
        title = { Text("Dodaj swojego kota") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Podstawowe informacje", color = Orange, fontWeight = FontWeight.Bold)
                OutlinedTextField(name,{name=it},label={Text("Jak ma na imię? *")},placeholder={Text("Np. Miś")},singleLine=true, modifier=Modifier.fillMaxWidth())
                OutlinedTextField(breed,{breed=it},label={Text("Rasa kota")},placeholder={Text("Np. Maine Coon lub dachowiec")},singleLine=true, modifier=Modifier.fillMaxWidth())
                OutlinedTextField(
                    birth, onValueChange = {}, readOnly = true,
                    label = { Text("Data urodzenia") }, placeholder = { Text("Wybierz datę z kalendarza") },
                    trailingIcon = { IconButton(onClick = { birthPickerOpen = true }) { Icon(Icons.Filled.History, contentDescription = "Wybierz datę", tint = Orange) } },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Poznajmy Twojego kota", color = Orange, fontWeight = FontWeight.Bold)
                OutlinedTextField(notes,{notes=it},label={Text("Opis, charakter i ulubione rzeczy")},
                    placeholder={Text("Jaki ma charakter? Co lubi? Na co uważać?")},
                    minLines=3, modifier=Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(enabled=name.isNotBlank(),onClick={onSave(name.trim(),breed,birth,notes)}) { Text("Zapisz") } },
        dismissButton = { TextButton(onClick=onDismiss) { Text("Anuluj") } }
    )
    if (birthPickerOpen) {
        DatePickerDialog(
            onDismissRequest = { birthPickerOpen = false },
            confirmButton = {
                TextButton(onClick = {
                    birthPickerState.selectedDateMillis?.let { millis ->
                        birth = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.format(java.util.Date(millis))
                    }
                    birthPickerOpen = false
                }) { Text("Wybierz", color = Orange) }
            },
            dismissButton = { TextButton(onClick = { birthPickerOpen = false }) { Text("Anuluj") } }
        ) { DatePicker(state = birthPickerState, showModeToggle = false) }
    }
}

@Composable
fun EntryDialog(onDismiss: () -> Unit, onSave: (String,String) -> Unit) {
    var kind by remember { mutableStateOf("Waga") }; var value by remember { mutableStateOf("") }
    AlertDialog(
        shape = RoundedCornerShape(28.dp),
        containerColor = CardBg,
        titleContentColor = Orange,
        textContentColor = MainText,
        tonalElevation = 12.dp,
        onDismissRequest=onDismiss,title={Text("Nowy wpis")},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text("Wybierz kategorię", color = Orange, fontWeight = FontWeight.Bold)
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf("Waga","Karmienie","Zdrowie").forEach { label ->
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .background(if (kind == label) Orange.copy(alpha = 0.12f) else CardBg, RoundedCornerShape(13.dp))
                            .padding(horizontal = 9.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = kind == label, onClick = { kind = label })
                        Text(label, color = if (kind == label) Orange else MainText,
                            fontWeight = if (kind == label) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
            OutlinedTextField(value,{value=it},label={Text(if(kind=="Waga") "Waga (np. 4,2 kg)" else "Opis wpisu")})
        }
    },confirmButton={TextButton(enabled=value.isNotBlank(),onClick={onSave(kind,value.trim())}){Text("Zapisz")}},
        dismissButton={TextButton(onClick=onDismiss){Text("Anuluj")}})
}
