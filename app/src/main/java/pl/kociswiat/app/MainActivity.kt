package pl.kociswiat.app

import android.net.Uri
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.RingtoneManager
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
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
import android.widget.Toast
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import java.io.File
import androidx.core.content.FileProvider
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.window.Dialog

private fun playCatSavedSound() {
    Thread {
        val sampleRate = 44100
        val durationSeconds = 0.65
        val count = (sampleRate * durationSeconds).toInt()
        val samples = ShortArray(count)
        val random = java.util.Random()
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            var value = 0.0
            if (t < 0.045) {
                val envelope = exp(-t * 95.0)
                value += (random.nextDouble() * 2.0 - 1.0) * 0.10 * envelope
            }
            if (t >= 0.055) {
                val local = t - 0.055
                val envelope = exp(-local * 13.0)
                value += 0.11 * sin(2.0 * PI * 880.0 * local) * envelope
                value += 0.0198 * sin(2.0 * PI * 1768.8 * local) * envelope
            }
            if (t >= 0.105) {
                val local = t - 0.105
                val envelope = exp(-local * 13.0)
                value += 0.055 * sin(2.0 * PI * 1320.0 * local) * envelope
                value += 0.0099 * sin(2.0 * PI * 2653.2 * local) * envelope
            }
            val fadeIn = (t / 0.008).coerceIn(0.0, 1.0)
            val fadeOut = ((durationSeconds - t) / 0.08).coerceIn(0.0, 1.0)
            samples[i] = (value * fadeIn * fadeOut * 32767.0).toInt().coerceIn(-32768, 32767).toShort()
        }
        var track: AudioTrack? = null
        try {
            val format = AudioFormat.Builder()
                .setSampleRate(sampleRate)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            track = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(format)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(samples.size * 2)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep(750)
        } catch (_: Exception) {
        } finally {
            track?.release()
        }
    }.start()
}

