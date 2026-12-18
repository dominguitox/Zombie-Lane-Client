package zlport.launcher;

import java.util.HashMap;
import java.util.Map;

/** Small embedded catalogue for the launcher UI; no external properties are needed at runtime. */
public final class LauncherText {
   private static final String DEFAULT_LANGUAGE = LauncherLanguage.systemDefault().code();
   private static String currentLanguage = DEFAULT_LANGUAGE;

   private static final Map<String, String> ENGLISH = map(
      "button.play", "Play",
      "button.cancel", "Cancel",
      "button.createProfile", "Create new profile...",
      "button.safeDefaults", "Restore safe defaults",
      "button.start", "Start",
      "section.profile", "Local profile",
      "section.game", "Game options",
      "section.advanced", "Advanced",
      "check.fullscreen", "Fullscreen",
      "check.maximized", "Maximized",
      "label.windowSize", "Window size (px):",
      "check.pauseFocus", "Pause when focus is lost",
      "check.audio", "Sound",
      "label.spawn", "Zombies: multiplier (1.0–5.0):",
      "check.energyInfinite", "Infinite energy",
      "check.cashCheat", "Infinite cash",
      "check.advanced", "Advanced options",
      "label.logLevel", "Log level (diagnostic):",
      "check.glDebug", "GL debug (checks glGetError on every call)",
      "check.showConsole", "Show CMD on next launch",
      "profile.namePrompt", "Profile name:",
      "profile.createTitle", "Create new profile",
      "profile.nameRequired", "Enter a profile name.",
      "profile.createFailed", "Could not create the profile: {0}",
      "profile.noProfiles", "No profiles: create one to start.",
      "profile.localLabel", "Local profile:",
      "profile.legacyWarning", "An older save was found outside players; it will not be copied or modified.",
      "profile.pickerTitle", "Zombie Lane - Select profile",
      "profile.existingName", "Existing profile",
      "profile.noProfilesShort", "No local profiles. Create one to start.",
      "error.invalidOptionsTitle", "Zombie Lane: invalid options",
      "error.saveOptions", "Could not save options: {0}",
      "error.saveLanguage", "Could not save the language preference: {0}",
      "error.level", "Log level '{0}' is invalid: SEVERE, WARNING, INFO, CONFIG, FINE, FINER, FINEST, ALL or OFF",
      "error.spawn", "Zombie multiplier '{0}' is invalid: from {1} to {2}",
      "error.width", "Window width '{0}' is invalid: integer from {1} to {2}",
      "error.height", "Window height '{0}' is invalid: integer from {1} to {2}",
      "language.title", "Language",
      "language.prompt", "Choose the language for the launcher and the game.",
      "language.label", "Language:",
      "language.note", "You can change it later in the game settings."
   );

   private static final Map<String, String> SPANISH = map(
      "button.play", "Jugar",
      "button.cancel", "Cancelar",
      "button.createProfile", "Crear perfil nuevo...",
      "button.safeDefaults", "Restaurar ajustes seguros",
      "button.start", "Iniciar",
      "section.profile", "Perfil local",
      "section.game", "Opciones del juego",
      "section.advanced", "Avanzado",
      "check.fullscreen", "Pantalla completa",
      "check.maximized", "Maximizada",
      "label.windowSize", "Tamaño de la ventana (px):",
      "check.pauseFocus", "Pausar al perder el foco",
      "check.audio", "Sonido",
      "label.spawn", "Zombis: multiplicador (1.0–5.0):",
      "check.energyInfinite", "Energía infinita",
      "check.cashCheat", "Billetes infinitos",
      "check.advanced", "Opciones avanzadas",
      "label.logLevel", "Nivel del log (diagnóstico):",
      "check.glDebug", "Depuración GL (comprueba glGetError en cada llamada)",
      "check.showConsole", "Mostrar CMD en el próximo inicio",
      "profile.namePrompt", "Nombre del perfil:",
      "profile.createTitle", "Crear perfil nuevo",
      "profile.nameRequired", "Escribe un nombre para el perfil.",
      "profile.createFailed", "No se pudo crear el perfil: {0}",
      "profile.noProfiles", "No hay perfiles: crea uno nuevo para empezar.",
      "profile.localLabel", "Perfil local:",
      "profile.legacyWarning", "Se detectó un guardado anterior fuera de players; no se copiará ni modificará.",
      "profile.pickerTitle", "Zombie Lane - Seleccionar perfil",
      "profile.existingName", "Perfil existente",
      "profile.noProfilesShort", "No hay perfiles locales. Crea uno nuevo para empezar.",
      "error.invalidOptionsTitle", "Zombie Lane: opciones inválidas",
      "error.saveOptions", "No se pudieron guardar las opciones: {0}",
      "error.saveLanguage", "No se pudo guardar la preferencia de idioma: {0}",
      "error.level", "El nivel del log '{0}' no es válido: SEVERE, WARNING, INFO, CONFIG, FINE, FINER, FINEST, ALL u OFF",
      "error.spawn", "El multiplicador de zombis '{0}' no es válido: de {1} a {2}",
      "error.width", "El ancho de la ventana '{0}' no es válido: entero de {1} a {2}",
      "error.height", "La altura de la ventana '{0}' no es válida: entero de {1} a {2}",
      "language.title", "Idioma",
      "language.prompt", "Elige el idioma del lanzador y del juego.",
      "language.label", "Idioma:",
      "language.note", "Puedes cambiarlo más tarde en las opciones del juego."
   );

