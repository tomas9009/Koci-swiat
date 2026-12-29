# Koci-świat

Aplikacja Android do prowadzenia lokalnej kartoteki kotów. Działa offline i nie wymaga konta, serwera ani połączenia z internetem.

## Funkcje w tej wersji
- dodawanie profili kotów (imię, rasa, data urodzenia, opis),
- zapisywanie wpisów o wadze, karmieniu i zdrowiu,
- historia wpisów dla każdego kota,
- lokalna baza SQLite na urządzeniu.

## Budowanie APK
GitHub Actions uruchamia budowanie po zmianie w gałęzi main. Można też ręcznie uruchomić workflow Build Android APK w zakładce Actions. Gotowy plik app-debug.apk będzie dostępny jako artefakt koci-swiat-debug-apk.

## Prywatność
Dane pozostają w lokalnej bazie aplikacji. Aplikacja nie wysyła ich do żadnego serwera. Odinstalowanie aplikacji może usunąć lokalne dane — kopię zapasową należy wyeksportować przed odinstalowaniem lub zmianą telefonu.