private class ZoomablePhotoView(context: Context) : ImageView(context) {
    private val photoMatrix = Matrix()
    private var currentScale = 1f
    private var lastX = 0f
    private var lastY = 0f
    private val scaleDetector = android.view.ScaleGestureDetector(context,
        object : android.view.ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: android.view.ScaleGestureDetector): Boolean {
                val next = (currentScale * detector.scaleFactor).coerceIn(1f, 5f)
                val factor = next / currentScale
                photoMatrix.postScale(factor, factor, detector.focusX, detector.focusY)
                currentScale = next
                imageMatrix = photoMatrix
                return true
            }
        })

    init {
        scaleType = ScaleType.MATRIX
        isClickable = true
    }

    override fun setImageURI(uri: Uri?) {
        super.setImageURI(uri)
        post { resetPhotoMatrix() }
    }

    private fun resetPhotoMatrix() {
        val image = drawable ?: return
        if (width <= 0 || height <= 0 || image.intrinsicWidth <= 0 || image.intrinsicHeight <= 0) return
        val fit = minOf(width.toFloat() / image.intrinsicWidth, height.toFloat() / image.intrinsicHeight)
        val dx = (width - image.intrinsicWidth * fit) / 2f
        val dy = (height - image.intrinsicHeight * fit) / 2f
        photoMatrix.setScale(fit, fit)
        photoMatrix.postTranslate(dx, dy)
        currentScale = 1f
        imageMatrix = photoMatrix
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        resetPhotoMatrix()
    }

    override fun onTouchEvent(event: android.view.MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        when (event.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> {
                lastX = event.x
                lastY = event.y
            }
            android.view.MotionEvent.ACTION_MOVE -> {
                if (!scaleDetector.isInProgress && currentScale > 1f) {
                    photoMatrix.postTranslate(event.x - lastX, event.y - lastY)
                    imageMatrix = photoMatrix
                }
                lastX = event.x
                lastY = event.y
            }
            android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> performClick()
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}

private fun createCameraPhotoUri(context: Context): Uri {
    val directory = File(context.cacheDir, "camera_photos").apply { mkdirs() }
    val photo = File(directory, "cat_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photo)
}

@Composable
private fun PhotoSourceDialog(onGallery: () -> Unit, onCamera: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = CardBg,
        title = { Text("Dodaj zdjęcie", color = Orange, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onGallery, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Text("🖼️  Wybierz z galerii")
                }
                OutlinedButton(onClick = onCamera, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Text("📷  Zrób zdjęcie aparatem")
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Anuluj", color = Orange) } }
    )
}

private var activeTheme by mutableStateOf("Ciemny")
private var activeLanguage by mutableStateOf("pl")
private val appLanguages = listOf("pl" to "Polski", "en" to "English", "de" to "Deutsch", "cs" to "Čeština")
private val translations = mapOf(
    "en" to mapOf(
        "Ustawienia aplikacji" to "App settings", "Język aplikacji" to "App language", "Motyw" to "Theme",
        "Wielkość czcionki" to "Font size", "O aplikacji" to "About", "Gotowe" to "Done", "Zamknij" to "Close",
        "Ciemny" to "Dark", "Jasny" to "Light", "Pomarańczowy" to "Orange", "Mała" to "Small", "Normalna" to "Normal", "Duża" to "Large",
        "Moje koty" to "My cats", "Karmienie" to "Feeding", "Waga" to "Weight", "Zdrowie" to "Health", "Przypomnienia" to "Reminders",
        "Rasy kotów" to "Cat breeds", "Dodaj kota" to "Add a cat", "Zapisz" to "Save", "Anuluj" to "Cancel", "Usuń" to "Delete",
        "Historia" to "History", "Dodaj wpis" to "Add entry", "Dodaj pomiar" to "Add measurement", "Zmień zdjęcie" to "Change photo",
        "Szukaj rasy" to "Search breeds", "Dodaj swojego kota" to "Add your cat", "Podstawowe informacje" to "Basic information",
        "Rasa kota" to "Cat breed", "Data urodzenia" to "Date of birth", "Dodaj notatkę" to "Add note", "Dodaj termin" to "Add reminder",
        "Zapisane terminy" to "Saved reminders", "Rodzaj terminu" to "Reminder type", "Opis terminu" to "Reminder details",
        "Data wizyty" to "Appointment date", "Godzina" to "Time", "Zapisz termin" to "Save reminder", "Wybierz" to "Select", "Masa ciała" to "Body weight",
        "Ustawienia" to "Settings", "Koty" to "Cats", "Więcej" to "More", "Twój pomocnik w opiece nad kotem" to "Your cat care assistant",
        "Rasy" to "Breeds", "MOJE KOTY" to "MY CATS", "Z WAGĄ" to "WITH WEIGHT", "Twoje koty" to "Your cats", "Opieka" to "Care",
        "Centrum opieki" to "Care center", "Katalog ras kotów" to "Cat breed library", "Nie masz jeszcze kotów" to "You don't have any cats yet",
        "Naciśnij +, aby dodać pierwszego mruczka." to "Tap + to add your first cat.", "Rasa niepodana" to "Breed not specified",
        "Waga: brak pomiaru" to "Weight: no measurement", "PROFIL KOTA" to "CAT PROFILE", "Wszystko o Twoim mruczku" to "Everything about your cat",
        "PODSTAWOWE INFORMACJE" to "BASIC INFORMATION", "Rasa" to "Breed", "Aktualna waga" to "Current weight", "Brak pomiaru" to "No measurement",
        "O MOIM KOCIE" to "ABOUT MY CAT", "Dodaj kilka słów o charakterze, ulubionych zabawach i zwyczajach kota." to "Add a few words about your cat's personality, favorite games and habits.",
        "Nie dodano jeszcze żadnych wpisów." to "No entries have been added yet.", "Historia masy ciała" to "Weight history",
        "Utwórz profil kota, aby zapisywać karmienie." to "Create a cat profile to record feeding.", "Karmienie:" to "Feeding:",
        "Brak zapisanych karmień" to "No feeding records", "Utwórz profil, aby zapisywać pomiary wagi." to "Create a profile to record weight measurements.",
        "Historia pomiarów" to "Measurement history", "Notatki zdrowotne i profilaktyka" to "Health notes and prevention",
        "Wizyty u weterynarza i szczepienia" to "Vet visits and vaccinations", "Zdjęcia i opisy ras" to "Breed photos and descriptions",
        "Wszystkie zapisane wpisy" to "All saved entries", "Wygląd i wielkość czcionki" to "Appearance and font size",
        "Zdrowie kota" to "Cat health", "Zapisuj informacje o zdrowiu i dodawaj terminy wizyt oraz szczepień." to "Record health information and add vet visit and vaccination reminders.",
        "Wizyty i szczepienia" to "Visits and vaccinations", "Zdrowie:" to "Health:", "Brak notatek zdrowotnych" to "No health notes",
        "Codzienna opieka" to "Daily care", "Dodawaj pomiary wagi, karmienie i informacje o zdrowiu. Wszystkie wpisy są zapisywane na tym urządzeniu." to "Add weight measurements, feeding records and health information. All entries are stored on this device.",
        "Brak pomiaru wagi" to "No weight measurement", "Ważne terminy" to "Important reminders",
        "Dodaj przypomnienia o lekach, wizytach u groomera, weterynarza i szczepieniach. Telefon powiadomi Cię przed wybranym terminem." to "Add reminders for medication, grooming, vet visits and vaccinations. Your phone will notify you before the selected date.",
        "Najpierw utwórz profil kota." to "Create a cat profile first.", "Historia jest pusta" to "The history is empty",
        "Dodane pomiary i notatki pojawią się tutaj." to "Your measurements and notes will appear here.", "Zwiń opis  ˄" to "Collapse description  ˄",
        "Zobacz pełny opis  ›" to "View full description  ›", "Twój pomocnik w codziennej opiece nad kotem." to "Your assistant for everyday cat care.",
        "Twórca" to "Created by", "Wersja aplikacji 1.0" to "App version 1.0",
        "Aplikacja pomaga prowadzić profile kotów, zapisywać wagę, karmienie i informacje o zdrowiu oraz korzystać z katalogu ras." to "The app helps you manage cat profiles, record weight, feeding and health information, and browse the breed library.",
        "Dane kotów są przechowywane lokalnie na urządzeniu." to "Cat data is stored locally on your device.", "Szczepienie" to "Vaccination",
        "Rodzaj przypomnienia" to "Reminder type", "Wizyta u weterynarza" to "Vet visit", "Podanie leku" to "Medication",
        "Wizyta u groomera" to "Grooming appointment", "Np. podać 1 tabletkę" to "E.g. give 1 tablet", "Np. strzyżenie i czesanie" to "E.g. trim and brush",
        "Np. kontrola zdrowia" to "E.g. health check", "Np. szczepienie przypominające" to "E.g. booster vaccination",
        "Data podania leku" to "Medication date", "Data terminu" to "Reminder date", "Wybierz dzień z kalendarza" to "Choose a date from the calendar",
        "Otwórz kalendarz" to "Open calendar", "Kiedy przypomnieć?" to "When should we remind you?",
        "Tydzień wcześniej" to "One week before", "Dzień wcześniej" to "One day before", "Godzinę wcześniej" to "One hour before",
        "W chwili terminu" to "At the scheduled time", "Włącz powiadomienia aplikacji w telefonie, aby otrzymywać przypomnienia." to "Enable app notifications on your phone to receive reminders.",
        "Zdjęcie rasy kota" to "Cat breed photo", "Brak zdjęcia" to "No photo", "Jak ma na imię? *" to "What's your cat's name? *",
        "Np. Miś" to "E.g. Smokey", "Np. Maine Coon lub dachowiec" to "E.g. Maine Coon or domestic cat",
        "Wybierz datę z kalendarza" to "Choose a date from the calendar", "Wybierz datę" to "Choose date",
        "Poznajmy Twojego kota" to "Let's get to know your cat", "Opis, charakter i ulubione rzeczy" to "Description, personality and favorite things",
        "Jaki ma charakter? Co lubi? Na co uważać?" to "What's your cat's personality? What does it like? What should you watch out for?",
        "Nowy wpis" to "New entry", "Wybierz kategorię" to "Choose a category", "Waga (np. 4,2 kg)" to "Weight (e.g. 4.2 kg)",
        "Opis wpisu" to "Entry details", "Masa ciała" to "Body weight",
        "TWÓJ KOCI PAMIĘTNIK" to "YOUR CAT COMPANION",
        "Start" to "Home",
        "Nie masz jeszcze kotów" to "You don't have any cats yet",
        "Naciśnij +, aby dodać pierwszego mruczka." to "Tap + to add your first cat.",
        "Rasa niepodana" to "Breed not specified",
        "Waga: brak pomiaru" to "Weight: no measurement",
        "Ostatni pomiar: " to "Last measurement: ",
        "Z WAGĄ" to "WITH WEIGHT",
        "MOJE KOTY" to "MY CATS",
        "Notatki zdrowotne i profilaktyka" to "Health notes and prevention",
        "Wizyty u weterynarza i szczepienia" to "Vet visits and vaccinations",
        "Zdjęcia i opisy ras" to "Breed photos and descriptions",
        "Wszystkie zapisane wpisy" to "All saved entries",
        "Wygląd i wielkość czcionki" to "Appearance and font size",
        "Utwórz profil kota, aby zapisywać karmienie." to "Create a cat profile to record feeding.",
        "Utwórz profil, aby zapisywać pomiary wagi." to "Create a profile to record weight measurements.",
        "Zapisuj informacje o zdrowiu i dodawaj terminy wizyt oraz szczepień." to "Record health information and add vet visit and vaccination reminders.",
        "Dodawaj pomiary wagi, karmienie i informacje o zdrowiu. Wszystkie wpisy są zapisywane na tym urządzeniu." to "Record weight, feeding and health information. All entries are stored on this device.",
        "Dodaj przypomnienia o lekach, wizytach u groomera, weterynarza i szczepieniach. Telefon powiadomi Cię przed wybranym terminem." to "Add reminders for medication, grooming, vet visits and vaccinations. Your phone will notify you before the selected date.",
        "Najpierw utwórz profil kota." to "Create a cat profile first.",
        "Historia jest pusta" to "The history is empty",
        "Dodane pomiary i notatki pojawią się tutaj." to "Your measurements and notes will appear here.",
        "Ostatnia waga: " to "Last weight: ",
        "Powiadomienie: " to "Notification: ",
        "Data pomiaru • masa w kilogramach" to "Measurement date • weight in kilograms",
        "Koci Świat" to "Your Cat Companion",
        "Kot na stronie głównej" to "Cat on home screen",
        "Otwórz kalendarz" to "Open calendar",
        "Wybierz datę" to "Choose date",
        "Koty" to "Cats",
        "Rasy" to "Breeds",
        "Nowy termin – " to "New reminder – ",
        "Brak pomiaru" to "No measurement",
        "Brak pomiaru wagi" to "No weight measurement",
        "Ostatnia waga: " to "Last weight: ",
    ),
    "de" to mapOf(
        "Ustawienia aplikacji" to "App-Einstellungen", "Język aplikacji" to "App-Sprache", "Motyw" to "Design",
        "Wielkość czcionki" to "Schriftgröße", "O aplikacji" to "Über die App", "Gotowe" to "Fertig", "Zamknij" to "Schließen",
        "Ciemny" to "Dunkel", "Jasny" to "Hell", "Pomarańczowy" to "Orange", "Mała" to "Klein", "Normalna" to "Normal", "Duża" to "Groß",
        "Moje koty" to "Meine Katzen", "Karmienie" to "Fütterung", "Waga" to "Gewicht", "Zdrowie" to "Gesundheit", "Przypomnienia" to "Erinnerungen",
        "Rasy kotów" to "Katzenrassen", "Dodaj kota" to "Katze hinzufügen", "Zapisz" to "Speichern", "Anuluj" to "Abbrechen", "Usuń" to "Löschen",
        "Historia" to "Verlauf", "Dodaj wpis" to "Eintrag hinzufügen", "Dodaj pomiar" to "Messung hinzufügen", "Zmień zdjęcie" to "Foto ändern",
        "Szukaj rasy" to "Rasse suchen", "Dodaj swojego kota" to "Deine Katze hinzufügen", "Podstawowe informacje" to "Grundlegende Informationen",
        "Rasa kota" to "Katzenrasse", "Data urodzenia" to "Geburtsdatum", "Dodaj notatkę" to "Notiz hinzufügen", "Dodaj termin" to "Erinnerung hinzufügen",
        "Zapisane terminy" to "Gespeicherte Erinnerungen", "Rodzaj terminu" to "Art der Erinnerung", "Opis terminu" to "Erinnerungsdetails",
        "Data wizyty" to "Termindatum", "Godzina" to "Uhrzeit", "Zapisz termin" to "Erinnerung speichern", "Wybierz" to "Auswählen", "Masa ciała" to "Körpergewicht",
        "Ustawienia" to "Einstellungen", "Koty" to "Katzen", "Więcej" to "Mehr", "Twój pomocnik w opiece nad kotem" to "Dein Helfer bei der Katzenpflege",
        "Rasy" to "Rassen", "MOJE KOTY" to "MEINE KATZEN", "Z WAGĄ" to "MIT GEWICHT", "Twoje koty" to "Deine Katzen", "Opieka" to "Pflege",
        "Centrum opieki" to "Pflegezentrum", "Katalog ras kotów" to "Katzenrassenkatalog", "Nie masz jeszcze kotów" to "Du hast noch keine Katzen",
        "Naciśnij +, aby dodać pierwszego mruczka." to "Tippe auf +, um deine erste Katze hinzuzufügen.", "Rasa niepodana" to "Rasse nicht angegeben",
        "Waga: brak pomiaru" to "Gewicht: keine Messung", "PROFIL KOTA" to "KATZENPROFIL", "Wszystko o Twoim mruczku" to "Alles über deine Katze",
        "PODSTAWOWE INFORMACJE" to "GRUNDLEGENDE INFORMATIONEN", "Rasa" to "Rasse", "Aktualna waga" to "Aktuelles Gewicht", "Brak pomiaru" to "Keine Messung",
        "O MOIM KOCIE" to "ÜBER MEINE KATZE", "Dodaj kilka słów o charakterze, ulubionych zabawach i zwyczajach kota." to "Beschreibe kurz den Charakter, Lieblingsspiele und Gewohnheiten deiner Katze.",
        "Nie dodano jeszcze żadnych wpisów." to "Es wurden noch keine Einträge hinzugefügt.", "Historia masy ciała" to "Gewichtsverlauf",
        "Utwórz profil kota, aby zapisywać karmienie." to "Erstelle ein Katzenprofil, um Fütterungen zu speichern.", "Karmienie:" to "Fütterung:",
        "Brak zapisanych karmień" to "Keine Fütterungen gespeichert", "Utwórz profil, aby zapisywać pomiary wagi." to "Erstelle ein Profil, um Gewichtsmessungen zu speichern.",
        "Historia pomiarów" to "Messverlauf", "Notatki zdrowotne i profilaktyka" to "Gesundheitsnotizen und Vorsorge",
        "Wizyty u weterynarza i szczepienia" to "Tierarztbesuche und Impfungen", "Zdjęcia i opisy ras" to "Fotos und Beschreibungen der Rassen",
        "Wszystkie zapisane wpisy" to "Alle gespeicherten Einträge", "Wygląd i wielkość czcionki" to "Darstellung und Schriftgröße",
        "Zdrowie kota" to "Katzengesundheit", "Zapisuj informacje o zdrowiu i dodawaj terminy wizyt oraz szczepień." to "Speichere Gesundheitsinformationen und füge Tierarzt- und Impftermine hinzu.",
        "Wizyty i szczepienia" to "Besuche und Impfungen", "Zdrowie:" to "Gesundheit:", "Brak notatek zdrowotnych" to "Keine Gesundheitsnotizen",
        "Codzienna opieka" to "Tägliche Pflege", "Dodawaj pomiary wagi, karmienie i informacje o zdrowiu. Wszystkie wpisy są zapisywane na tym urządzeniu." to "Füge Gewichtsmessungen, Fütterungen und Gesundheitsinformationen hinzu. Alle Einträge werden auf diesem Gerät gespeichert.",
        "Brak pomiaru wagi" to "Keine Gewichtsmessung", "Ważne terminy" to "Wichtige Termine",
        "Dodaj przypomnienia o lekach, wizytach u groomera, weterynarza i szczepieniach. Telefon powiadomi Cię przed wybranym terminem." to "Erstelle Erinnerungen für Medikamente, Fellpflege, Tierarztbesuche und Impfungen. Dein Telefon benachrichtigt dich vor dem Termin.",
        "Najpierw utwórz profil kota." to "Erstelle zuerst ein Katzenprofil.", "Historia jest pusta" to "Der Verlauf ist leer",
        "Dodane pomiary i notatki pojawią się tutaj." to "Deine Messungen und Notizen erscheinen hier.", "Zwiń opis  ˄" to "Beschreibung einklappen  ˄",
        "Zobacz pełny opis  ›" to "Vollständige Beschreibung ansehen  ›", "Twój pomocnik w codziennej opiece nad kotem." to "Dein Helfer bei der täglichen Katzenpflege.",
        "Twórca" to "Entwickler", "Wersja aplikacji 1.0" to "App-Version 1.0",
        "Aplikacja pomaga prowadzić profile kotów, zapisywać wagę, karmienie i informacje o zdrowiu oraz korzystać z katalogu ras." to "Mit der App kannst du Katzenprofile verwalten, Gewicht, Fütterung und Gesundheitsdaten speichern und den Rassenkatalog nutzen.",
        "Dane kotów są przechowywane lokalnie na urządzeniu." to "Die Katzendaten werden lokal auf deinem Gerät gespeichert.", "Szczepienie" to "Impfung",
        "Rodzaj przypomnienia" to "Erinnerungsart", "Wizyta u weterynarza" to "Tierarztbesuch", "Podanie leku" to "Medikamentengabe",
        "Wizyta u groomera" to "Termin beim Hundefriseur", "Np. podać 1 tabletkę" to "Z. B. 1 Tablette geben", "Np. strzyżenie i czesanie" to "Z. B. schneiden und bürsten",
        "Np. kontrola zdrowia" to "Z. B. Gesundheitskontrolle", "Np. szczepienie przypominające" to "Z. B. Auffrischungsimpfung",
        "Data podania leku" to "Datum der Medikamentengabe", "Data terminu" to "Termindatum", "Wybierz dzień z kalendarza" to "Tag im Kalender auswählen",
        "Otwórz kalendarz" to "Kalender öffnen", "Kiedy przypomnieć?" to "Wann erinnern?",
        "Tydzień wcześniej" to "Eine Woche vorher", "Dzień wcześniej" to "Einen Tag vorher", "Godzinę wcześniej" to "Eine Stunde vorher",
        "W chwili terminu" to "Zum Terminzeitpunkt", "Włącz powiadomienia aplikacji w telefonie, aby otrzymywać przypomnienia." to "Aktiviere App-Benachrichtigungen auf deinem Telefon, um Erinnerungen zu erhalten.",
        "Zdjęcie rasy kota" to "Foto der Katzenrasse", "Brak zdjęcia" to "Kein Foto", "Jak ma na imię? *" to "Wie heißt deine Katze? *",
        "Np. Miś" to "Z. B. Miezi", "Np. Maine Coon lub dachowiec" to "Z. B. Maine Coon oder Hauskatze",
        "Wybierz datę z kalendarza" to "Datum im Kalender auswählen", "Wybierz datę" to "Datum auswählen",
        "Poznajmy Twojego kota" to "Lernen wir deine Katze kennen", "Opis, charakter i ulubione rzeczy" to "Beschreibung, Charakter und Lieblingsdinge",
        "Jaki ma charakter? Co lubi? Na co uważać?" to "Wie ist ihr Charakter? Was mag sie? Worauf sollte man achten?",
        "Nowy wpis" to "Neuer Eintrag", "Wybierz kategorię" to "Kategorie auswählen", "Waga (np. 4,2 kg)" to "Gewicht (z. B. 4,2 kg)",
        "Opis wpisu" to "Eintragsdetails",
        "TWÓJ KOCI PAMIĘTNIK" to "DEIN KATZENBEGLEITER",
        "Start" to "Start",
        "Naciśnij +, aby dodać pierwszego mruczka." to "Tippe auf +, um deine erste Katze hinzuzufügen.",
        "Rasa niepodana" to "Rasse nicht angegeben",
        "Waga: brak pomiaru" to "Gewicht: keine Messung",
        "Ostatni pomiar: " to "Letzte Messung: ",
        "Z WAGĄ" to "MIT GEWICHT",
        "MOJE KOTY" to "MEINE KATZEN",
        "Notatki zdrowotne i profilaktyka" to "Gesundheitsnotizen und Vorsorge",
        "Wizyty u weterynarza i szczepienia" to "Tierarztbesuche und Impfungen",
        "Zdjęcia i opisy ras" to "Fotos und Rassebeschreibungen",
        "Wszystkie zapisane wpisy" to "Alle gespeicherten Einträge",
        "Wygląd i wielkość czcionki" to "Darstellung und Schriftgröße",
        "Utwórz profil kota, aby zapisywać karmienie." to "Erstelle ein Katzenprofil, um Fütterungen zu speichern.",
        "Utwórz profil, aby zapisywać pomiary wagi." to "Erstelle ein Profil, um Gewichtsmessungen zu speichern.",
        "Zapisuj informacje o zdrowiu i dodawaj terminy wizyt oraz szczepień." to "Speichere Gesundheitsinformationen und füge Tierarzt- und Impftermine hinzu.",
        "Dodawaj pomiary wagi, karmienie i informacje o zdrowiu. Wszystkie wpisy są zapisywane na tym urządzeniu." to "Füge Gewichtsmessungen, Fütterungen und Gesundheitsinformationen hinzu. Alle Einträge werden auf diesem Gerät gespeichert.",
        "Dodaj przypomnienia o lekach, wizytach u groomera, weterynarza i szczepieniach. Telefon powiadomi Cię przed wybranym terminem." to "Erstelle Erinnerungen für Medikamente, Fellpflege, Tierarztbesuche und Impfungen. Dein Telefon benachrichtigt dich vor dem Termin.",
        "Najpierw utwórz profil kota." to "Erstelle zuerst ein Katzenprofil.",
        "Historia jest pusta" to "Der Verlauf ist leer",
        "Dodane pomiary i notatki pojawią się tutaj." to "Deine Messungen und Notizen erscheinen hier.",
        "Ostatnia waga: " to "Letztes Gewicht: ",
        "Powiadomienie: " to "Benachrichtigung: ",
        "Data pomiaru • masa w kilogramach" to "Messdatum • Gewicht in Kilogramm",
        "Koci Świat" to "Dein Katzenbegleiter",
        "Kot na stronie głównej" to "Katze auf der Startseite",
        "Otwórz kalendarz" to "Kalender öffnen",
        "Wybierz datę" to "Datum auswählen",
        "Koty" to "Katzen",
        "Rasy" to "Rassen",
        "Nowy termin – " to "Neue Erinnerung – ",
        "Brak pomiaru" to "Keine Messung",
        "Brak pomiaru wagi" to "Keine Gewichtsmessung",
        "Ostatnia waga: " to "Letztes Gewicht: ",
    ),
    "cs" to mapOf(
        "Ustawienia aplikacji" to "Nastavení aplikace", "Język aplikacji" to "Jazyk aplikace", "Motyw" to "Motiv",
        "Wielkość czcionki" to "Velikost písma", "O aplikacji" to "O aplikaci", "Gotowe" to "Hotovo", "Zamknij" to "Zavřít",
        "Ciemny" to "Tmavý", "Jasny" to "Světlý", "Pomarańczowy" to "Oranžový", "Mała" to "Malá", "Normalna" to "Normální", "Duża" to "Velká",
        "Moje koty" to "Moje kočky", "Karmienie" to "Krmení", "Waga" to "Hmotnost", "Zdrowie" to "Zdraví", "Przypomnienia" to "Připomenutí",
        "Rasy kotów" to "Kočičí plemena", "Dodaj kota" to "Přidat kočku", "Zapisz" to "Uložit", "Anuluj" to "Zrušit", "Usuń" to "Smazat",
        "Historia" to "Historie", "Dodaj wpis" to "Přidat záznam", "Dodaj pomiar" to "Přidat měření", "Zmień zdjęcie" to "Změnit fotografii",
        "Szukaj rasy" to "Hledat plemeno", "Dodaj swojego kota" to "Přidat svou kočku", "Podstawowe informacje" to "Základní informace",
        "Rasa kota" to "Plemeno kočky", "Data urodzenia" to "Datum narození", "Dodaj notatkę" to "Přidat poznámku", "Dodaj termin" to "Přidat připomenutí",
        "Zapisane terminy" to "Uložená připomenutí", "Rodzaj terminu" to "Typ připomenutí", "Opis terminu" to "Podrobnosti připomenutí",
        "Data wizyty" to "Datum návštěvy", "Godzina" to "Čas", "Zapisz termin" to "Uložit připomenutí", "Wybierz" to "Vybrat", "Masa ciała" to "Tělesná hmotnost",
        "Ustawienia" to "Nastavení", "Koty" to "Kočky", "Więcej" to "Více", "Twój pomocnik w opiece nad kotem" to "Váš pomocník v péči o kočku",
        "Rasy" to "Plemena", "MOJE KOTY" to "MOJE KOČKY", "Z WAGĄ" to "S HMOTNOSTÍ", "Twoje koty" to "Vaše kočky", "Opieka" to "Péče",
        "Centrum opieki" to "Centrum péče", "Katalog ras kotów" to "Katalog kočičích plemen", "Nie masz jeszcze kotów" to "Zatím nemáte žádné kočky",
        "Naciśnij +, aby dodać pierwszego mruczka." to "Klepnutím na + přidáte svou první kočku.", "Rasa niepodana" to "Plemeno neuvedeno",
        "Waga: brak pomiaru" to "Hmotnost: bez měření", "PROFIL KOTA" to "PROFIL KOČKY", "Wszystko o Twoim mruczku" to "Vše o vaší kočce",
        "PODSTAWOWE INFORMACJE" to "ZÁKLADNÍ INFORMACE", "Rasa" to "Plemeno", "Aktualna waga" to "Aktuální hmotnost", "Brak pomiaru" to "Bez měření",
        "O MOIM KOCIE" to "O MÉ KOČCE", "Dodaj kilka słów o charakterze, ulubionych zabawach i zwyczajach kota." to "Napište pár slov o povaze, oblíbených hrách a zvycích své kočky.",
        "Nie dodano jeszcze żadnych wpisów." to "Zatím nebyly přidány žádné záznamy.", "Historia masy ciała" to "Historie hmotnosti",
        "Utwórz profil kota, aby zapisywać karmienie." to "Vytvořte profil kočky a zaznamenávejte krmení.", "Karmienie:" to "Krmení:",
        "Brak zapisanych karmień" to "Žádné uložené záznamy o krmení", "Utwórz profil, aby zapisywać pomiary wagi." to "Vytvořte profil a zaznamenávejte měření hmotnosti.",
        "Historia pomiarów" to "Historie měření", "Notatki zdrowotne i profilaktyka" to "Zdravotní poznámky a prevence",
        "Wizyty u weterynarza i szczepienia" to "Návštěvy veterináře a očkování", "Zdjęcia i opisy ras" to "Fotografie a popisy plemen",
        "Wszystkie zapisane wpisy" to "Všechny uložené záznamy", "Wygląd i wielkość czcionki" to "Vzhled a velikost písma",
        "Zdrowie kota" to "Zdraví kočky", "Zapisuj informacje o zdrowiu i dodawaj terminy wizyt oraz szczepień." to "Zaznamenávejte zdravotní informace a přidávejte termíny návštěv veterináře a očkování.",
        "Wizyty i szczepienia" to "Návštěvy a očkování", "Zdrowie:" to "Zdraví:", "Brak notatek zdrowotnych" to "Žádné zdravotní poznámky",
        "Codzienna opieka" to "Každodenní péče", "Dodawaj pomiary wagi, karmienie i informacje o zdrowiu. Wszystkie wpisy są zapisywane na tym urządzeniu." to "Přidávejte měření hmotnosti, krmení a zdravotní informace. Všechny záznamy se ukládají do tohoto zařízení.",
        "Brak pomiaru wagi" to "Žádné měření hmotnosti", "Ważne terminy" to "Důležité termíny",
        "Dodaj przypomnienia o lekach, wizytach u groomera, weterynarza i szczepieniach. Telefon powiadomi Cię przed wybranym terminem." to "Přidejte připomenutí léků, návštěv salonu, veterináře a očkování. Telefon vás upozorní před zvoleným termínem.",
        "Najpierw utwórz profil kota." to "Nejprve vytvořte profil kočky.", "Historia jest pusta" to "Historie je prázdná",
        "Dodane pomiary i notatki pojawią się tutaj." to "Zde se zobrazí přidaná měření a poznámky.", "Zwiń opis  ˄" to "Skrýt popis  ˄",
        "Zobacz pełny opis  ›" to "Zobrazit celý popis  ›", "Twój pomocnik w codziennej opiece nad kotem." to "Váš pomocník při každodenní péči o kočku.",
        "Twórca" to "Autor", "Wersja aplikacji 1.0" to "Verze aplikace 1.0",
        "Aplikacja pomaga prowadzić profile kotów, zapisywać wagę, karmienie i informacje o zdrowiu oraz korzystać z katalogu ras." to "Aplikace pomáhá spravovat profily koček, zaznamenávat hmotnost, krmení a zdravotní informace a procházet katalog plemen.",
        "Dane kotów są przechowywane lokalnie na urządzeniu." to "Údaje o kočkách jsou uloženy místně v zařízení.", "Szczepienie" to "Očkování",
        "Rodzaj przypomnienia" to "Typ připomenutí", "Wizyta u weterynarza" to "Návštěva veterináře", "Podanie leku" to "Podání léku",
        "Wizyta u groomera" to "Návštěva salonu", "Np. podać 1 tabletkę" to "Např. podat 1 tabletu", "Np. strzyżenie i czesanie" to "Např. stříhání a česání",
        "Np. kontrola zdrowia" to "Např. zdravotní kontrola", "Np. szczepienie przypominające" to "Např. přeočkování",
        "Data podania leku" to "Datum podání léku", "Data terminu" to "Datum termínu", "Wybierz dzień z kalendarza" to "Vyberte den v kalendáři",
        "Otwórz kalendarz" to "Otevřít kalendář", "Kiedy przypomnieć?" to "Kdy připomenout?",
        "Tydzień wcześniej" to "Týden předem", "Dzień wcześniej" to "Den předem", "Godzinę wcześniej" to "Hodinu předem",
        "W chwili terminu" to "V době termínu", "Włącz powiadomienia aplikacji w telefonie, aby otrzymywać przypomnienia." to "Zapněte oznámení aplikace v telefonu, abyste dostávali připomenutí.",
        "Zdjęcie rasy kota" to "Fotografie kočičího plemene", "Brak zdjęcia" to "Žádná fotografie", "Jak ma na imię? *" to "Jak se vaše kočka jmenuje? *",
        "Np. Miś" to "Např. Míša", "Np. Maine Coon lub dachowiec" to "Např. mainská mývalí nebo domácí kočka",
        "Wybierz datę z kalendarza" to "Vyberte datum v kalendáři", "Wybierz datę" to "Vybrat datum",
        "Poznajmy Twojego kota" to "Poznejme vaši kočku", "Opis, charakter i ulubione rzeczy" to "Popis, povaha a oblíbené věci",
        "Jaki ma charakter? Co lubi? Na co uważać?" to "Jakou má povahu? Co má ráda? Na co si dát pozor?",
        "Nowy wpis" to "Nový záznam", "Wybierz kategorię" to "Vyberte kategorii", "Waga (np. 4,2 kg)" to "Hmotnost (např. 4,2 kg)",
        "Opis wpisu" to "Popis záznamu",
        "TWÓJ KOCI PAMIĘTNIK" to "VÁŠ KOČIČÍ POMOCNÍK",
        "Start" to "Domů",
        "Naciśnij +, aby dodać pierwszego mruczka." to "Klepnutím na + přidáte svou první kočku.",
        "Rasa niepodana" to "Plemeno neuvedeno",
        "Waga: brak pomiaru" to "Hmotnost: bez měření",
        "Ostatni pomiar: " to "Poslední měření: ",
        "Z WAGĄ" to "S HMOTNOSTÍ",
        "MOJE KOTY" to "MOJE KOČKY",
        "Notatki zdrowotne i profilaktyka" to "Zdravotní poznámky a prevence",
        "Wizyty u weterynarza i szczepienia" to "Návštěvy veterináře a očkování",
        "Zdjęcia i opisy ras" to "Fotografie a popisy plemen",
        "Wszystkie zapisane wpisy" to "Všechny uložené záznamy",
        "Wygląd i wielkość czcionki" to "Vzhled a velikost písma",
        "Utwórz profil kota, aby zapisywać karmienie." to "Vytvořte profil kočky pro ukládání krmení.",
        "Utwórz profil, aby zapisywać pomiary wagi." to "Vytvořte profil pro ukládání měření hmotnosti.",
        "Zapisuj informacje o zdrowiu i dodawaj terminy wizyt oraz szczepień." to "Ukládejte zdravotní informace a přidávejte termíny návštěv veterináře a očkování.",
        "Dodawaj pomiary wagi, karmienie i informacje o zdrowiu. Wszystkie wpisy są zapisywane na tym urządzeniu." to "Přidávejte měření hmotnosti, krmení a zdravotní informace. Všechny záznamy se ukládají do tohoto zařízení.",
        "Dodaj przypomnienia o lekach, wizytach u groomera, weterynarza i szczepieniach. Telefon powiadomi Cię przed wybranym terminem." to "Přidejte připomenutí léků, návštěv salonu, veterináře a očkování. Telefon vás upozorní před zvoleným termínem.",
        "Najpierw utwórz profil kota." to "Nejprve vytvořte profil kočky.",
        "Historia jest pusta" to "Historie je prázdná",
        "Dodane pomiary i notatki pojawią się tutaj." to "Vaše měření a poznámky se zobrazí zde.",
        "Ostatnia waga: " to "Poslední hmotnost: ",
        "Powiadomienie: " to "Oznámení: ",
        "Data pomiaru • masa w kilogramach" to "Datum měření • hmotnost v kilogramech",
        "Koci Świat" to "Kočičí pomocník",
        "Kot na stronie głównej" to "Kočka na domovské obrazovce",
        "Otwórz kalendarz" to "Otevřít kalendář",
        "Wybierz datę" to "Vybrat datum",
        "Koty" to "Kočky",
        "Rasy" to "Plemena",
        "Nowy termin – " to "Nové připomenutí – ",
        "Brak pomiaru" to "Bez měření",
        "Brak pomiaru wagi" to "Žádné měření hmotnosti",
        "Ostatnia waga: " to "Poslední hmotnost: ",
    )
)
private fun tr(value: String): String = translations[activeLanguage]?.get(value) ?: value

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
        val languagePreferences = getSharedPreferences("koci_swiat_settings", Context.MODE_PRIVATE)
        val savedLanguage = languagePreferences.getString("app_language", null)
        activeLanguage = savedLanguage?.takeIf { it in appLanguages.map { language -> language.first } }
            ?: when (Locale.getDefault().language.lowercase(Locale.ROOT)) {
                "pl" -> "pl"
                "de" -> "de"
                "cs" -> "cs"
                else -> "en"
            }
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
    BreedInfo("Kot europejski krótkowłosy", "Pochodzenie: Europa. Wygląd: średniej wielkości, proporcjonalny i muskularny kot o krótkiej, gęstej sierści; występuje w wielu kolorach i wzorach. Charakter: zwykle zrównoważony, inteligentny i samodzielny, ale mocno przywiązuje się do znanych osób. Potrzeby: lubi zabawę w polowanie, obserwowanie otoczenia i dostęp do wysokich miejsc. Pielęgnacja: czesz raz w tygodniu, częściej podczas linienia; kontroluj uszy, pazury, zęby i masę ciała.", "breed_european"),
    BreedInfo("Kot europejski długowłosy", "Pochodzenie: Europa; określenie często opisuje koty domowe długowłose, a nie jedną jednolicie uznaną rasę. Wygląd: półdługa lub długa sierść, puszysty ogon i zróżnicowane umaszczenie. Charakter: zależy od konkretnego kota; wiele osobników jest ciekawskich, spokojnych i przywiązanych do opiekuna. Pielęgnacja: czesz kilka razy w tygodniu, zwłaszcza za uszami, pod pachami i przy ogonie; sprawdzaj, czy nie tworzą się kołtuny.", "breed_european_longhair"),
    BreedInfo("Maine Coon", "Pochodzenie: USA. Wygląd: duży, mocno zbudowany kot z półdługą, odporną sierścią, pędzelkami na uszach i długim, puszystym ogonem. Charakter: często łagodny, towarzyski i ciekawski; lubi uczestniczyć w codziennym życiu domowników. Aktywność: zapewnij stabilne drapaki, półki i zabawy angażujące umysł. Pielęgnacja: czesz kilka razy w tygodniu, kontroluj okolice brzucha i pachwin, regularnie przycinaj pazury i dbaj o zęby. Duży rozmiar nie oznacza, że każdy osobnik będzie miał taki sam temperament.", "breed_maine_coon"),
    BreedInfo("Kot brytyjski krótkowłosy", "Pochodzenie: Wielka Brytania. Wygląd: krępa sylwetka, szeroka klatka piersiowa, okrągła głowa i gęsta, pluszowa sierść. Charakter: zazwyczaj spokojny, cierpliwy i niezależny; często lubi przebywać blisko ludzi, ale nie zawsze przepada za noszeniem na rękach. Aktywność: zachęcaj do codziennej, umiarkowanej zabawy. Pielęgnacja: wyczesuj raz lub dwa razy w tygodniu, w okresie linienia częściej; kontroluj wagę, ponieważ rasa może mieć skłonność do tycia.", "breed_british"),
    BreedInfo("Kot brytyjski długowłosy", "Pochodzenie: Wielka Brytania. Wygląd: mocna budowa, okrągła głowa i półdługa, gęsta sierść z obfitym ogonem. Charakter: zwykle łagodny, zrównoważony i niezależny, ceni spokojne otoczenie. Aktywność: lubi krótkie sesje zabawy i wygodne miejsca do odpoczynku. Pielęgnacja: czesz kilka razy w tygodniu, szczególnie okolice kryzy, brzucha i ogona; regularnie sprawdzaj kołtuny oraz kontroluj masę ciała.", "breed_british_longhair"),
    BreedInfo("Ragdoll", "Pochodzenie: USA. Wygląd: duży kot o półdługiej, jedwabistej sierści, niebieskich oczach i umaszczeniu typu point; często ma jaśniejsze ciało i ciemniejsze znaczenia. Charakter: zwykle łagodny, kontaktowy i spokojny, chętnie przebywa w pobliżu rodziny. Nie zakładaj jednak, że każdy ragdoll lubi być noszony. Aktywność: zapewnij codzienną zabawę i bezpieczne drapaki. Pielęgnacja: czesz kilka razy w tygodniu, sprawdzaj okolice za uszami i pod pachami oraz dbaj o zęby i pazury.", "breed_ragdoll"),
    BreedInfo("Kot syjamski", "Pochodzenie: Tajlandia. Wygląd: smukła, elegancka sylwetka, duże uszy, niebieskie oczy i ciemniejsze znaczenia na pysku, łapach oraz ogonie. Charakter: bardzo komunikatywny, inteligentny i silnie związany z ludźmi; może głośno domagać się uwagi. Aktywność: potrzebuje codziennej zabawy, wspinania i zabawek logicznych. Pielęgnacja: krótka sierść wymaga zwykle cotygodniowego przeczesania; regularnie kontroluj zęby, uszy i pazury.", "breed_siamese"),
    BreedInfo("Kot perski", "Pochodzenie: historycznie Persja, dzisiejszy Iran; współczesna rasa rozwijana w hodowlach. Wygląd: krępa budowa, okrągła głowa i długa, obfita sierść; kształt pyska bywa różny. Charakter: często spokojny i łagodny, preferuje przewidywalne otoczenie. Pielęgnacja: codziennie delikatnie czesz sierść, usuwaj kołtuny i oczyszczaj okolice oczu zgodnie z zaleceniami weterynarza. U kotów o bardzo płaskim pysku mogą występować problemy z oddychaniem i łzawieniem, dlatego szczególnie ważna jest ocena zdrowia.", "breed_persian"),
    BreedInfo("Kot norweski leśny", "Pochodzenie: Norwegia. Wygląd: duży, silny kot o półdługiej, wodoodpornej sierści, kryzie, pędzelkach na uszach i puszystym ogonie. Charakter: często niezależny, ciekawski i przyjazny, lubi obserwować otoczenie z wysokości. Aktywność: zapewnij wysokie, stabilne drapaki i możliwość wspinania. Pielęgnacja: czesz kilka razy w tygodniu, szczególnie w okresie linienia; kontroluj kołtuny, pazury i zęby.", "breed_norwegian"),
    BreedInfo("Sfinks", "Pochodzenie: Kanada. Wygląd: niemal bezwłosy kot o pomarszczonej skórze, dużych uszach i muskularnym ciele; może mieć delikatny meszek. Charakter: zwykle energiczny, ciekawski i bardzo kontaktowy, często szuka ciepła. Pielęgnacja: skóra wymaga regularnego, łagodnego oczyszczania według potrzeb; kontroluj uszy i pazury, bo może gromadzić się w nich wydzielina. Chroń kota przed wychłodzeniem i nadmiernym słońcem. Zapewnij ciepłe legowisko.", "breed_sphynx"),
    BreedInfo("Kot bengalski", "Pochodzenie: rasa rozwijana w USA. Wygląd: atletyczna sylwetka i krótka, lśniąca sierść z cętkami lub rozetami. Charakter: zwykle bardzo aktywny, ciekawski i inteligentny; potrzebuje zajęcia i kontaktu. Aktywność: codziennie organizuj intensywne zabawy, tory wspinaczkowe i zadania węchowe. Pielęgnacja: krótka sierść jest łatwa w utrzymaniu; przeczesuj ją okresowo i kontroluj uszy, pazury oraz zęby. Zadbaj o bezpieczne zabezpieczenie okien i balkonu.", "breed_bengal"),
    BreedInfo("Kot abisyński", "Pochodzenie: historia rasy wiąże się z Wielką Brytanią, a nazwa nawiązuje do Abisynii. Wygląd: smukły, muskularny kot z krótką sierścią o charakterystycznym cieniowaniu pojedynczego włosa. Charakter: żywy, ciekawski i towarzyski, lubi obserwować wszystko z góry. Aktywność: potrzebuje wspinania, zabaw łowieckich i interakcji. Pielęgnacja: przeczesuj sierść raz w tygodniu, przycinaj pazury i dbaj o higienę jamy ustnej.", "breed_abyssinian"),
    BreedInfo("Kot szkocki zwisłouchy (Scottish Fold)", "Pochodzenie: Szkocja. Wygląd: okrągła głowa i uszy złożone do przodu wskutek dziedzicznej zmiany chrząstki. Charakter: bywa spokojny i przywiązany do opiekuna, ale temperament jest indywidualny. Zdrowie: wariant genetyczny odpowiedzialny za złożone uszy wiąże się z zaburzeniami rozwoju chrząstek i kości, bólem oraz sztywnością stawów. Pielęgnacja: obserwuj chód, skoki i reakcje na dotyk; zapewnij łatwo dostępne legowiska i konsultuj niepokojące objawy z weterynarzem. Nie należy traktować charakterystycznych uszu jako wyłącznie cechy kosmetycznej.", "breed_scottish_fold"),
    BreedInfo("Kot szkocki prostouchy (Scottish Straight)", "Pochodzenie: Szkocja. Wygląd: podobny typem do Scottish Fold, ale z prostymi uszami; sierść może być krótka lub półdługa. Charakter: często towarzyski, łagodny i ciekawski. Aktywność: lubi zabawę i spokojne miejsca do obserwacji. Pielęgnacja: czesz odpowiednio do długości sierści, kontroluj uszy, zęby i pazury. Warto pytać o historię zdrowia oraz badania rodziców, szczególnie w hodowlach powiązanych z liniami Scottish Fold.", "breed_scottish_straight"),
    BreedInfo("Kot rosyjski niebieski", "Pochodzenie: tradycyjnie wiązany z Rosją. Wygląd: smukły, elegancki kot o krótkiej, gęstej, srebrzystoniebieskiej sierści i zielonych oczach. Charakter: często ostrożny wobec obcych, ale mocno przywiązany do domowników; ceni spokój i rutynę. Aktywność: lubi regularne zabawy i wysokie punkty obserwacyjne. Pielęgnacja: przeczesuj sierść raz w tygodniu, dbaj o pazury, zęby i czystość uszu.", "breed_russian_blue"),
    BreedInfo("Kot syberyjski", "Pochodzenie: Rosja. Wygląd: mocny, średni lub duży kot o półdługiej, gęstej sierści i obfitym ogonie. Charakter: zwykle przyjazny, pewny siebie i ciekawski; może być aktywny i lubić kontakt z rodziną. Aktywność: zapewnij drapaki, półki i codzienną zabawę. Pielęgnacja: czesz kilka razy w tygodniu, szczególnie w okresie linienia; kontroluj kołtuny za uszami i na brzuchu.", "breed_siberian"),
    BreedInfo("Kot birmański", "Pochodzenie: rasa znana jako kot święty birmański, związana z Birmą/Mjanmą i rozwojem hodowlanym we Francji. Wygląd: półdługa, jedwabista sierść, niebieskie oczy, umaszczenie point i charakterystyczne białe „rękawiczki”. Charakter: często łagodny, towarzyski i zrównoważony. Pielęgnacja: czesz kilka razy w tygodniu, zwracając uwagę na okolice kryzy i ogona; kontroluj pazury, uszy i zęby.", "breed_birman"),
    BreedInfo("Kot burmski", "Pochodzenie: Mjanma; współczesna hodowla rozwinęła się także w USA i Wielkiej Brytanii. Wygląd: średniej wielkości, muskularny kot o krótkiej, satynowej sierści. Charakter: zwykle bardzo kontaktowy, ciekawski i energiczny; lubi uczestniczyć w życiu domowników. Aktywność: potrzebuje codziennych zabaw i interakcji. Pielęgnacja: przeczesuj sierść raz w tygodniu, regularnie kontroluj zęby, uszy i pazury.", "breed_burmese"),
    BreedInfo("Kot orientalny krótkowłosy", "Pochodzenie: Wielka Brytania, rasa rozwijana na bazie typu syjamskiego. Wygląd: smukłe ciało, klinowata głowa, duże uszy i krótka, przylegająca sierść. Charakter: inteligentny, rozmowny i aktywny; źle znosi długą nudę. Aktywność: zapewnij zabawki, wspinanie i codzienny kontakt. Pielęgnacja: wystarczy delikatne przeczesanie raz w tygodniu; dbaj o zęby, uszy i pazury.", "breed_oriental"),
    BreedInfo("Kot balijski", "Pochodzenie: USA. Wygląd: smukły kot typu syjamskiego z półdługą, jedwabistą sierścią, puszystym ogonem i niebieskimi oczami. Charakter: inteligentny, rozmowny i mocno związany z rodziną. Aktywność: lubi zabawy interaktywne i wspinanie; potrzebuje towarzystwa. Pielęgnacja: czesz kilka razy w tygodniu, szczególnie ogon i okolice za uszami; kontroluj zęby i pazury.", "breed_balinese"),
    BreedInfo("Kot somalijski", "Pochodzenie: rasa rozwijana w USA jako długowłosa odmiana typu abisyńskiego. Wygląd: półdługa, miękka sierść, cieniowane umaszczenie i puszysty ogon. Charakter: żywiołowy, ciekawski i zwinny. Aktywność: lubi wspinanie, zabawki logiczne i zabawy w polowanie. Pielęgnacja: czesz kilka razy w tygodniu, częściej podczas linienia; kontroluj kołtuny za uszami i pod pachami.", "breed_somali"),
    BreedInfo("Kot korat", "Pochodzenie: Tajlandia. Wygląd: średniej wielkości kot o srebrzystoniebieskiej sierści, zielonych oczach i charakterystycznej, sercowatej głowie. Charakter: często mocno przywiązuje się do opiekuna, jest czujny i wrażliwy na hałas. Aktywność: lubi spokojną, regularną zabawę i stabilne otoczenie. Pielęgnacja: krótką sierść przeczesuj raz w tygodniu; dbaj o zęby, pazury i uszy.", "breed_korat"),
    BreedInfo("Kot singapurski", "Pochodzenie: Singapur; rasa rozwijana i standaryzowana także w USA. Wygląd: jeden z najmniejszych kotów rasowych, o delikatnej budowie, dużych oczach i krótkiej sierści z cieniowaniem. Charakter: ciekawski, wesoły i towarzyski. Aktywność: lubi wspinanie i zabawy, ale zapewnij mu bezpieczne, dostosowane do rozmiaru wyposażenie. Pielęgnacja: przeczesuj raz w tygodniu i regularnie kontroluj pazury, zęby oraz uszy.", "breed_singapura"),
    BreedInfo("Kot devon rex", "Pochodzenie: Wielka Brytania. Wygląd: duże uszy, szerokie oczy, smukła sylwetka i krótka, falista sierść. Charakter: zwykle figlarny, inteligentny i bardzo kontaktowy; lubi ciepło i bliskość ludzi. Aktywność: zapewnij codzienne zabawy i bezpieczne półki. Pielęgnacja: sierść jest delikatna, więc nie szczotkuj jej agresywnie; kontroluj skórę, uszy i pazury, które mogą wymagać częstszego czyszczenia.", "breed_devon_rex"),
    BreedInfo("Kot cornish rex", "Pochodzenie: Wielka Brytania. Wygląd: smukły, atletyczny kot z krótką, miękką, falistą sierścią bez typowej warstwy włosów okrywowych. Charakter: energiczny, ciekawski i często bardzo towarzyski. Aktywność: potrzebuje zabawy, wspinania i ciepłych miejsc odpoczynku. Pielęgnacja: delikatnie przecieraj sierść, unikaj nadmiernego szczotkowania; chroń przed zimnem i słońcem oraz kontroluj uszy.", "breed_cornish_rex"),
    BreedInfo("Kot amerykański krótkowłosy", "Pochodzenie: USA. Wygląd: mocny, proporcjonalny kot o krótkiej sierści i wielu umaszczeniach. Charakter: zwykle zrównoważony, przyjazny i dość samodzielny. Aktywność: lubi codzienną zabawę, ale zazwyczaj dobrze odnajduje się także w spokojnym domu. Pielęgnacja: czesz raz w tygodniu, w okresie linienia częściej; kontroluj wagę, zęby i pazury.", "breed_american_shorthair"),
    BreedInfo("Kot amerykański szorstkowłosy", "Pochodzenie: USA. Wygląd: średniej wielkości kot o sprężystej, szorstkiej i często lekko załamanej sierści. Charakter: zwykle przyjazny, ciekawski i umiarkowanie aktywny. Aktywność: zapewnij zabawki i miejsca do obserwacji. Pielęgnacja: obchodź się z sierścią delikatnie, nie szczotkuj jej zbyt intensywnie; kontroluj skórę, uszy i pazury.", "breed_american_wirehair"),
    BreedInfo("Kot egipski mau", "Pochodzenie: Egipt i późniejszy rozwój hodowlany w USA oraz Europie. Wygląd: atletyczny kot z naturalnie wyglądającymi cętkami, często zielonymi oczami i charakterystyczną sylwetką. Charakter: czujny, szybki, inteligentny i przywiązany do opiekuna; może być nieufny wobec obcych. Aktywność: potrzebuje ruchu, zabaw łowieckich i bezpiecznej przestrzeni. Pielęgnacja: krótką sierść przeczesuj raz w tygodniu; dbaj o zęby, pazury i uszy.", "breed_egyptian_mau"),
    BreedInfo("Kot ocicat", "Pochodzenie: USA. Wygląd: muskularny kot o krótkiej sierści z wyraźnymi cętkami; wyglądem przypomina dzikiego kota, ale jest rasą domową. Charakter: towarzyski, inteligentny i energiczny, często chętnie uczy się sztuczek. Aktywność: zapewnij trening, zabawki i interakcje z rodziną. Pielęgnacja: przeczesuj sierść raz w tygodniu i regularnie kontroluj zęby, uszy oraz pazury.", "breed_ocicat"),
    BreedInfo("Kot savannah", "Pochodzenie: USA; rasa powstała z krzyżowania kotów domowych z serwalem. Wygląd: wysoki, smukły kot o długich nogach, dużych uszach i cętkowanej sierści. Charakter: może być bardzo aktywny, wymagający i silnie ciekawski; zachowanie zależy m.in. od pokolenia. Opieka: potrzebuje dużej, bezpiecznej przestrzeni, wzbogacenia środowiska i doświadczonego opiekuna. Sprawdź lokalne przepisy dotyczące posiadania. Pielęgnacja krótkiej sierści jest prosta, ale ważne są regularne kontrole weterynaryjne.", "breed_savannah"),
    BreedInfo("Kot chausie", "Pochodzenie: USA; rasa wywodzi się z krzyżowania kotów domowych z kotem błotnym w odległych pokoleniach. Wygląd: duży, atletyczny kot o długich kończynach i krótkiej sierści. Charakter: często aktywny, inteligentny i wymagający dużej ilości zajęć. Opieka: potrzebuje doświadczonego opiekuna, przestrzeni do ruchu i codziennej stymulacji. Pielęgnacja: krótką sierść przeczesuj okresowo, kontroluj pazury, uszy i zęby; przed wyborem sprawdź przepisy i wymagania hodowlane.", "breed_chausie"),
    BreedInfo("Kot manx", "Pochodzenie: Wyspa Man. Wygląd: krępa sylwetka i ogon o różnej długości, czasem całkowicie nieobecny. Charakter: często przyjazny, inteligentny i przywiązany do rodziny. Zdrowie: gen odpowiedzialny za skrócenie ogona może wiązać się z wadami kręgosłupa i układu nerwowego. Pielęgnacja: zależnie od długości sierści czesz raz lub kilka razy w tygodniu; obserwuj chód, ruch ogona i korzystanie z kuwety, a niepokojące objawy konsultuj z weterynarzem.", "breed_manx"),
    BreedInfo("Kot japoński bobtail", "Pochodzenie: Japonia. Wygląd: smukły, aktywny kot z krótkim, pomponowatym ogonem; sierść może być krótka lub półdługa. Charakter: często komunikatywny, wesoły i towarzyski. Aktywność: lubi zabawy, aportowanie i kontakt z domownikami. Pielęgnacja: czesz odpowiednio do długości sierści, kontroluj uszy, zęby i pazury; zapewnij stabilne drapaki.", "breed_japanese_bobtail"),
    BreedInfo("Kot amerykański bobtail", "Pochodzenie: USA. Wygląd: mocny kot z naturalnie krótkim ogonem, który może mieć różny kształt i długość; występuje odmiana krótko- i półdługowłosa. Charakter: często przyjazny, inteligentny i ciekawski. Aktywność: zapewnij ruch, drapaki i zabawki logiczne. Pielęgnacja: czesz raz lub kilka razy w tygodniu zależnie od sierści; dbaj o zęby, uszy i pazury.", "breed_american_bobtail"),
    BreedInfo("Kot turecki van", "Pochodzenie: region jeziora Van w Turcji. Wygląd: półdługa, miękka i wodoodporna sierść, często białe ciało z barwnymi znaczeniami na głowie i ogonie. Charakter: aktywny, pewny siebie i ciekawski; niektóre osobniki chętnie bawią się wodą. Aktywność: zapewnij wspinanie i zabawy. Pielęgnacja: czesz kilka razy w tygodniu, szczególnie podczas linienia; kontroluj uszy i pazury.", "breed_turkish_van"),
    BreedInfo("Kot angora turecka", "Pochodzenie: Turcja. Wygląd: elegancki kot o delikatnej, ale muskularnej budowie i jedwabistej półdługiej sierści; może występować w wielu kolorach. Charakter: zwykle żywy, inteligentny i towarzyski, lubi obserwować otoczenie z wysokości. Aktywność: zapewnij zabawki i wspinanie. Pielęgnacja: czesz kilka razy w tygodniu, szczególnie ogon i okolice za uszami; regularnie dbaj o pazury i zęby.", "breed_turkish_angora"),
    BreedInfo("Kot chartreux (kartuski)", "Pochodzenie: Francja. Wygląd: mocny, muskularny kot o niebieskoszarej, lekko wełnistej sierści i miedzianych lub złotych oczach. Charakter: często spokojny, cichy i uważny, ale lubi zabawę oraz kontakt z rodziną. Aktywność: zachęcaj do codziennego ruchu i zapewnij drapak. Pielęgnacja: przeczesuj sierść raz lub dwa razy w tygodniu; kontroluj wagę, zęby i pazury.", "breed_chartreux"),
    BreedInfo("Kot havana brown", "Pochodzenie: Wielka Brytania. Wygląd: średniej wielkości kot o jednolicie czekoladowej sierści, smukłej sylwetce i zielonych oczach. Charakter: ciekawski, kontaktowy i często mocno związany z opiekunem. Aktywność: lubi zabawki, rozmowę i codzienne interakcje. Pielęgnacja: krótka sierść wymaga jedynie cotygodniowego przeczesania; dbaj o zęby, uszy i pazury.", "breed_havana_brown"),
    BreedInfo("Kot tonkijski", "Pochodzenie: Kanada i USA. Wygląd: średniej wielkości kot o krótkiej, przylegającej sierści i umaszczeniu pośrednim między burmskim a syjamskim; często ma aqua lub niebieskozielone oczy. Charakter: towarzyski, aktywny i inteligentny. Aktywność: potrzebuje zabawy i obecności domowników. Pielęgnacja: przeczesuj raz w tygodniu, kontroluj zęby, uszy i pazury.", "breed_tonkinese"),
    BreedInfo("Kot snowshoe", "Pochodzenie: USA. Wygląd: kot typu point, często z białymi łapami przypominającymi śnieżne buty i niebieskimi oczami. Charakter: zwykle przyjazny, aktywny i komunikatywny, choć każdy osobnik ma własny temperament. Aktywność: lubi zabawę, kontakt i miejsca do wspinania. Pielęgnacja: krótką sierść przeczesuj raz w tygodniu; dbaj o higienę zębów, uszu i pazurów.", "breed_snowshoe"),
    BreedInfo("Kot laPerm", "Pochodzenie: USA. Wygląd: rozpoznawalny po miękkiej, kręconej lub falistej sierści, która może być krótka albo długa. Charakter: zwykle przyjazny, ciekawski i kontaktowy. Aktywność: lubi zabawę oraz obserwowanie domowników. Pielęgnacja: czesz delikatnie i niezbyt często, aby nie niszczyć skrętu włosa; sprawdzaj, czy nie tworzą się kołtuny, i dbaj o uszy oraz pazury.", "breed_laperm"),
    BreedInfo("Kot selkirk rex", "Pochodzenie: USA. Wygląd: mocniejsza budowa i charakterystyczna kręcona sierść, zarówno krótka, jak i długa; loki mogą zmieniać się z wiekiem. Charakter: często cierpliwy, łagodny i towarzyski. Aktywność: lubi spokojną zabawę i kontakt z rodziną. Pielęgnacja: używaj delikatnego grzebienia, nie czesz zbyt intensywnie; sierść długowłosa wymaga częstszej kontroli kołtunów.", "breed_selkirk_rex"),
    BreedInfo("Kot peterbald", "Pochodzenie: Rosja. Wygląd: smukły kot o dużych uszach i różnym stopniu owłosienia — od niemal bezwłosego po krótką sierść. Charakter: często towarzyski, energiczny i mocno związany z człowiekiem. Aktywność: potrzebuje zabawy i ciepłych miejsc odpoczynku. Pielęgnacja: skóra kotów bezwłosych wymaga delikatnej higieny; chroń przed zimnem i słońcem, kontroluj uszy i pazury.", "breed_peterbald"),
    BreedInfo("Kot don sphynx", "Pochodzenie: Rosja. Wygląd: kot bezwłosy lub z niewielką ilością sierści, o muskularnej sylwetce i wyraźnych zmarszczkach. Charakter: często ciepłolubny, kontaktowy i aktywny. Pielęgnacja: regularnie, ale łagodnie oczyszczaj skórę zgodnie z jej potrzebami, kontroluj uszy i pazury; zapewnij ciepłe legowisko oraz ochronę przed słońcem i chłodem.", "breed_donskoy"),
    BreedInfo("Kot lykoi", "Pochodzenie: USA. Wygląd: rzadka rasa o częściowym owłosieniu i charakterystycznym wyglądzie przypominającym wilkołaka; ilość sierści może się zmieniać. Charakter: ciekawski, aktywny i często przywiązany do opiekuna. Aktywność: lubi zabawy i eksplorowanie otoczenia. Pielęgnacja: delikatnie kontroluj skórę i sierść, chroń przed słońcem oraz zimnem; regularnie sprawdzaj uszy i pazury.", "breed_lykoi"),
    BreedInfo("Kot neva masquerade", "Pochodzenie: Rosja; odmiana syberyjska o umaszczeniu point. Wygląd: mocna budowa, półdługa, gęsta sierść, niebieskie oczy i ciemniejsze znaczenia na pysku, łapach oraz ogonie. Charakter: zwykle przyjazny, ciekawski i aktywny. Pielęgnacja: czesz kilka razy w tygodniu, szczególnie w okresie linienia; kontroluj kołtuny, pazury i zęby.", "breed_neva_masquerade"),
    BreedInfo("Kot bambino", "Pochodzenie: USA; eksperymentalna odmiana powstała z połączenia cech sfinksa i kotów krótkonożnych. Wygląd: bardzo krótkie kończyny i zwykle brak sierści. Dobrostan: celowe utrwalanie krótkich kończyn i bezwłosości może wiązać się z ograniczeniami ruchu, problemami skórnymi i innymi obciążeniami zdrowotnymi. Nie jest polecany jako wybór hodowlany. Opieka: wymaga szczególnej uwagi weterynaryjnej, ochrony skóry i dostosowania otoczenia do możliwości ruchowych.", "breed_bambino"),
    BreedInfo("Kot toyger", "Pochodzenie: USA. Wygląd: krótkowłosy kot o wyraźnym, tygrysopodobnym pręgowaniu; mimo wyglądu ma domowe pochodzenie. Charakter: zwykle ciekawski, aktywny i towarzyski. Aktywność: zapewnij zabawy łowieckie, drapaki i codzienny kontakt z opiekunem. Pielęgnacja: krótką sierść przeczesuj raz w tygodniu, kontroluj uszy, zęby i pazury.", "breed_toyger")
)


private fun localizedBreedDescription(breed: BreedInfo): String = when (activeLanguage) {
    "en" -> "Origin and appearance: ${tr(breed.name)}. Breed traits vary between individual cats. Temperament and activity depend on socialisation, age and personality. Care: provide daily play, scratching and climbing opportunities, balanced nutrition, fresh water and regular veterinary check-ups. Grooming needs depend on coat type; check the coat, ears, teeth and claws regularly."
    "de" -> "Herkunft und Aussehen: ${tr(breed.name)}. Die Eigenschaften unterscheiden sich von Katze zu Katze. Temperament und Aktivität hängen von Sozialisation, Alter und Persönlichkeit ab. Pflege: Biete tägliches Spielen, Kratz- und Klettermöglichkeiten, ausgewogene Ernährung, frisches Wasser und regelmäßige tierärztliche Kontrollen. Der Pflegebedarf richtet sich nach dem Felltyp; kontrolliere Fell, Ohren, Zähne und Krallen regelmäßig."
    "cs" -> "Původ a vzhled: ${tr(breed.name)}. Vlastnosti se u jednotlivých koček liší. Povaha a aktivita závisí na socializaci, věku a osobnosti. Péče: zajistěte každodenní hru, škrabadla a možnosti lezení, vyváženou stravu, čerstvou vodu a pravidelné veterinární prohlídky. Potřeba péče závisí na typu srsti; pravidelně kontrolujte srst, uši, zuby a drápy."
    else -> breed.description
}

private const val REMINDER_CHANNEL_ID = "koci_swiat_reminders"
private const val REMINDER_SOUND_PREF = "reminder_sound"
private fun reminderChannelId(sound: String) = "koci_swiat_reminders_$sound"
private fun reminderSoundUri(sound: String): Uri? = when (sound) {
    "alarm" -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
    "silent" -> null
    else -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
}
private fun selectedReminderSound(context: Context): String =
    context.getSharedPreferences("koci_swiat_settings", Context.MODE_PRIVATE).getString(REMINDER_SOUND_PREF, "standard") ?: "standard"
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
private fun cancelCatReminder(context: Context, reminderId: Long) {
    val intent = Intent(context, ReminderReceiver::class.java).apply {
        action = "pl.kociswiat.app.REMINDER_$reminderId"
    }
    val pending = PendingIntent.getBroadcast(
        context, reminderId.toInt(), intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
    )
    if (pending != null) {
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
        pending.cancel()
    }
}
private fun scheduleCatReminder(context: Context, reminderId: Long, catName: String, kind: String, title: String, date: String, time: String, leadMinutes: Int, sound: String = selectedReminderSound(context)) {
    val eventTime = reminderTime(date, time) ?: return
    val triggerAt = eventTime - leadMinutes * 60_000L
    val intent = Intent(context, ReminderReceiver::class.java).apply {
        action = "pl.kociswiat.app.REMINDER_$reminderId"
        putExtra("reminder_id", reminderId.toInt()); putExtra("cat_name", catName)
        putExtra("kind", kind); putExtra("title", title); putExtra("event_date", date); putExtra("event_time", time)
        putExtra("reminder_sound", sound)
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
        val sound = intent.getStringExtra("reminder_sound") ?: selectedReminderSound(context)
        val channelId = reminderChannelId(sound)
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(channelId, "Przypomnienia o kocie", NotificationManager.IMPORTANCE_HIGH)
            channel.setSound(reminderSoundUri(sound), android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION).build())
            manager.createNotificationChannel(channel)
        }
        val cat = intent.getStringExtra("cat_name") ?: "Twój kot"
        val kind = intent.getStringExtra("kind") ?: "Ważny termin"
        val title = intent.getStringExtra("title") ?: kind
        val date = intent.getStringExtra("event_date") ?: ""
        val time = intent.getStringExtra("event_time") ?: ""
        val notification = NotificationCompat.Builder(context, channelId).setSmallIcon(R.drawable.ic_launcher)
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
    var editingCat by remember { mutableStateOf<Cat?>(null) }
    var deletingCat by remember { mutableStateOf<Cat?>(null) }
    var photoToRemoveRecord by remember { mutableStateOf<HealthRecord?>(null) }
    var healthRecordToDelete by remember { mutableStateOf<HealthRecord?>(null) }
    var entry by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf("Start") }
    var lastBackPressedAt by remember { mutableStateOf(0L) }
    var breedSearch by remember { mutableStateOf("") }
    var expandedBreed by remember { mutableStateOf<String?>(null) }
    var settingsOpen by remember { mutableStateOf(false) }
    var aboutOpen by remember { mutableStateOf(false) }
    var reminderCat by remember { mutableStateOf<Cat?>(null) }
    var editingReminder by remember { mutableStateOf<CatReminder?>(null) }
    var healthCat by remember { mutableStateOf<Cat?>(null) }
    var previewPhotoPath by remember { mutableStateOf<String?>(null) }
    var photoSourceOpen by remember { mutableStateOf(false) }
    var reminders by remember { mutableStateOf(db.reminders()) }
    var dataRevision by remember { mutableIntStateOf(0) }
    val appContext = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { db.migrateLegacyPhotosToPrivateStorage() }
        cats = db.cats()
        dataRevision++
    }
    val backupExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) runCatching { db.exportBackup(uri) }
            .onSuccess { Toast.makeText(appContext, "Kopia zapasowa została zapisana.", Toast.LENGTH_LONG).show() }
            .onFailure { Toast.makeText(appContext, "Błąd kopii: ${it.message}", Toast.LENGTH_LONG).show() }
    }
    val backupImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            db.restoreBackup(uri)
        }.onSuccess {
            cats = db.cats()
            reminders = db.reminders()
            selected = null
            dataRevision++
            reminders.forEach { r -> scheduleCatReminder(appContext, r.id, r.catName, r.kind, r.title, r.date, r.time, r.leadMinutes) }
            Toast.makeText(appContext, "Kopia została przywrócona.", Toast.LENGTH_LONG).show()
        }.onFailure { Toast.makeText(appContext, "Błąd przywracania: ${it.message}", Toast.LENGTH_LONG).show() }
    }
    val catProfileImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            db.importCatProfile(uri)
        }.onSuccess { importedCatId ->
            cats = db.cats()
            reminders = db.reminders()
            dataRevision++
            db.reminders().filter { it.catId == importedCatId }.forEach { reminder ->
                scheduleCatReminder(appContext, reminder.id, reminder.catName, reminder.kind, reminder.title, reminder.date, reminder.time, reminder.leadMinutes)
            }
            selected = cats.firstOrNull { it.id == importedCatId }
            tab = "Koty"
            Toast.makeText(appContext, "Profil kota został zaimportowany.", Toast.LENGTH_LONG).show()
        }.onFailure { Toast.makeText(appContext, "Nie udało się zaimportować profilu: ${it.message}", Toast.LENGTH_LONG).show() }
    }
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
        reminders = db.reminders()
        dataRevision++
    }

    fun shareCatProfile(cat: Cat) {
        runCatching {
            val file = db.exportCatProfile(cat.id)
            val uri = FileProvider.getUriForFile(appContext, appContext.packageName + ".fileprovider", file)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/zip"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Profil kota: ${cat.name}")
                putExtra(Intent.EXTRA_TEXT, "Przesyłam profil kota ${cat.name} z aplikacji Koci Świat.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            appContext.startActivity(Intent.createChooser(sendIntent, "Udostępnij profil kota"))
        }.onFailure {
            Toast.makeText(appContext, "Nie udało się przygotować profilu: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }

    val anyDialogOpen = add || editingCat != null || deletingCat != null || entry || settingsOpen || aboutOpen ||
        reminderCat != null || healthCat != null || previewPhotoPath != null || photoSourceOpen

    BackHandler(enabled = !anyDialogOpen) {
        if (tab != "Start") {
            tab = "Start"
            selected = null
            lastBackPressedAt = 0L
        } else {
            val now = System.currentTimeMillis()
            if (now - lastBackPressedAt < 2000L) {
                (appContext as? ComponentActivity)?.finish()
            } else {
                lastBackPressedAt = now
                Toast.makeText(appContext, "Naciśnij jeszcze raz Wstecz, aby wyjść", Toast.LENGTH_SHORT).show()
            }
        }
    }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val cat = selected
        if (uri != null && cat != null) {
            try {
                val privatePhoto = db.copyPhotoToPrivateStorage(uri)
                db.updateCatPhoto(cat.id, privatePhoto)
                refresh()
            } catch (_: Exception) { }
        }
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val cat = selected
        val uri = pendingCameraUri
        if (success && cat != null && uri != null) {
            val privatePhoto = runCatching { db.copyPhotoToPrivateStorage(uri) }.getOrNull()
            if (privatePhoto != null) {
                db.updateCatPhoto(cat.id, privatePhoto)
                refresh()
            } else Toast.makeText(appContext, "Nie udało się zapisać zdjęcia.", Toast.LENGTH_LONG).show()
        }
        pendingCameraUri = null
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
                    Text(tr("Koci Świat"), fontWeight = FontWeight.Black)
                    Text(tr("TWÓJ KOCI PAMIĘTNIK"), color = Muted, style = MaterialTheme.typography.labelSmall)
                }
            } }, actions = {
                IconButton(onClick = { settingsOpen = true }) { Icon(Icons.Filled.Settings, contentDescription = tr("Ustawienia"), tint = Orange) }
            }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Bg, titleContentColor = MainText))
        } },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF080808)) {
                val items = listOf("Start", "Koty", "Karmienie", "Waga", "Więcej")
                val labels = items
                val icons = listOf(Icons.Filled.Home, Icons.Filled.Pets, Icons.Filled.Restaurant, Icons.Filled.History, Icons.Filled.MoreHoriz)
                items.forEachIndexed { index, destination ->
                    NavigationBarItem(
                        selected = tab == destination,
                        onClick = { tab = destination },
                        icon = { Icon(icons[index], contentDescription = labels[index]) },
                        label = { Text(tr(labels[index]), maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Orange, selectedTextColor = Orange, indicatorColor = Orange.copy(alpha = 0.14f), unselectedIconColor = Muted, unselectedTextColor = Muted)
                    )
                }
            }
        },
        floatingActionButton = {
            if (tab == "Koty") FloatingActionButton(onClick = { add = true },
                containerColor = Orange, contentColor = Color.Black) { Icon(Icons.Filled.Add, contentDescription = tr("Dodaj kota")) }
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)) {
            if (tab == "Start") {
                item {
                    val heroId = appContext.resources.getIdentifier("start_hero", "drawable", appContext.packageName)
                    BoxWithConstraints(Modifier.fillMaxWidth().heightIn(min = 560.dp, max = 760.dp)) {
                        val heroHeight = maxHeight * 0.43f
                        Box(Modifier.fillMaxWidth().height(heroHeight).clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))) {
                            if (heroId != 0) {
                                Image(bitmap = BitmapFactory.decodeResource(appContext.resources, heroId)!!.asImageBitmap(),
                                    contentDescription = tr("Kot na stronie głównej"), modifier = Modifier.fillMaxSize(),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                            } else Box(Modifier.fillMaxSize().background(Color(0xFF382517)))
                            Box(Modifier.fillMaxSize().background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0x660B0806),
                                        Color(0x44F07820),
                                        Color(0x990B0806)
                                    )
                                )
                            ))
                            Row(Modifier.align(Alignment.TopStart).padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(42.dp).background(Orange, CircleShape), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Pets, contentDescription = null, tint = Color.Black, modifier = Modifier.size(27.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(tr("Koci Świat"), color = Color.White, fontWeight = FontWeight.Black, style = MaterialTheme.typography.headlineSmall)
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { settingsOpen = true }) { Icon(Icons.Filled.Settings, contentDescription = tr("Ustawienia"), tint = Color.White) }
                            }
                            Text(tr("Twój pomocnik w opiece nad kotem"), color = Color.White,
                                modifier = Modifier.align(Alignment.BottomStart).padding(17.dp),
                                style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                        }
                        Column(Modifier.fillMaxWidth().padding(top = heroHeight - 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    HomeTile(tr("Moje koty"), "🐈", Modifier.weight(1f).height(82.dp)) { tab = "Koty" }
                                    HomeTile(tr("Karmienie"), "🥣", Modifier.weight(1f).height(82.dp)) { tab = "Karmienie" }
                                    HomeTile(tr("Waga"), "📈", Modifier.weight(1f).height(82.dp)) { tab = "Waga" }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    HomeTile(tr("Zdrowie"), "💗", Modifier.weight(1f).height(82.dp)) { tab = "Zdrowie" }
                                    HomeTile(tr("Przypomnienia"), "🔔", Modifier.weight(1f).height(82.dp)) { tab = "Przypomnienia" }
                                    HomeTile(tr("Rasy kotów"), "🐾", Modifier.weight(1f).height(82.dp)) { tab = "Rasy" }
                                }
                            }
                            HomeTile("Książeczka zdrowia", "📖", Modifier.fillMaxWidth()) { tab = "Zdrowie" }
                            Spacer(Modifier.height(2.dp))
                            HomeTile(tr("Kalkulator ciąży kotki"), "🤰", Modifier.fillMaxWidth()) { tab = "Ciąża" }

                        }
                    }
                }
            } else {
                item { Text(tr(when(tab) {
                    "Koty" -> "Moje koty"; "Karmienie" -> "Karmienie"; "Waga" -> "Waga"
                    "Więcej" -> "Więcej"; "Zdrowie" -> "Zdrowie"; "Przypomnienia" -> "Przypomnienia"; "Ciąża" -> "Kalkulator ciąży kotki"
                    "Historia" -> "Historia"; else -> "Rasy kotów"
                }), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            }
            if (tab != "Start") {
                item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tile(tr("MOJE KOTY"), cats.size.toString(), "🐾", Modifier.weight(1f))
                    Tile(tr("Z WAGĄ"), cats.count { it.weight.isNotBlank() }.toString(), "📊", Modifier.weight(1f))
                } }
                if (tab != "Przypomnienia") item { Text(tr(when(tab) {
                    "Koty" -> "Twoje koty"; "Opieka" -> "Centrum opieki"
                    "Historia" -> "Historia"; "Rasy" -> "Katalog ras kotów"
                    else -> tab
                }), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            }

            when (tab) {
                "Start" -> { }
                "Ciąża" -> { item { PregnancyCalculator(cats) } }
                "Koty" -> {
                    item {
                        OutlinedButton(
                            onClick = { catProfileImportLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("📥  Importuj profil kota z pliku", color = Orange, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (cats.isEmpty()) item { InfoCard(tr("Nie masz jeszcze kotów"), tr("Naciśnij +, aby dodać pierwszego mruczka lub zaimportuj profil z pliku.")) }
                    items(cats, key = { it.id }) { cat ->
                        Card(onClick = { selected = if (selected?.id == cat.id) null else cat },
                            colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(18.dp)) {
                            Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                                CatPhoto(cat.photoPath, Modifier.size(72.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFF49301B), RoundedCornerShape(22.dp)))
                                Spacer(Modifier.width(13.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                        Text(cat.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                        if (cat.gender == "Kocur") {
                                            Text("♂", color = Color(0xFF42A5F5), fontSize = 23.sp, fontWeight = FontWeight.Bold)
                                        } else if (cat.gender == "Kotka") {
                                            Text("♀", color = Color(0xFFE879B9), fontSize = 23.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Text(if (cat.breed.isBlank()) tr("Rasa niepodana") else cat.breed, color = Muted)
                                    Text(if (cat.weight.isBlank()) tr("Waga: brak pomiaru") else tr("Waga: ") + cat.weight, color = Orange)
                                }
                                Text("›", color = Orange, style = MaterialTheme.typography.headlineMedium)
                            }
                        }
                        if (selected?.id == cat.id) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF292929)),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Column(
                                    Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(tr("PROFIL KOTA"), color = Orange,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold)
                                            Text(tr("Wszystko o Twoim mruczku"), color = Muted,
                                                style = MaterialTheme.typography.bodySmall)
                                        }
                                        Icon(Icons.Filled.Pets, contentDescription = null, tint = Orange)
                                    }
                                    OutlinedButton(
                                        onClick = { shareCatProfile(cat) },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text("↗  Udostępnij profil kota", color = Orange, fontWeight = FontWeight.SemiBold)
                                    }

                                    // Zdjęcie ma własny, stały obszar. Żadne opisy nie są na nim nakładane.
                                    CatPhoto(
                                        cat.photoPath,
                                        Modifier.fillMaxWidth().height(250.dp)
                                            .clip(RoundedCornerShape(24.dp))
                                    )

                                    Column(
                                        Modifier.fillMaxWidth()
                                            .background(CardBg, RoundedCornerShape(16.dp))
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(cat.name, color = MainText,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.headlineSmall)
                                        Divider(color = Orange.copy(alpha = 0.25f))
                                        Text(tr("PODSTAWOWE INFORMACJE"), color = Orange,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold)

                                        ProfileInfoRow("Płeć", if (cat.gender.isBlank()) "Nie podano" else cat.gender)
                                        if (cat.breed.isNotBlank()) {
                                            ProfileInfoRow("Rasa", cat.breed)
                                        }
                                        if (cat.birth.isNotBlank()) {
                                            ProfileInfoRow("Data urodzenia", cat.birth)
                                        }
                                        ProfileInfoRow(
                                            "Aktualna waga",
                                            if (cat.weight.isBlank()) "Brak pomiaru" else cat.weight
                                        )
                                    }

                                    if (cat.gender == "Kotka" &&
                                        (cat.litterCount > 0 || cat.litterDate.isNotBlank() || cat.litterNotes.isNotBlank())
                                    ) {
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = Color(0xFFE879B9).copy(alpha = 0.10f)),
                                            shape = RoundedCornerShape(16.dp),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE879B9).copy(alpha = 0.35f))
                                        ) {
                                            Column(
                                                Modifier.fillMaxWidth().padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(9.dp)
                                            ) {
                                                Text("🐾  MIOT KOTKI", color = Color(0xFFE879B9),
                                                    fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                                if (cat.litterDate.isNotBlank()) {
                                                    ProfileInfoRow("Data porodu / miotu", cat.litterDate)
                                                }
                                                if (cat.litterCount > 0) {
                                                    ProfileInfoRow("Liczba kociąt", cat.litterCount.toString())
                                                }
                                                if (cat.litterNotes.isNotBlank()) {
                                                    ProfileInfoRow("Informacje o miocie", cat.litterNotes)
                                                }
                                            }
                                        }
                                    }

                                    if (cat.notes.isNotBlank()) {
                                        Column(
                                            Modifier.fillMaxWidth()
                                                .background(CardBg, RoundedCornerShape(16.dp))
                                                .padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(tr("O MOIM KOCIE"), color = Orange,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold)
                                            Text(cat.notes, color = MainText,
                                                style = MaterialTheme.typography.bodyLarge,
                                                lineHeight = 24.sp)
                                        }
                                    } else {
                                        Text(tr("Dodaj kilka słów o charakterze, ulubionych zabawach i zwyczajach kota."),
                                            color = Muted, style = MaterialTheme.typography.bodySmall)
                                    }

                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { editingCat = cat }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("Edytuj kota") }
                                        OutlinedButton(onClick = { deletingCat = cat }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("Usuń kota") }
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(onClick = { photoSourceOpen = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text(tr("Zmień zdjęcie")) }
                                        OutlinedButton(onClick = { entry = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text(tr("Dodaj wpis")) }
                                    }

                                    Divider(color = Muted.copy(alpha = 0.22f))
                                    Text(tr("Historia"), color = MainText,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold)
                                    val history = db.history(cat.id)
                                    if (history.isEmpty()) {
                                        Text(tr("Nie dodano jeszcze żadnych wpisów."),
                                            color = Muted, style = MaterialTheme.typography.bodyMedium)
                                    } else {
                                        history.forEach { item ->
                                            Row(
                                                Modifier.fillMaxWidth()
                                                    .background(CardBg, RoundedCornerShape(12.dp))
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Text("•", color = Orange,
                                                    modifier = Modifier.padding(end = 8.dp))
                                                Text(item, color = Muted,
                                                    modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }

                                    val weights = db.weightMeasurements(cat.id)
                                    if (weights.size > 1) {
                                        Text(tr("Historia masy ciała"), color = Orange,
                                            fontWeight = FontWeight.Bold)
                                        WeightChart(weights)
                                    }

                                    Divider(color = Orange.copy(alpha = 0.3f))
                                    Text("Książeczka zdrowia", color = Orange,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold)
                                    val healthRecords = remember(cat.id, dataRevision) { db.healthRecords(cat.id) }
                                    if (healthRecords.isEmpty()) {
                                        Text("Brak wpisów w książeczce zdrowia.",
                                            color = Muted, style = MaterialTheme.typography.bodyMedium)
                                    } else {
                                        healthRecords.forEach { record ->
                                            Column(
                                                Modifier.fillMaxWidth()
                                                    .background(CardBg, RoundedCornerShape(12.dp))
                                                    .padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(record.kind, color = Orange, fontWeight = FontWeight.Bold)
                                                Text(record.date, color = Muted,
                                                    style = MaterialTheme.typography.labelSmall)
                                                Text(record.details, color = MainText)
                                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                                    TextButton(onClick = { healthRecordToDelete = record }) {
                                                        Text("Usuń cały wpis", color = Color(0xFFE57373))
                                                    }
                                                }
                                                if (record.photoPath.isNotBlank()) {
                                                    CatPhoto(
                                                        record.photoPath,
                                                        Modifier.size(width = 116.dp, height = 116.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .clickable { previewPhotoPath = record.photoPath }
                                                    )
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        TextButton(onClick = { previewPhotoPath = record.photoPath }) {
                                                            Text("Powiększ zdjęcie", color = Orange)
                                                        }
                                                        TextButton(onClick = { photoToRemoveRecord = record }) {
                                                            Text("Usuń zdjęcie", color = Color(0xFFE57373))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                "Karmienie" -> {
                    if (cats.isEmpty()) item { InfoCard(tr("Dodaj kota"), tr("Utwórz profil kota, aby zapisywać karmienie.")) }
                    items(cats, key = { "feeding-${it.id}-$dataRevision" }) { cat ->
                        val feed = db.history(cat.id).filter { it.startsWith("Karmienie:") }
                        Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CatPhoto(cat.photoPath, Modifier.size(52.dp).clip(RoundedCornerShape(18.dp)))
                                    Spacer(Modifier.width(10.dp))
                                    Text(cat.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    Button(onClick = { selected = cat; entry = true }, colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Color.Black)) { Text(tr("Dodaj wpis")) }
                                }
                                if (feed.isEmpty()) Text(tr("Brak zapisanych karmień"), color = Muted)
                                else feed.take(4).forEach { Text(it, color = Muted) }
                            }
                        }
                    }
                }
                "Waga" -> {
                    if (cats.isEmpty()) item { InfoCard(tr("Dodaj kota"), tr("Utwórz profil, aby zapisywać pomiary wagi.")) }
                    items(cats, key = { "weight-${it.id}-$dataRevision" }) { cat ->
                        val weights = db.weightMeasurements(cat.id)
                        Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CatPhoto(cat.photoPath, Modifier.size(52.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(cat.name, fontWeight = FontWeight.Bold)
                                        Text(if (cat.weight.isBlank()) tr("Brak pomiaru") else cat.weight, color = Orange)
                                    }
                                    Button(onClick = { selected = cat; entry = true }, colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Color.Black)) { Text(tr("Dodaj pomiar")) }
                                }
                                if (weights.size > 1) {
                                    WeightChart(weights)
                                    Text(tr("Historia pomiarów"), color = Orange, fontWeight = FontWeight.Bold)
                                    weights.asReversed().forEach { measurement ->
                                        Row(Modifier.fillMaxWidth().background(Color(0xFF292929), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(measurement.date, color = Muted, modifier = Modifier.weight(1f))
                                            Text(String.format(Locale.getDefault(), "%.2f kg", measurement.value), color = MainText, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                } else if (weights.size == 1) {
                                    Text(tr("Ostatni pomiar: ") + "${weights.first().date} • ${String.format(Locale.getDefault(), "%.2f kg", weights.first().value)}", color = Muted)
                                }
                            }
                        }
                    }
                }
                "Więcej" -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            MoreTile(tr("Zdrowie"), tr("Notatki zdrowotne i profilaktyka")) { tab = "Zdrowie" }
                            MoreTile(tr("Przypomnienia"), tr("Wizyty u weterynarza i szczepienia")) { tab = "Przypomnienia" }
                            MoreTile(tr("Rasy kotów"), tr("Zdjęcia i opisy ras")) { tab = "Rasy" }
                            MoreTile(tr("Historia"), tr("Wszystkie zapisane wpisy")) { tab = "Historia" }
                            MoreTile(tr("Ustawienia"), tr("Wygląd i wielkość czcionki")) { settingsOpen = true }
                        }
                    }
                }
                "Zdrowie" -> {
                    item { InfoCard("Kocia książeczka zdrowia", "Zapisuj szczepienia, wizyty, leki, wyniki badań i dodawaj zdjęcia dokumentów lub zmian.") }
                    item { Button(onClick = { tab = "Przypomnienia" }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Color.Black)) { Text(tr("Wizyty i szczepienia")) } }
                    items(cats, key = { "health-${it.id}" }) { cat ->
                        val records = remember(cat.id, dataRevision) { db.healthRecords(cat.id) }
                        Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CatPhoto(cat.photoPath, Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)))
                                    Spacer(Modifier.width(10.dp))
                                    Text(cat.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    Button(onClick = { healthCat = cat }, colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Color.Black)) { Text("Dodaj wpis") }
                                }
                                if (records.isEmpty()) Text("Książeczka zdrowia jest jeszcze pusta.", color = Muted)
                                records.forEach { record ->
                                    Column(Modifier.fillMaxWidth().background(Bg, RoundedCornerShape(12.dp)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(record.kind, color = Orange, fontWeight = FontWeight.Bold)
                                        Text(record.date, color = Muted, style = MaterialTheme.typography.labelSmall)
                                        Text(record.details, color = MainText)
                                        if (record.photoPath.isNotBlank()) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                CatPhoto(record.photoPath, Modifier.size(width = 116.dp, height = 116.dp).clip(RoundedCornerShape(10.dp)).clickable { previewPhotoPath = record.photoPath })
                                                OutlinedButton(onClick = { previewPhotoPath = record.photoPath }) { Text("Powiększ zdjęcie") }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                "Opieka" -> {
                    item { InfoCard(tr("Codzienna opieka"), tr("Dodawaj pomiary wagi, karmienie i informacje o zdrowiu. Wszystkie wpisy są zapisywane na tym urządzeniu.")) }
                    item { Button(onClick = { tab = "Przypomnienia" }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Color.Black)) { Text(tr("Wizyty u weterynarza i szczepienia")) } }
                    items(cats, key = { "care-${it.id}" }) { cat ->
                        Card(colors = CardDefaults.cardColors(containerColor = CardBg)) {
                            Column(Modifier.padding(14.dp)) {
                                Text(cat.name, fontWeight = FontWeight.Bold)
                                Text(if (cat.weight.isBlank()) tr("Brak pomiaru wagi") else tr("Ostatnia waga: ") + cat.weight, color = Muted)
                                TextButton(onClick = { selected = cat; tab = "Koty"; entry = true }) { Text(tr("Dodaj wpis"), color = Orange) }
                            }
                        }
                    }
                }
                "Przypomnienia" -> {
                    item { InfoCard(tr("Ważne terminy"), tr("Dodaj przypomnienia o lekach, wizytach u groomera, weterynarza i szczepieniach. Telefon powiadomi Cię przed wybranym terminem.")) }
                    if (cats.isEmpty()) item { InfoCard(tr("Dodaj kota"), tr("Najpierw utwórz profil kota.")) }
                    items(cats, key = { "reminder-cat-" + it.id }) { cat ->
                        Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp)) {
                            Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                                CatPhoto(cat.photoPath, Modifier.size(52.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(cat.name, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                                Button(onClick = { reminderCat = cat }, colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Color.Black)) { Text(tr("Dodaj termin")) }
                            }
                        }
                    }
                    item { Text(tr("Zapisane terminy"), color = Orange, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium) }
                    items(reminders, key = { "reminder-" + it.id }) { r ->
                        Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp)) {
                            Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(r.kind + ": " + r.catName, fontWeight = FontWeight.Bold)
                                    Text(r.title, color = Muted)
                                    Text(r.date + " • " + r.time, color = Orange)
                                    Text(tr("Powiadomienie: ") + tr(reminderLeadLabel(r.leadMinutes)), color = Muted, style = MaterialTheme.typography.labelSmall)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    TextButton(onClick = { editingReminder = r }) { Text("Edytuj", color = Orange) }
                                    TextButton(onClick = { cancelCatReminder(appContext, r.id); db.deleteReminder(r.id); reminders = db.reminders() }) { Text(tr("Usuń"), color = Orange) }
                                }
                            }
                        }
                    }
                }
                "Historia" -> {
                    val rows = cats.flatMap { c -> db.history(c.id).map { c.name to it } }
                    if (rows.isEmpty()) item { InfoCard(tr("Historia jest pusta"), tr("Dodane pomiary i notatki pojawią się tutaj.")) }
                    items(rows) { (name, value) ->
                        Card(colors = CardDefaults.cardColors(containerColor = CardBg)) {
                            Column(Modifier.padding(14.dp)) { Text(name, color = Orange, fontWeight = FontWeight.Bold); Text(value, color = Muted) }
                        }
                    }
                }
                "Rasy" -> {
                    item {
                        OutlinedTextField(value = breedSearch, onValueChange = { breedSearch = it },
                            modifier = Modifier.fillMaxWidth(), label = { Text(tr("Szukaj rasy")) }, singleLine = true)
                    }
                    items(breedList.filter { it.name.contains(breedSearch, ignoreCase = true) }) { breed ->
                        Card(onClick = { expandedBreed = if (expandedBreed == breed.name) null else breed.name },
                            modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = CardBg),
                            shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Orange.copy(alpha = 0.35f))) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                BreedPhoto(breed.imageName, Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(14.dp)))
                                Text(tr(breed.name), fontWeight = FontWeight.Bold, color = MainText, style = MaterialTheme.typography.titleMedium)
                                if (expandedBreed == breed.name) {
                                    Text(localizedBreedDescription(breed), color = Muted, style = MaterialTheme.typography.bodyMedium)
                                    Text(tr("Zwiń opis  ˄"), color = Orange, style = MaterialTheme.typography.labelMedium)
                                } else Text(tr("Zobacz pełny opis  ›"), color = Orange, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
    if (settingsOpen) SettingsDialog(
        theme = activeTheme, fontScale = activeFontScale, language = activeLanguage,
        onTheme = { activeTheme = it; db.saveTheme(it) },
        onFontScale = { activeFontScale = it; db.saveFontScale(it) },
        onLanguage = { activeLanguage = it; appContext.getSharedPreferences("koci_swiat_settings", Context.MODE_PRIVATE).edit().putString("app_language", it).apply() },
        onAbout = { settingsOpen = false; aboutOpen = true },
        onBackup = { backupExportLauncher.launch("Koci-Swiat-kopia.zip") },
        onRestore = { backupImportLauncher.launch(arrayOf("application/zip", "application/octet-stream")) },
        onDismiss = { settingsOpen = false }
    )
    if (aboutOpen) AboutDialog(onDismiss = { aboutOpen = false })
    previewPhotoPath?.let { path ->
        Dialog(onDismissRequest = { previewPhotoPath = null }) {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CardBg)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Podgląd zdjęcia", color = Orange, fontWeight = FontWeight.Bold)
                    ZoomablePhotoView(context = appContext).also { view ->
                        view.contentDescription = "Powiększane zdjęcie"
                        view.layoutParams = android.view.ViewGroup.LayoutParams(
                            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                            (appContext.resources.displayMetrics.heightPixels * 0.62f).toInt()
                        )
                        try { view.setImageURI(Uri.parse(path)) } catch (_: Exception) { view.setImageDrawable(null) }
                    }.let { zoomView ->
                        AndroidView(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 260.dp, max = 620.dp),
                            factory = { zoomView },
                            update = { }
                        )
                    }
                    TextButton(onClick = { previewPhotoPath = null }, modifier = Modifier.align(Alignment.End)) {
                        Text(tr("Zamknij"), color = Orange)
                    }
                }
            }
        }
    }
    healthCat?.let { cat ->
        AddHealthRecordDialog(cat = cat, onDismiss = { healthCat = null }) { kind, date, details, photo ->
            val privatePhoto = if (photo.isNotBlank()) runCatching {
                db.copyPhotoToPrivateStorage(Uri.parse(photo))
            }.getOrElse {
                Toast.makeText(appContext, "Nie udało się skopiować zdjęcia: ${it.message}", Toast.LENGTH_LONG).show()
                ""
            } else ""
            db.addHealthRecord(cat.id, kind, date, details, privatePhoto)
            // Refresh Compose state so the newly saved record and its photo appear immediately.
            refresh()
            healthCat = null
        }
    }
    editingReminder?.let { reminder ->
        val cat = cats.firstOrNull { it.id == reminder.catId }
        if (cat != null) ReminderDialog(
            cat = cat, initialSound = selectedReminderSound(appContext), existing = reminder,
            onDismiss = { editingReminder = null }
        ) { kind, title, date, time, lead, sound ->
            appContext.getSharedPreferences("koci_swiat_settings", Context.MODE_PRIVATE).edit().putString(REMINDER_SOUND_PREF, sound).apply()
            cancelCatReminder(appContext, reminder.id)
            db.updateReminder(reminder.id, kind, title, date, time, lead)
            scheduleCatReminder(appContext, reminder.id, cat.name, kind, title, date, time, lead, sound)
            reminders = db.reminders()
            editingReminder = null
        }
    }
    reminderCat?.let { cat ->
        ReminderDialog(cat = cat, initialSound = selectedReminderSound(appContext), onDismiss = { reminderCat = null }) { kind, title, date, time, lead, sound ->
            appContext.getSharedPreferences("koci_swiat_settings", Context.MODE_PRIVATE).edit().putString(REMINDER_SOUND_PREF, sound).apply()
            val id = db.addReminder(cat.id, kind, title, date, time, lead)
            if (id > 0) scheduleCatReminder(appContext, id, cat.name, kind, title, date, time, lead, sound)
            reminders = db.reminders()
            reminderCat = null
        }
    }
    if (photoSourceOpen) PhotoSourceDialog(
        onGallery = { photoSourceOpen = false; photoPicker.launch(arrayOf("image/*")) },
        onCamera = {
            photoSourceOpen = false
            runCatching { createCameraPhotoUri(appContext) }.onSuccess { uri ->
                pendingCameraUri = uri
                cameraLauncher.launch(uri)
            }
        },
        onDismiss = { photoSourceOpen = false }
    )
    healthRecordToDelete?.let { record ->
        AlertDialog(
            onDismissRequest = { healthRecordToDelete = null },
            shape = RoundedCornerShape(24.dp), containerColor = CardBg,
            title = { Text("Usunąć cały wpis?", color = Orange, fontWeight = FontWeight.Bold) },
            text = { Text("Czy na pewno chcesz usunąć wpis: " + record.kind + " z dnia " + record.date + "? Zostaną usunięte jego dane, opis i załączone zdjęcie. Tej operacji nie można cofnąć.", color = MainText) },
            confirmButton = { TextButton(onClick = {
                db.deleteHealthRecord(record.id)
                refresh()
                healthRecordToDelete = null
            }) { Text("Usuń wpis", color = Color(0xFFE57373)) } },
            dismissButton = { TextButton(onClick = { healthRecordToDelete = null }) { Text("Anuluj", color = Orange) } }
        )
    }
    photoToRemoveRecord?.let { record ->
        AlertDialog(
            onDismissRequest = { photoToRemoveRecord = null },
            shape = RoundedCornerShape(24.dp), containerColor = CardBg,
            title = { Text("Usunąć zdjęcie?", color = Orange, fontWeight = FontWeight.Bold) },
            text = { Text("Zdjęcie zostanie usunięte z tego wpisu książeczki zdrowia. Sam wpis i jego opis pozostaną bez zmian.", color = MainText) },
            confirmButton = { TextButton(onClick = {
                db.updateHealthRecordPhoto(record.id, "")
                refresh()
                photoToRemoveRecord = null
            }) { Text("Usuń zdjęcie", color = Color(0xFFE57373)) } },
            dismissButton = { TextButton(onClick = { photoToRemoveRecord = null }) { Text("Anuluj", color = Orange) } }
        )
    }
    if (add) AddCatDialog(onDismiss = { add = false }) { n,b,d,note,gender,litterDate,litterCount,litterNotes -> db.addCat(n,b,d,note,gender,litterDate,litterCount,litterNotes); refresh(); add = false; playCatSavedSound() }
    editingCat?.let { cat ->
        AddCatDialog(cat = cat, onDismiss = { editingCat = null }) { n,b,d,note,gender,litterDate,litterCount,litterNotes ->
            db.updateCat(cat.id, n,b,d,note,gender,litterDate,litterCount,litterNotes)
            refresh()
            editingCat = null
        }
    }
    deletingCat?.let { cat ->
        AlertDialog(
            onDismissRequest = { deletingCat = null },
            shape = RoundedCornerShape(24.dp), containerColor = CardBg,
            title = { Text("Usunąć kota?", color = Orange, fontWeight = FontWeight.Bold) },
            text = { Text("Czy na pewno chcesz usunąć profil ${cat.name}? Usunięte zostaną również jego wpisy, pomiary, zdjęcia w książeczce i przypomnienia. Tej operacji nie można cofnąć.", color = MainText) },
            confirmButton = { TextButton(onClick = {
                reminders.filter { it.catId == cat.id }.forEach { cancelCatReminder(appContext, it.id) }
                db.deleteCat(cat.id)
                selected = null
                refresh()
                deletingCat = null
            }) { Text("Usuń", color = Color(0xFFE57373)) } },
            dismissButton = { TextButton(onClick = { deletingCat = null }) { Text("Anuluj", color = Orange) } }
        )
    }
    if (entry && selected != null) EntryDialog({ entry = false }) { kind,value ->
        selected?.let { db.addEntry(it.id,kind,value) }; refresh(); entry = false
    }
}