   private static final Map<String, String> FRENCH = map(
      "button.play", "Jouer",
      "button.cancel", "Annuler",
      "button.createProfile", "Créer un profil...",
      "button.safeDefaults", "Restaurer les réglages sûrs",
      "button.start", "Démarrer",
      "section.profile", "Profil local",
      "section.game", "Options du jeu",
      "section.advanced", "Avancé",
      "check.fullscreen", "Plein écran",
      "check.maximized", "Agrandie",
      "label.windowSize", "Taille de la fenêtre (px) :",
      "check.pauseFocus", "Mettre en pause si la fenêtre perd le focus",
      "check.audio", "Son",
      "label.spawn", "Zombies : multiplicateur (1.0–5.0) :",
      "check.energyInfinite", "Énergie infinie",
      "check.cashCheat", "Billets infinis",
      "check.advanced", "Options avancées",
      "label.logLevel", "Niveau de journal (diagnostic) :",
      "check.glDebug", "Débogage GL (vérifie glGetError à chaque appel)",
      "check.showConsole", "Afficher CMD au prochain lancement",
      "profile.namePrompt", "Nom du profil :",
      "profile.createTitle", "Créer un profil",
      "profile.nameRequired", "Saisissez un nom de profil.",
      "profile.createFailed", "Impossible de créer le profil : {0}",
      "profile.noProfiles", "Aucun profil : créez-en un pour commencer.",
      "profile.localLabel", "Profil local :",
      "profile.legacyWarning", "Une ancienne sauvegarde a été trouvée hors de players ; elle ne sera ni copiée ni modifiée.",
      "profile.pickerTitle", "Zombie Lane - Sélectionner un profil",
      "profile.existingName", "Profil existant",
      "profile.noProfilesShort", "Aucun profil local. Créez-en un pour commencer.",
      "error.invalidOptionsTitle", "Zombie Lane : options invalides",
      "error.saveOptions", "Impossible d’enregistrer les options : {0}",
      "error.saveLanguage", "Impossible d’enregistrer la préférence de langue : {0}",
      "error.level", "Le niveau de journal '{0}' n’est pas valide : SEVERE, WARNING, INFO, CONFIG, FINE, FINER, FINEST, ALL ou OFF",
      "error.spawn", "Le multiplicateur de zombies '{0}' n’est pas valide : de {1} à {2}",
      "error.width", "La largeur de la fenêtre '{0}' n’est pas valide : entier de {1} à {2}",
      "error.height", "La hauteur de la fenêtre '{0}' n’est pas valide : entier de {1} à {2}",
      "language.title", "Langue",
      "language.prompt", "Choisissez la langue du lanceur et du jeu.",
      "language.label", "Langue :",
      "language.note", "Vous pourrez la modifier plus tard dans les options du jeu."
   );

   private static final Map<String, String> ITALIAN = map(
      "button.play", "Gioca",
      "button.cancel", "Annulla",
      "button.createProfile", "Crea nuovo profilo...",
      "button.safeDefaults", "Ripristina impostazioni sicure",
      "button.start", "Avvia",
      "section.profile", "Profilo locale",
      "section.game", "Opzioni di gioco",
      "section.advanced", "Avanzate",
      "check.fullscreen", "Schermo intero",
      "check.maximized", "Massimizzata",
      "label.windowSize", "Dimensione finestra (px):",
      "check.pauseFocus", "Pausa quando perdi il focus",
      "check.audio", "Audio",
      "label.spawn", "Zombi: moltiplicatore (1.0–5.0):",
      "check.energyInfinite", "Energia infinita",
      "check.cashCheat", "Soldi infiniti",
      "check.advanced", "Opzioni avanzate",
      "label.logLevel", "Livello log (diagnostica):",
      "check.glDebug", "Debug GL (controlla glGetError a ogni chiamata)",
      "check.showConsole", "Mostra CMD al prossimo avvio",
      "profile.namePrompt", "Nome profilo:",
      "profile.createTitle", "Crea nuovo profilo",
      "profile.nameRequired", "Scrivi un nome per il profilo.",
      "profile.createFailed", "Impossibile creare il profilo: {0}",
      "profile.noProfiles", "Nessun profilo: creane uno per iniziare.",
      "profile.localLabel", "Profilo locale:",
      "profile.legacyWarning", "È stato trovato un salvataggio precedente fuori da players; non verrà copiato né modificato.",
      "profile.pickerTitle", "Zombie Lane - Seleziona profilo",
      "profile.existingName", "Profilo esistente",
      "profile.noProfilesShort", "Nessun profilo locale. Creane uno per iniziare.",
      "error.invalidOptionsTitle", "Zombie Lane: opzioni non valide",
      "error.saveOptions", "Impossibile salvare le opzioni: {0}",
      "error.saveLanguage", "Impossibile salvare la preferenza di lingua: {0}",
      "error.level", "Il livello log '{0}' non è valido: SEVERE, WARNING, INFO, CONFIG, FINE, FINER, FINEST, ALL o OFF",
      "error.spawn", "Il moltiplicatore zombi '{0}' non è valido: da {1} a {2}",
      "error.width", "La larghezza della finestra '{0}' non è valida: intero da {1} a {2}",
      "error.height", "L'altezza della finestra '{0}' non è valida: intero da {1} a {2}",
      "language.title", "Lingua",
      "language.prompt", "Scegli la lingua del launcher e del gioco.",
      "language.label", "Lingua:",
      "language.note", "Puoi cambiarla più tardi nelle opzioni del gioco."
   );

