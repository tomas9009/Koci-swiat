package pl.kociswiat.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = CatDatabase(this)
        setContent { MaterialTheme { KociSwiat(db) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KociSwiat(db: CatDatabase) {
    var cats by remember { mutableStateOf(db.cats()) }
    var selected by remember { mutableStateOf<Cat?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var showEntry by remember { mutableStateOf(false) }
    fun refresh() { cats = db.cats(); selected = selected?.let { s -> cats.firstOrNull { it.id == s.id } } }
    Scaffold(topBar = { TopAppBar(title = { Text("🐾 Koci-świat") }) }, floatingActionButton = {
        FloatingActionButton(onClick = { showAdd = true }) { Text("+") }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Text("Twoje koty", style = MaterialTheme.typography.headlineSmall)
            Text("Aplikacja działa lokalnie — bez konta i internetu.")
            Spacer(Modifier.height(12.dp))
            if (cats.isEmpty()) Text("Nie masz jeszcze kotów. Dodaj pierwszego przyciskiem +.")
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(cats, key = { it.id }) { cat ->
                    ElevatedCard(onClick = { selected = cat }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Text(cat.name, style = MaterialTheme.typography.titleLarge)
                            if (cat.breed.isNotBlank()) Text(cat.breed)
                            Text(if (cat.weight.isBlank()) "Ostatnia waga: brak danych" else "Ostatnia waga: ${cat.weight}")
                        }
                    }
                }
            }
            selected?.let { cat ->
                Text("Profil: ${cat.name}", style = MaterialTheme.typography.titleLarge)
                if (cat.birth.isNotBlank()) Text("Data urodzenia: ${cat.birth}")
                if (cat.notes.isNotBlank()) Text(cat.notes)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { showEntry = true }) { Text("Dodaj wpis") }
                    OutlinedButton(onClick = { selected = null }) { Text("Zamknij") }
                }
                Text("Historia", style = MaterialTheme.typography.titleMedium)
                db.history(cat.id).forEach { Text("• $it") }
            }
        }
    }
    if (showAdd) AddCatDialog(onDismiss = { showAdd = false }, onSave = { n,b,d,note -> db.addCat(n,b,d,note); refresh(); showAdd = false })
    if (showEntry && selected != null) EntryDialog(onDismiss = { showEntry = false }, onSave = { kind,value -> db.addEntry(selected!!.id,kind,value); refresh(); showEntry = false })
}

@Composable
fun AddCatDialog(onDismiss: () -> Unit, onSave: (String,String,String,String) -> Unit) {
    var name by remember { mutableStateOf("") }; var breed by remember { mutableStateOf("") }
    var birth by remember { mutableStateOf("") }; var notes by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Dodaj kota") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Imię kota *") }, singleLine = true)
            OutlinedTextField(breed, { breed = it }, label = { Text("Rasa") }, singleLine = true)
            OutlinedTextField(birth, { birth = it }, label = { Text("Data urodzenia") }, singleLine = true)
            OutlinedTextField(notes, { notes = it }, label = { Text("Opis / notatki") })
        }
    }, confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { onSave(name.trim(),breed,birth,notes) }) { Text("Zapisz") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Anuluj") } })
}

@Composable
fun EntryDialog(onDismiss: () -> Unit, onSave: (String,String) -> Unit) {
    var kind by remember { mutableStateOf("Waga") }; var value by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Nowy wpis") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Rodzaj wpisu")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Waga","Karmienie","Zdrowie").forEach { label ->
                    FilterChip(selected = kind == label, onClick = { kind = label }, label = { Text(label) })
                }
            }
            OutlinedTextField(value, { value = it }, label = { Text(if (kind == "Waga") "Waga (np. 4,2 kg)" else "Opis wpisu") })
        }
    }, confirmButton = { TextButton(enabled = value.isNotBlank(), onClick = { onSave(kind,value.trim()) }) { Text("Zapisz") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Anuluj") } })
}