@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsDialog(theme: String, fontScale: Float, language: String, onTheme: (String) -> Unit,
                           onFontScale: (Float) -> Unit, onLanguage: (String) -> Unit, onAbout: () -> Unit,
                           onBackup: () -> Unit, onRestore: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        shape = RoundedCornerShape(28.dp),
        containerColor = CardBg,
        titleContentColor = Orange,
        textContentColor = MainText,
        tonalElevation = 12.dp,
        
        onDismissRequest = onDismiss,
        title = { Text(tr("Ustawienia aplikacji")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Kopia zapasowa", color = Orange, fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = onBackup, modifier = Modifier.fillMaxWidth()) { Text("Zapisz kopię zapasową") }
                OutlinedButton(onClick = onRestore, modifier = Modifier.fillMaxWidth()) { Text("Przywróć kopię zapasową") }
                Text("Kopia obejmuje profile kotów, wpisy, przypomnienia i książeczki zdrowia.", color = Muted, style = MaterialTheme.typography.bodySmall)
                Divider()
                Text(tr("Motyw"), fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf("Ciemny", "Jasny", "Pomarańczowy").forEach { option ->
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .background(if (theme == option) Orange.copy(alpha = 0.13f) else Color.Transparent, RoundedCornerShape(14.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = theme == option, onClick = { onTheme(option) })
                            Text(tr(option), color = if (theme == option) Orange else MainText,
                                fontWeight = if (theme == option) FontWeight.SemiBold else FontWeight.Normal)
                        }
                    }
                }
                Divider()
                Text(tr("Język aplikacji"), fontWeight = FontWeight.Bold)
                var languageExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = languageExpanded, onExpandedChange = { languageExpanded = !languageExpanded }) {
                    OutlinedTextField(value = appLanguages.firstOrNull { it.first == language }?.second ?: "Polski", onValueChange = {}, readOnly = true,
                        label = { Text(tr("Język aplikacji")) }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = languageExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth())
                    ExposedDropdownMenu(expanded = languageExpanded, onDismissRequest = { languageExpanded = false }) {
                        appLanguages.forEach { (code, name) -> DropdownMenuItem(text = { Text(name) }, onClick = { onLanguage(code); languageExpanded = false }) }
                    }
                }
                Divider()
                Text(tr("Wielkość czcionki"), fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Mała" to 0.9f, "Normalna" to 1f, "Duża" to 1.15f).forEach { (label, scale) ->
                        FilterChip(selected = fontScale == scale, onClick = { onFontScale(scale) }, label = { Text(tr(label)) })
                    }
                }
            }
        },
        confirmButton = { Row(verticalAlignment = Alignment.CenterVertically) { TextButton(onClick = onAbout) { Text(tr("O aplikacji")) }; TextButton(onClick = onDismiss) { Text(tr("Gotowe")) } } }
    )
}


