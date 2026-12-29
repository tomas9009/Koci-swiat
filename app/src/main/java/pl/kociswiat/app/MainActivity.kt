package pl.kociswiat.app

import android.net.Uri
import android.os.Bundle
import android.widget.ImageView
import android.graphics.BitmapFactory
import android.util.Base64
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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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

private data class BreedInfo(val name: String, val description: String, val imageIndex: Int)

private val breedList = listOf(
    BreedInfo("Kot europejski krótkowłosy", "Zwykle odporny i łatwy w pielęgnacji. Występuje w wielu umaszczeniach.", 0),
    BreedInfo("Maine Coon", "Duży, łagodny kot o półdługiej sierści. Wymaga regularnego czesania.", 1),
    BreedInfo("Kot brytyjski krótkowłosy", "Spokojny, niezależny kot o gęstej sierści i mocnej budowie.", 2),
    BreedInfo("Ragdoll", "Towarzyski i łagodny kot o półdługiej sierści.", 3),
    BreedInfo("Syjamski", "Aktywny, rozmowny i bardzo kontaktowy kot.", 4),
    BreedInfo("Perski", "Spokojny kot z długą sierścią. Wymaga częstej pielęgnacji.", 5),
    BreedInfo("Norweski leśny", "Silny kot o gęstej sierści. Lubi wspinaczkę.", 6),
    BreedInfo("Sfinks", "Kot bezwłosy, wymagający regularnej pielęgnacji skóry.", 7),
    BreedInfo("Bengalski", "Energiczny i ciekawski kot o cętkowanym umaszczeniu.", 8),
    BreedInfo("Abisyński", "Zwinny, aktywny kot o krótkiej sierści.", 9)
)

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
        topBar = { TopAppBar(title = { Column {
            Text("KOCI-ŚWIAT", fontWeight = FontWeight.Black)
            Text("TWÓJ KOCI PAMIĘTNIK", color = Muted, style = MaterialTheme.typography.labelSmall)
        } }, actions = {
                TextButton(onClick = { settingsOpen = true }) { Text("⚙ Ustawienia", color = Orange) }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Bg, titleContentColor = Color.White)) },
        floatingActionButton = {
            if (tab == "Koty") FloatingActionButton(onClick = { add = true },
                containerColor = Orange, contentColor = Color.Black) { Text("+", style = MaterialTheme.typography.headlineMedium) }
        },
        bottomBar = { NavigationBar(containerColor = CardBg) {
            listOf("Koty", "Opieka", "Historia", "Rasy").forEach { t ->
                NavigationBarItem(selected = tab == t, onClick = { tab = t },
                    icon = { Text(when(t) { "Koty" -> "🐈"; "Opieka" -> "🧡"; "Historia" -> "📋"; else -> "📚" }) },
                    label = { Text(t) },
                    colors = NavigationBarItemDefaults.colors(selectedIconColor = Orange, selectedTextColor = Orange,
                        indicatorColor = Color(0xFF49301B), unselectedTextColor = Muted))
            }
        } }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF382517)),
                    shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("WITAJ W KOCI-ŚWIECIE", color = Orange, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(7.dp))
                            Text("Dbaj o swojego\nmruczka każdego dnia.", fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(6.dp))
                            Text("Wszystko o Twoich kotach w jednym miejscu.", color = Muted)
                        }
                        Box(Modifier.size(68.dp).background(Color(0xFF59391F), CircleShape),
                            contentAlignment = Alignment.Center) { Text("🐈", style = MaterialTheme.typography.displaySmall) }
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
                    items(breedList.filter { it.name.contains(breedSearch, ignoreCase = true) }) { breed ->
                        Card(onClick = { expandedBreed = if (expandedBreed == breed.name) null else breed.name },
                            colors = CardDefaults.cardColors(containerColor = CardBg)) {
                            Column(Modifier.padding(15.dp)) {
                                BreedPhoto(breed.imageIndex, Modifier.fillMaxWidth().height(150.dp))
                                Spacer(Modifier.height(9.dp))
                                Text(breed.name, fontWeight = FontWeight.Bold, color = Orange)
                                if (expandedBreed == breed.name) {
                                    Spacer(Modifier.height(7.dp))
                                    Text(breed.description, color = Muted)
                                } else Text("Dotknij, aby przeczytać opis", color = Muted)
                            }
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
        onDismiss = { settingsOpen = false }
    )
    if (add) AddCatDialog({ add = false }) { n,b,d,note -> db.addCat(n,b,d,note); refresh(); add = false }
    if (entry && selected != null) EntryDialog({ entry = false }) { kind,value ->
        selected?.let { db.addEntry(it.id,kind,value) }; refresh(); entry = false
    }
}



@Composable
private fun SettingsDialog(theme: String, fontScale: Float, onTheme: (String) -> Unit,
                           onFontScale: (Float) -> Unit, onDismiss: () -> Unit) {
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
        confirmButton = { TextButton(onClick = onDismiss) { Text("Gotowe") } }
    )
}

@Composable
private fun BreedPhoto(index: Int, modifier: Modifier = Modifier) {
    val bitmap = remember(index) {
        val bytes = Base64.decode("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", Base64.DEFAULT)
        val sheet = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        val cellW = sheet.width / 5
        val cellH = sheet.height / 2
        android.graphics.Bitmap.createBitmap(sheet, (index % 5) * cellW, (index / 5) * cellH, cellW, cellH).asImageBitmap()
    }
    Image(bitmap = bitmap, contentDescription = "Zdjęcie rasy kota", modifier = modifier, contentScale = androidx.compose.ui.layout.ContentScale.Crop)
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
        shape = RoundedCornerShape(15.dp)) {
        Column(Modifier.fillMaxWidth().padding(9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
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
