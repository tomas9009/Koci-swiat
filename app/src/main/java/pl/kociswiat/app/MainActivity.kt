package pl.kociswiat.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val Bg = Color(0xFF101010)
private val CardBg = Color(0xFF202020)
private val Orange = Color(0xFFFF8A24)
private val Muted = Color(0xFFBDBDBD)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = CatDatabase(this)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Orange, secondary = Orange,
                background = Bg, surface = CardBg, onSurface = Color.White)) {
                KociSwiat(db)
            }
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
    var tab by remember { mutableStateOf("Koty") }
    fun refresh() { cats = db.cats(); selected = selected?.let { old -> cats.firstOrNull { it.id == old.id } } }

    Scaffold(
        containerColor = Bg,
        topBar = { TopAppBar(title = { Column {
            Text("KOCI-ŚWIAT", fontWeight = FontWeight.Black)
            Text("TWÓJ KOCI PAMIĘTNIK", color = Muted, style = MaterialTheme.typography.labelSmall)
        } }, actions = { Text("🐾", modifier = Modifier.padding(end = 18.dp)) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Bg, titleContentColor = Color.White)) },
        floatingActionButton = { FloatingActionButton(onClick = { if (tab == "Koty") add = true else if (selected != null) entry = true },
            containerColor = Orange, contentColor = Color.Black) { Text("+", style = MaterialTheme.typography.headlineMedium) } },
        bottomBar = { NavigationBar(containerColor = CardBg) {
            listOf("Koty", "Opieka", "Historia").forEach { t ->
                NavigationBarItem(selected = tab == t, onClick = { tab = t },
                    icon = { Text(when(t) { "Koty" -> "🐈"; "Opieka" -> "🧡"; else -> "📋" }) },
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
            item { Text(when(tab) { "Koty" -> "Twoje koty"; "Opieka" -> "Centrum opieki"; else -> "Historia" },
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }

            if (tab == "Koty") {
                if (cats.isEmpty()) item { InfoCard("Nie masz jeszcze kotów", "Naciśnij +, aby dodać pierwszego mruczka.") }
                items(cats, key = { it.id }) { cat ->
                    Card(onClick = { selected = if (selected?.id == cat.id) null else cat },
                        colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(18.dp)) {
                        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(55.dp).background(Color(0xFF49301B), CircleShape),
                                contentAlignment = Alignment.Center) { Text("🐈", style = MaterialTheme.typography.headlineMedium) }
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
                            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Text("PROFIL KOTA", color = Orange, fontWeight = FontWeight.Bold)
                                if (cat.birth.isNotBlank()) Text("Data urodzenia: ${cat.birth}")
                                if (cat.notes.isNotBlank()) Text(cat.notes, color = Muted)
                                Button(onClick = { entry = true }) { Text("Dodaj wpis") }
                                Text("Historia", fontWeight = FontWeight.Bold)
                                val history = db.history(cat.id)
                                if (history.isEmpty()) Text("Brak wpisów", color = Muted)
                                history.forEach { Text("• $it", color = Muted) }
                            }
                        }
                    }
                }
            } else if (tab == "Opieka") {
                item { InfoCard("Codzienna opieka", "Wybierz kota w zakładce Koty i dodaj wpis dotyczący wagi, karmienia lub zdrowia. Przypomnienia dodamy w następnym etapie.") }
                items(cats, key = { "care-${it.id}" }) { cat ->
                    Card(colors = CardDefaults.cardColors(containerColor = CardBg)) {
                        Column(Modifier.padding(14.dp)) {
                            Text(cat.name, fontWeight = FontWeight.Bold)
                            Text(if (cat.weight.isBlank()) "Brak pomiaru wagi" else "Ostatnia waga: ${cat.weight}", color = Muted)
                            TextButton(onClick = { selected = cat; tab = "Koty"; entry = true }) { Text("Dodaj wpis", color = Orange) }
                        }
                    }
                }
            } else {
                val rows = cats.flatMap { c -> db.history(c.id).map { c.name to it } }
                if (rows.isEmpty()) item { InfoCard("Historia jest pusta", "Dodane pomiary i notatki pojawią się tutaj.") }
                items(rows) { (name, value) ->
                    Card(colors = CardDefaults.cardColors(containerColor = CardBg)) {
                        Column(Modifier.padding(14.dp)) { Text(name, color = Orange, fontWeight = FontWeight.Bold); Text(value, color = Muted) }
                    }
                }
            }
        }
    }
    if (add) AddCatDialog({ add = false }) { n,b,d,note -> db.addCat(n,b,d,note); refresh(); add = false }
    if (entry && selected != null) EntryDialog({ entry = false }) { kind,value ->
        selected?.let { db.addEntry(it.id,kind,value) }; refresh(); entry = false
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