@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val photoCredits = remember {
        runCatching {
            context.assets.open("breed_photo_credits.txt").bufferedReader().use { it.readText() }
        }.getOrElse { "Wykaz licencji zdjęć będzie dostępny po pobraniu zdjęć podczas budowania aplikacji." }
    }
    AlertDialog(
        shape = RoundedCornerShape(28.dp),
        containerColor = CardBg,
        titleContentColor = Orange,
        textContentColor = MainText,
        tonalElevation = 12.dp,
        
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Pets, contentDescription = null, tint = Orange) },
        title = { Text(tr("Koci Świat")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(tr("Twój pomocnik w codziennej opiece nad kotem."))
                Divider()
                Text(tr("Twórca"), color = Muted, style = MaterialTheme.typography.labelMedium)
                Text("Tomasz Zwierzchowski", fontWeight = FontWeight.Bold, color = Orange,
                    style = MaterialTheme.typography.titleMedium)
                Text(tr("Wersja aplikacji 1.0"), color = Muted)
                Text(tr("Aplikacja pomaga prowadzić profile kotów, zapisywać wagę, karmienie i informacje o zdrowiu oraz korzystać z katalogu ras."))
                Text(tr("Dane kotów są przechowywane lokalnie na urządzeniu."), color = Muted,
                    style = MaterialTheme.typography.bodySmall)
                Divider()
                Text(tr("Źródła zdjęć i licencje"), color = Orange, fontWeight = FontWeight.Bold)
                Text(photoCredits, color = Muted, style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState()))
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("Zamknij")) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderDialog(cat: Cat, initialSound: String, existing: CatReminder? = null, onDismiss: () -> Unit, onSave: (String, String, String, String, Int, String) -> Unit) {
    var kind by remember(existing?.id) { mutableStateOf(existing?.kind ?: "Szczepienie") }
    var title by remember(existing?.id) { mutableStateOf(existing?.title ?: "") }
    var date by remember(existing?.id) { mutableStateOf(existing?.date ?: "") }
    var time by remember(existing?.id) { mutableStateOf(existing?.time ?: "10:00") }
    var lead by remember(existing?.id) { mutableIntStateOf(existing?.leadMinutes ?: 1440) }
    var sound by remember { mutableStateOf(initialSound) }
    val context = androidx.compose.ui.platform.LocalContext.current
    var previewRingtone by remember { mutableStateOf<android.media.Ringtone?>(null) }
    DisposableEffect(Unit) {
        onDispose { previewRingtone?.stop() }
    }
    var datePickerOpen by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()
    AlertDialog(
        shape = RoundedCornerShape(28.dp), containerColor = CardBg,
        titleContentColor = Orange, textContentColor = MainText, tonalElevation = 12.dp,
        onDismissRequest = {
            previewRingtone?.stop()
            previewRingtone = null
            onDismiss()
        },
        title = { Text((if (existing == null) tr("Nowy termin – ") else "Edytuj przypomnienie – ") + cat.name) },
        text = {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(tr("Rodzaj przypomnienia"), fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(
                        listOf("Szczepienie", "Wizyta u weterynarza"),
                        listOf("Podanie leku", "Wizyta u groomera")
                    ).forEach { options ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            options.forEach { option ->
                                FilterChip(selected = kind == option, onClick = { kind = option },
                                    label = { Text(option) })
                            }
                        }
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it },
                    label = { Text(tr("Opis terminu")) }, placeholder = { Text(when (kind) { "Podanie leku" -> "Np. podać 1 tabletkę"; "Wizyta u groomera" -> "Np. strzyżenie i czesanie"; "Wizyta u weterynarza" -> "Np. kontrola zdrowia"; else -> "Np. szczepienie przypominające" }) },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = date, onValueChange = {}, readOnly = true,
                    label = { Text(tr(if (kind == "Podanie leku") "Data podania leku" else "Data terminu")) }, placeholder = { Text(tr("Wybierz dzień z kalendarza")) },
                    trailingIcon = { IconButton(onClick = { datePickerOpen = true }) { Icon(Icons.Filled.History, contentDescription = tr("Otwórz kalendarz"), tint = Orange) } },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = time, onValueChange = { input -> time = input.filter { it.isDigit() || it == ':' }.take(5) },
                    label = { Text(tr("Godzina")) }, placeholder = { Text("10:00") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(tr("Kiedy przypomnieć?"), fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    listOf("Tydzień wcześniej" to 10080, "Dzień wcześniej" to 1440, "Godzinę wcześniej" to 60, "W chwili terminu" to 0).forEach { (label, minutes) ->
                        Row(verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().background(if (lead == minutes) Orange.copy(alpha = 0.10f) else Color.Transparent, RoundedCornerShape(12.dp)).padding(horizontal = 8.dp)) {
                            RadioButton(selected = lead == minutes, onClick = { lead = minutes })
                            Text(tr(label), color = if (lead == minutes) Orange else MainText, fontWeight = if (lead == minutes) FontWeight.SemiBold else FontWeight.Normal)
                        }
                    }
                }
                Text("Dźwięk przypomnienia", color = Orange, fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("standard" to "Delikatny", "alarm" to "Alarmowy", "silent" to "Bez dźwięku").forEach { (value, label) ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = if (sound == value) Orange.copy(alpha = 0.10f) else Color(0xFF292929)),
                            border = androidx.compose.foundation.BorderStroke(
                                if (sound == value) 1.5.dp else 1.dp,
                                if (sound == value) Orange else Muted.copy(alpha = 0.25f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = sound == value, onClick = { sound = value })
                                Text(
                                    label,
                                    color = if (sound == value) Orange else MainText,
                                    fontWeight = if (sound == value) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f)
                                )
                                if (value != "silent") {
                                    TextButton(onClick = {
                                        previewRingtone?.stop()
                                        previewRingtone = null
                                        runCatching {
                                            val uri = reminderSoundUri(value)
                                            if (uri != null) {
                                                previewRingtone = RingtoneManager.getRingtone(context, uri)
                                                previewRingtone?.play()
                                            }
                                        }
                                    }) { Text("Odsłuchaj", maxLines = 1) }
                                }
                            }
                        }
                    }
                }
                Text(tr("Włącz powiadomienia aplikacji w telefonie, aby otrzymywać przypomnienia."), color = Muted, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(enabled = title.isNotBlank() && reminderTime(date, time) != null,
                onClick = {
                    previewRingtone?.stop()
                    previewRingtone = null
                    onSave(kind, title.trim(), date, time, lead, sound)
                }) { Text(tr("Zapisz termin")) }
        },
        dismissButton = { TextButton(onClick = {
            previewRingtone?.stop()
            previewRingtone = null
            onDismiss()
        }) { Text(tr("Anuluj")) } }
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
                }) { Text(tr("Wybierz"), color = Orange) }
            },
            dismissButton = { TextButton(onClick = { datePickerOpen = false }) { Text(tr("Anuluj")) } }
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
            Image(bitmap = bitmap, contentDescription = tr("Zdjęcie rasy kota"), modifier = modifier,
                contentScale = androidx.compose.ui.layout.ContentScale.Fit)
        } else BreedPhotoPlaceholder(modifier)
    } else BreedPhotoPlaceholder(modifier)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PregnancyCalculator(cats: List<Cat>) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("koci_swiat_pregnancy", Context.MODE_PRIVATE) }
    var selectedCatId by remember { mutableStateOf(prefs.getLong("cat_id", cats.firstOrNull()?.id ?: -1L)) }
    var matingDate by remember { mutableStateOf(prefs.getString("mating_date", "") ?: "") }
    var datePickerOpen by remember { mutableStateOf(false) }
    var catMenuOpen by remember { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false } }
    val today = remember { java.util.Calendar.getInstance().apply { set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0) }.time }
    val parsedDate = remember(matingDate) { runCatching { if (matingDate.isBlank()) null else dateFormat.parse(matingDate) }.getOrNull() }
    val elapsedDays = parsedDate?.let { ((today.time - it.time) / 86_400_000L).toInt() }
    val valid = elapsedDays != null && elapsedDays >= 0
    val dueDate = if (valid) java.util.Calendar.getInstance().apply { time = parsedDate!!; add(java.util.Calendar.DAY_OF_YEAR, 64) }.time else null
    val daysToDue = dueDate?.let { ((it.time - today.time) / 86_400_000L).toInt() }
    val week = elapsedDays?.let { (it / 7 + 1).coerceIn(1, 10) }
    val stage = when {
        !valid -> ""
        elapsedDays!! <= 21 -> "Pierwszy etap · dni 1–21"
        elapsedDays <= 42 -> "Drugi etap · dni 22–42"
        else -> "Trzeci etap · dni 43–65"
    }
    val selectedCat = cats.firstOrNull { it.id == selectedCatId }
    val dateState = rememberDatePickerState(initialSelectedDateMillis = parsedDate?.time ?: System.currentTimeMillis())
    fun saveDate(value: String) {
        matingDate = value
        prefs.edit().putString("mating_date", value).apply()
    }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("🐾  Kalkulator ciąży kotki", color = Orange, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                Text("Oblicz orientacyjny termin porodu i obserwuj kolejne etapy ciąży. Wynik jest szacunkowy — datę porodu i stan kotki zawsze konsultuj z weterynarzem.", color = Muted)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("1. Wybierz kotkę", color = Orange, fontWeight = FontWeight.Bold)
                Box {
                    OutlinedButton(onClick = { catMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(selectedCat?.let { it.name + if (it.gender == "Kotka") " ♀" else "" } ?: "Wybierz profil kota")
                    }
                    DropdownMenu(expanded = catMenuOpen, onDismissRequest = { catMenuOpen = false }) {
                        cats.forEach { cat ->
                            DropdownMenuItem(text = { Text(cat.name + if (cat.gender == "Kotka") " ♀" else if (cat.gender == "Kocur") " ♂" else "") },
                                onClick = { selectedCatId = cat.id; prefs.edit().putLong("cat_id", cat.id).apply(); catMenuOpen = false })
                        }
                    }
                }
                if (cats.isEmpty()) Text("Najpierw dodaj profil kotki w zakładce „Koty”, aby przypisać obliczenia do zwierzęcia.", color = Muted)
                else if (selectedCat?.gender != "Kotka") Text("Uwaga: wybrany profil nie jest oznaczony jako kotka. Sprawdź płeć w profilu, aby uniknąć pomyłki.", color = Color(0xFFFFC46B), style = MaterialTheme.typography.bodySmall)
                Divider(color = Muted.copy(alpha = 0.25f))
                Text("2. Podaj datę krycia", color = Orange, fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = { datePickerOpen = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (matingDate.isBlank()) "Wybierz datę krycia z kalendarza" else "Data krycia: " + matingDate)
                }
                if (matingDate.isNotBlank() && !valid) Text("Wybrana data jest w przyszłości lub ma nieprawidłowy format. Wybierz datę dzisiejszą lub wcześniejszą.", color = Color(0xFFFFB36B))
                if (matingDate.isNotBlank()) TextButton(onClick = { saveDate("") }) { Text("Wyczyść datę") }
            }
        }
        if (valid && dueDate != null && elapsedDays != null && daysToDue != null) {
            val progress = (elapsedDays / 64f).coerceIn(0f, 1f)
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF302317)), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Przewidywany termin porodu", color = Orange, fontWeight = FontWeight.Bold)
                    Text(dateFormat.format(dueDate), color = MainText, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                    Text(if (daysToDue >= 0) "Około " + daysToDue + " dni do terminu" else "Szacowany termin minął " + (-daysToDue) + " dni temu", color = Muted)
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(10.dp)), color = Orange, trackColor = Color(0xFF514333))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Dzień " + elapsedDays.coerceAtMost(65) + " z 64", color = MainText, fontWeight = FontWeight.Bold)
                        Text((progress * 100).toInt().toString() + "%", color = Orange, fontWeight = FontWeight.Bold)
                    }
                    Divider(color = Orange.copy(alpha = 0.25f))
                    Text("Tydzień ciąży: " + (week ?: 1), color = MainText, fontWeight = FontWeight.Bold)
                    Text(stage, color = Orange)
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Etapy ciąży", color = Orange, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    listOf(
                        Triple("Tygodnie 1–3", "Wczesny etap", "Rozwijają się zarodki. Zmiany w zachowaniu mogą być niewielkie."),
                        Triple("Tygodnie 4–6", "Środkowy etap", "Brzuch może stopniowo się powiększać. Zapewnij spokojne miejsce i właściwe żywienie po konsultacji."),
                        Triple("Tygodnie 7–9", "Końcowy etap", "Przygotuj ciche, ciepłe miejsce do porodu i skontaktuj się z weterynarzem w sprawie planu opieki.")
                    ).forEachIndexed { index, part ->
                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.size(30.dp).background(Orange.copy(alpha = 0.16f), CircleShape), contentAlignment = Alignment.Center) {
                                Text((index + 1).toString(), color = Orange, fontWeight = FontWeight.Bold)
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(part.first + " · " + part.second, color = MainText, fontWeight = FontWeight.Bold)
                                Text(part.third, color = Muted, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ważne wskazówki", color = Orange, fontWeight = FontWeight.Bold)
                    Text("• Potwierdź ciążę i jej przebieg u lekarza weterynarii.\n• Nie podawaj leków ani suplementów bez konsultacji.\n• Zapewnij stały dostęp do świeżej wody i odpowiedniego pokarmu.\n• Przy osłabieniu, bólu, krwawieniu lub niepokojącej wydzielinie pilnie skontaktuj się z weterynarzem.\n• Nie traktuj kalkulatora jako diagnozy ani gwarancji daty porodu.", color = MainText, style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(18.dp)) {
                Text("Po wybraniu daty krycia zobaczysz szacowany termin porodu, postęp ciąży, numer tygodnia i wskazówki dla danego etapu.", modifier = Modifier.padding(16.dp), color = Muted)
            }
        }
        Text("Obliczenia przyjmują orientacyjnie 64 dni od krycia. U kotek ciąża trwa zwykle około 63–65 dni, ale termin może się różnić.", color = Muted, style = MaterialTheme.typography.bodySmall)
    }
    if (datePickerOpen) {
        DatePickerDialog(
            onDismissRequest = { datePickerOpen = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { millis ->
                        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
                        saveDate(formatter.format(java.util.Date(millis)))
                    }
                    datePickerOpen = false
                }) { Text("Wybierz", color = Orange) }
            },
            dismissButton = { TextButton(onClick = { datePickerOpen = false }) { Text("Anuluj") } }
        ) { DatePicker(state = dateState, showModeToggle = false) }
    }
}