   private static final Map<String, String> GERMAN = map(
      "button.play", "Spielen",
      "button.cancel", "Abbrechen",
      "button.createProfile", "Neues Profil erstellen...",
      "button.safeDefaults", "Sichere Einstellungen wiederherstellen",
      "button.start", "Starten",
      "section.profile", "Lokales Profil",
      "section.game", "Spieloptionen",
      "section.advanced", "Erweitert",
      "check.fullscreen", "Vollbild",
      "check.maximized", "Maximiert",
      "label.windowSize", "Fenstergröße (px):",
      "check.pauseFocus", "Bei Fokusverlust pausieren",
      "check.audio", "Ton",
      "label.spawn", "Zombies: Multiplikator (1.0–5.0):",
      "check.energyInfinite", "Unendliche Energie",
      "check.cashCheat", "Unendliches Geld",
      "check.advanced", "Erweiterte Optionen",
      "label.logLevel", "Log-Level (Diagnose):",
      "check.glDebug", "GL-Debug (prüft glGetError bei jedem Aufruf)",
      "check.showConsole", "CMD beim nächsten Start anzeigen",
      "profile.namePrompt", "Profilname:",
      "profile.createTitle", "Neues Profil erstellen",
      "profile.nameRequired", "Gib einen Profilnamen ein.",
      "profile.createFailed", "Profil konnte nicht erstellt werden: {0}",
      "profile.noProfiles", "Keine Profile: Erstelle eins, um zu starten.",
      "profile.localLabel", "Lokales Profil:",
      "profile.legacyWarning", "Eine ältere Speicherung außerhalb von players wurde gefunden; sie wird weder kopiert noch verändert.",
      "profile.pickerTitle", "Zombie Lane - Profil auswählen",
      "profile.existingName", "Bestehendes Profil",
      "profile.noProfilesShort", "Keine lokalen Profile. Erstelle eins, um zu starten.",
      "error.invalidOptionsTitle", "Zombie Lane: ungültige Optionen",
      "error.saveOptions", "Optionen konnten nicht gespeichert werden: {0}",
      "error.saveLanguage", "Spracheinstellung konnte nicht gespeichert werden: {0}",
      "error.level", "Der Log-Level '{0}' ist ungültig: SEVERE, WARNING, INFO, CONFIG, FINE, FINER, FINEST, ALL oder OFF",
      "error.spawn", "Der Zombie-Multiplikator '{0}' ist ungültig: von {1} bis {2}",
      "error.width", "Die Fensterbreite '{0}' ist ungültig: Ganzzahl von {1} bis {2}",
      "error.height", "Die Fensterhöhe '{0}' ist ungültig: Ganzzahl von {1} bis {2}",
      "language.title", "Sprache",
      "language.prompt", "Wähle die Sprache für Launcher und Spiel.",
      "language.label", "Sprache:",
      "language.note", "Du kannst sie später in den Spieloptionen ändern."
   );

   private LauncherText() {
   }

   public static void setLanguage(String code) {
      currentLanguage = LauncherLanguage.normalize(code).orElse(DEFAULT_LANGUAGE);
   }

   public static String currentCode() {
      return currentLanguage;
   }

   public static String get(String key) {
      String value = table(currentLanguage).get(key);
      if (value == null) {
         value = ENGLISH.get(key);
      }
      return value == null ? key : value;
   }

   public static String format(String key, Object... arguments) {
      String text = get(key);
      for (int i = 0; i < arguments.length; i++) {
         text = text.replace("{" + i + "}", String.valueOf(arguments[i]));
      }
      return text;
   }

   private static Map<String, String> table(String code) {
      return switch (code) {
         case "es" -> SPANISH;
         case "fr" -> FRENCH;
         case "it" -> ITALIAN;
         case "de" -> GERMAN;
         default -> ENGLISH;
      };
   }

   private static Map<String, String> map(String... pairs) {
      if (pairs.length % 2 != 0) {
         throw new IllegalArgumentException("LauncherText entries must be key/value pairs");
      }
      Map<String, String> values = new HashMap<>();
      for (int i = 0; i < pairs.length; i += 2) {
         values.put(pairs[i], pairs[i + 1]);
      }
      return Map.copyOf(values);
   }
}