@Composable
private fun BreedPhotoPlaceholder(modifier: Modifier) {
    Box(modifier.background(Color(0xFF49301B), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
        Icon(Icons.Filled.Pets, contentDescription = tr("Brak zdjęcia"), tint = Orange, modifier = Modifier.size(52.dp))
    }
}

@Composable
private fun CatPhoto(path: String, modifier: Modifier = Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    if (path.isBlank()) {
        Box(modifier.background(Color(0xFF49301B), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            Text("🐈", style = MaterialTheme.typography.displaySmall)
        }
        return
    }

    // Decode thumbnails off the UI thread and downsample them to avoid loading full camera images in the list.
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(initialValue = null, path) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(path)
                val resolver = context.contentResolver
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
                var sample = 1
                while (bounds.outWidth / sample > 512 || bounds.outHeight / sample > 512) sample *= 2
                val orientation = resolver.openInputStream(uri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                } ?: ExifInterface.ORIENTATION_NORMAL
                val options = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
                }
                val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                    ?: return@runCatching null
                val matrix = Matrix().apply {
                    when (orientation) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
                        ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
                        ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(270f)
                        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
                        ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
                        ExifInterface.ORIENTATION_TRANSPOSE -> { postRotate(90f); postScale(-1f, 1f) }
                        ExifInterface.ORIENTATION_TRANSVERSE -> { postRotate(270f); postScale(-1f, 1f) }
                    }
                }
                val finalBitmap = if (matrix.isIdentity) decoded else android.graphics.Bitmap.createBitmap(
                    decoded, 0, 0, decoded.width, decoded.height, matrix, true
                )
                if (finalBitmap !== decoded) decoded.recycle()
                finalBitmap.asImageBitmap()
            }.getOrNull()
        }
    }
    if (bitmap != null) {
        Image(bitmap = bitmap!!, contentDescription = "Zdjęcie kota", modifier = modifier,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop)
    } else {
        Box(modifier.background(Color(0xFF49301B), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            Text("🐈", style = MaterialTheme.typography.displaySmall)
        }
    }
}

@Composable
private fun WeightChart(values: List<WeightMeasurement>) {
    if (values.isEmpty()) return
    val low = (values.minOf { it.value } - 0.2f).coerceAtLeast(0f)
    val high = values.maxOf { it.value } + 0.2f
    val range = (high - low).coerceAtLeast(0.2f)
    Column(Modifier.fillMaxWidth().background(CardBg, RoundedCornerShape(14.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(tr("Masa ciała"), color = MainText, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.width(48.dp)) {
                Text(String.format(Locale.getDefault(), "%.1f kg", high), color = Muted, style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(48.dp))
                Text(String.format(Locale.getDefault(), "%.1f kg", low), color = Muted, style = MaterialTheme.typography.labelSmall)
            }
            Canvas(Modifier.weight(1f).height(112.dp)) {
                if (values.size < 2) return@Canvas
                val points = values.mapIndexed { index, item -> androidx.compose.ui.geometry.Offset(x = size.width * index / (values.size - 1), y = size.height - ((item.value - low) / range * size.height)) }
                for (i in 0..2) { val y = size.height * i / 2f; drawLine(Muted.copy(alpha = 0.22f), androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y), strokeWidth = 1f) }
                val path = Path().apply { moveTo(points.first().x, points.first().y); points.drop(1).forEach { lineTo(it.x, it.y) } }
                drawPath(path, Orange, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f)); points.forEach { drawCircle(Orange, radius = 5f, center = it) }
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 48.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(values.first().date, color = Muted, style = MaterialTheme.typography.labelSmall)
            if (values.size > 2) Text(values[values.size / 2].date, color = Muted, style = MaterialTheme.typography.labelSmall)
            Text(values.last().date, color = Muted, style = MaterialTheme.typography.labelSmall)
        }
        Text(tr("Data pomiaru • masa w kilogramach"), color = Muted, style = MaterialTheme.typography.labelSmall)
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
private fun ProfileInfoRow(label: String, value: String) {
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(label, color = Muted, style = MaterialTheme.typography.labelMedium)
        Text(value, color = MainText, style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(17.dp)) { Text(title, color = Orange, fontWeight = FontWeight.Bold); Spacer(Modifier.height(7.dp)); Text(body, color = Muted) }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddHealthRecordDialog(cat: Cat, onDismiss: () -> Unit, onSave: (String, String, String, String) -> Unit) {
    var kind by remember { mutableStateOf("Wizyta u weterynarza") }
    var date by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(java.util.Date())) }
    var details by remember { mutableStateOf("") }
    var photoPath by remember { mutableStateOf("") }
    var photoSourceOpen by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val focusManager = LocalFocusManager.current
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            photoPath = uri.toString()
        }
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) pendingCameraUri?.let { photoPath = it.toString() }
        pendingCameraUri = null
    }
    AlertDialog(
        shape = RoundedCornerShape(28.dp), containerColor = CardBg,
        titleContentColor = Orange, textContentColor = MainText,
        onDismissRequest = onDismiss,
        title = { Text("Książeczka zdrowia • ${cat.name}") },
        text = {
            Column(Modifier.fillMaxWidth().pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } }.heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Rodzaj wpisu", color = Orange, fontWeight = FontWeight.Bold)
                listOf("Wizyta u weterynarza", "Szczepienie", "Odrobaczanie", "Lek / leczenie", "Wynik badania", "Inne").forEach { option ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = kind == option, onClick = { kind = option })
                        Text(option, color = if (kind == option) Orange else MainText)
                    }
                }
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Data (RRRR-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text("Opis / zalecenia weterynarza") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = { photoSourceOpen = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (photoPath.isBlank()) "Dodaj zdjęcie lub dokument" else "Zmień załączone zdjęcie")
                }
                if (photoPath.isNotBlank()) CatPhoto(photoPath, Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(22.dp)))
            }
        },
        confirmButton = { TextButton(enabled = details.isNotBlank() && date.matches(Regex("\\d{4}-\\d{2}-\\d{2}")), onClick = { onSave(kind, date, details.trim(), photoPath) }) { Text(tr("Zapisz")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Anuluj")) } }
    )
    if (photoSourceOpen) PhotoSourceDialog(
        onGallery = { photoSourceOpen = false; photoPicker.launch(arrayOf("image/*")) },
        onCamera = {
            photoSourceOpen = false
            runCatching { createCameraPhotoUri(context) }.onSuccess { uri ->
                pendingCameraUri = uri
                cameraLauncher.launch(uri)
            }
        },
        onDismiss = { photoSourceOpen = false }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCatDialog(cat: Cat? = null, onDismiss: () -> Unit, onSave: (String,String,String,String,String,String,Int,String) -> Unit) {
    var name by remember(cat?.id) { mutableStateOf(cat?.name ?: "") }
    var breed by remember(cat?.id) { mutableStateOf(cat?.breed ?: "") }
    var gender by remember(cat?.id) { mutableStateOf(cat?.gender?.takeIf { it.isNotBlank() } ?: "Kocur") }
    var birth by remember(cat?.id) { mutableStateOf(cat?.birth ?: "") }
    var notes by remember(cat?.id) { mutableStateOf(cat?.notes ?: "") }
    var litterEnabled by remember(cat?.id) { mutableStateOf((cat?.litterCount ?: 0) > 0 || !cat?.litterDate.isNullOrBlank() || !cat?.litterNotes.isNullOrBlank()) }
    var litterDate by remember(cat?.id) { mutableStateOf(cat?.litterDate ?: "") }
    var litterCount by remember(cat?.id) { mutableStateOf(if ((cat?.litterCount ?: 0) > 0) cat!!.litterCount.toString() else "") }
    var litterNotes by remember(cat?.id) { mutableStateOf(cat?.litterNotes ?: "") }
    var birthPickerOpen by remember { mutableStateOf(false) }
    val birthPickerState = rememberDatePickerState()
    val focusManager = LocalFocusManager.current
    AlertDialog(
        shape = RoundedCornerShape(28.dp), containerColor = CardBg,
        titleContentColor = Orange, textContentColor = MainText, tonalElevation = 12.dp,
        onDismissRequest = onDismiss,
        title = { Text(if (cat == null) tr("Dodaj swojego kota") else "Edytuj profil kota") },
        text = {
            Column(Modifier.fillMaxWidth().pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } }.heightIn(max = 560.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr("Podstawowe informacje"), color = Orange, fontWeight = FontWeight.Bold)
                OutlinedTextField(name,{name=it},label={Text(tr("Jak ma na imię? *"))},placeholder={Text(tr("Np. Miś"))},singleLine=true, modifier=Modifier.fillMaxWidth())
                OutlinedTextField(breed,{breed=it},label={Text(tr("Rasa kota"))},placeholder={Text(tr("Np. Maine Coon lub dachowiec"))},singleLine=true, modifier=Modifier.fillMaxWidth())
                Text(tr("Płeć"), color = Orange, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("Kocur" to "♂", "Kotka" to "♀").forEach { (option, symbol) ->
                        val selected = gender == option
                        val tint = if (option == "Kocur") Color(0xFF42A5F5) else Color(0xFFE879B9)
                        Card(onClick = { gender = option }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = if (selected) tint.copy(alpha = 0.18f) else CardBg), border = androidx.compose.foundation.BorderStroke(if (selected) 2.dp else 1.dp, if (selected) tint else Muted.copy(alpha = 0.35f))) {
                            Row(Modifier.fillMaxWidth().padding(vertical = 13.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                Text(symbol, color = tint, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(7.dp))
                                Text(tr(option), color = MainText, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                if (gender == "Kotka") {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFE879B9).copy(alpha = 0.10f)), shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = litterEnabled, onCheckedChange = { litterEnabled = it })
                                Column(Modifier.weight(1f)) {
                                    Text("Dodaj miot", color = Orange, fontWeight = FontWeight.Bold)
                                    Text("Zapisz informacje o porodzie i kociętach tej kotki.", color = Muted, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            if (litterEnabled) {
                                OutlinedTextField(litterDate, { litterDate = it }, label = { Text("Data porodu / miotu (RRRR-MM-DD)") }, placeholder = { Text("2026-05-20") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(litterCount, { litterCount = it.filter(Char::isDigit).take(2) }, label = { Text("Liczba kociąt") }, placeholder = { Text("Np. 4") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(litterNotes, { litterNotes = it }, label = { Text("Informacje o miocie (opcjonalnie)") }, placeholder = { Text("Imiona kociąt, umaszczenie, uwagi…") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
                OutlinedTextField(
                    birth, onValueChange = {}, readOnly = true,
                    label = { Text(tr("Data urodzenia")) }, placeholder = { Text(tr("Wybierz datę z kalendarza")) },
                    trailingIcon = { IconButton(onClick = { birthPickerOpen = true }) { Icon(Icons.Filled.History, contentDescription = tr("Wybierz datę"), tint = Orange) } },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(tr("Poznajmy Twojego kota"), color = Orange, fontWeight = FontWeight.Bold)
                OutlinedTextField(notes,{notes=it},label={Text(tr("Opis, charakter i ulubione rzeczy"))},
                    placeholder={Text(tr("Jaki ma charakter? Co lubi? Na co uważać?"))},
                    minLines=3, modifier=Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(enabled=name.isNotBlank() && (!litterEnabled || gender != "Kotka" || (litterCount.toIntOrNull() ?: 0) > 0),onClick={onSave(name.trim(),breed,birth,notes,gender,if (litterEnabled && gender == "Kotka") litterDate.trim() else "",if (litterEnabled && gender == "Kotka") litterCount.toIntOrNull() ?: 0 else 0,if (litterEnabled && gender == "Kotka") litterNotes.trim() else "")}) { Text(tr("Zapisz")) } },
        dismissButton = { TextButton(onClick=onDismiss) { Text(tr("Anuluj")) } }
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
                }) { Text(tr("Wybierz"), color = Orange) }
            },
            dismissButton = { TextButton(onClick = { birthPickerOpen = false }) { Text(tr("Anuluj")) } }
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
        onDismissRequest=onDismiss,title={Text(tr("Nowy wpis"))},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text(tr("Wybierz kategorię"), color = Orange, fontWeight = FontWeight.Bold)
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
            OutlinedTextField(value,{value=it},label={Text(tr(if(kind=="Waga") "Waga (np. 4,2 kg)" else "Opis wpisu"))})
        }
    },confirmButton={TextButton(enabled=value.isNotBlank(),onClick={onSave(kind,value.trim())}){Text(tr("Zapisz"))}},
        dismissButton={TextButton(onClick=onDismiss){Text(tr("Anuluj"))}})
}
