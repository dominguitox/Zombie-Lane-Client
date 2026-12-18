package zlport.launcher;

import com.dchoc.toolkit.Toolkit;
import java.io.IOException;
import java.lang.System.Logger;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.stream.Stream;
import zlport.dev.DevMode;
import zlport.ios.Ios;
import zlport.ios.LocalProfile;
import zlport.ios.runtime.IosDriver;
import zlport.ios.runtime.PcIosPlatform;
import zlport.j2me.Platform;
import zlport.launcher.Launcher.FrameListener;
import zlport.launcher.Launcher.Result;
import zlport.launcher.Presentation.Size;

public final class IosMain {
   static final int LOGICAL_WIDTH = 1136;
   static final int LOGICAL_HEIGHT = 640;
   static final String MIDLET = "com.dchoc.DCiDead";
   static final String BUNDLE_PROPERTY = "zlport.ios.bundle";
   static final String CUSTOM_MISSIONS_CACHE_PROPERTY = "zlport.custom.missions.cache";
   static final String RELEASE_VERSION = "0.1.5";
   static final String VERSION = configuredVersion();
   static final String USAGE = "Uso: zombie-lane-client [opciones]\n  --data-dir DIR    raíz local de los perfiles (por defecto %APPDATA%\\ZombieLane-1.4.4; o -Dzlport.dataDir)\n  --no-profile-picker usa directamente el directorio indicado\n  --no-launcher     sin lanzador gráfico: como antes (selector de perfil si corresponde)\n  --gl-debug        comprueba glGetError en cada llamada de GL (o -Dzlport.gl.debug=true)\n  --no-audio        sin sonido (o -Dzlport.audio=false)\n  --help            esta ayuda\nPantalla lógica fija: 1136x640. --size no se acepta; la ventana se puede redimensionar.\nCliente sin conexión: no hay servidor, cuentas en línea ni informes de sesión.\nPaquete de la app: -Dzlport.ios.bundle=DIR; por defecto game-assets-ios junto a la instalación.\nMisiones globales: -Dzlport.ios.missions=DIR; por defecto <data-dir>\\missions, compartido por todos los perfiles.";
   private static final Logger LOG = System.getLogger("zlport.launcher");

   private IosMain() {
   }

   private static String configuredVersion() {
      String version = System.getProperty("zlport.client.version");
      return version == null || version.isBlank() ? RELEASE_VERSION : version.strip();
   }

   public static void main(String[] args) {
      ConsoleLogging.install();

      if (DevMode.enabled()) {
         System.out.println("Zombie Lane " + DevMode.banner() + " edición de desarrollo: ganchos de desarrollo activos");
      }

      LaunchFlags flags;
      try {
         flags = parseLaunchFlags(args);
      } catch (IllegalArgumentException exception) {
         System.err.println(exception.getMessage());
         System.err.println(USAGE);
         System.exit(2);
         return;
      }
      String[] rest = flags.rest();

      Optional<Config> parsed;
      try {
         parsed = parse(Settings.defaults(), withoutOption(rest, "--no-profile-picker"));
      } catch (IllegalArgumentException exception) {
         System.err.println(exception.getMessage());
         System.err.println(USAGE);
         System.exit(2);
         return;
      }

      if (parsed.isEmpty()) {
         System.out.println(USAGE);
      } else {
         Config initialConfig = parsed.orElseThrow();
         Path dataDir = initialConfig.dataDir();
         Path dataRoot = dataDir;
         boolean usesPicker = usesProfilePicker(rest);
         scrubLegacyData(dataRoot);
         PreLauncherState state = PreLauncherState.load(dataRoot);
         Optional<PreLauncherDialog.Selection> selection = Optional.empty();

         // Language preference: launcher.properties may not exist at all (first
         // run) or may predate this feature. In both cases the prompt is shown
         // once, before the launcher; --no-launcher uses the system language.
         String language = state.language();
         if (language.isEmpty()) {
            if (!flags.noLauncher()) {
               Optional<String> chosen = LanguageDialog.show(LauncherLanguage.systemDefault().code());
               if (chosen.isEmpty()) {
                  return;
               }
               language = chosen.orElseThrow();
               state = state.withLanguage(language);
               LauncherText.setLanguage(language);
               try {
                  state.save(dataRoot);
               } catch (IOException exception) {
                  WindowsDialogs.showError(
                     "Zombie Lane", LauncherText.format("error.saveLanguage", exception.getMessage())
                  );
                  return;
               }
            } else {
               language = LauncherLanguage.systemDefault().code();
            }
         }
         LauncherText.setLanguage(language);
         GameLanguage.exposeProperty(language);

         if (!flags.noLauncher()) {
            // Graphical launcher: one screen with the local profile and options.
            try {
               List<LocalProfiles.ProfileInfo> profiles = LocalProfiles.profiles(dataDir);
               selection = PreLauncherDialog.show(dataRoot, state, usesPicker, profiles);
               if (selection.isEmpty()) {
                  return;
               }
               applySelection();
               dataDir = selection.orElseThrow().profileDir();
            } catch (IOException exception) {
               System.err.println("No se pudieron cargar los perfiles locales: " + exception.getMessage());
               System.exit(1);
               return;
            }
         } else {
            // No graphical launcher: the previous flow.
            if (usesPicker) {
               try {
                  Optional<Path> selectedProfile = LocalProfiles.choose(dataDir);
                  if (selectedProfile.isEmpty()) {
                     return;
                  }
                  dataDir = selectedProfile.orElseThrow();
               } catch (IOException exception) {
                  System.err.println("No se pudieron cargar los perfiles locales: " + exception.getMessage());
                  System.exit(1);
                  return;
               }
            }
            applySelection();
         }

         // Offline local account identity: an explicit -Dzlport.account.id always
         // wins; otherwise the 15-digit local profile folder name is used when
         // present. Nothing talks to a server.
         String accountId = accountIdFor(dataDir);
         if (System.getProperty("zlport.account.id") == null && accountId != null) {
            System.setProperty("zlport.account.id", accountId);
         }

         // Apply the launcher language (including a change made in the launcher
         // screen) to the selected profile before the game reads settings. A new
         // profile has no settings record yet: the zlport.language property lets
         // Game.loadSettings() create a valid full record instead of writing a
         // one-byte file here.
         String profileLanguage = LauncherText.currentCode();
         GameLanguage.exposeProperty(profileLanguage);
         try {
            GameLanguage.apply(dataDir, profileLanguage);
         } catch (IOException | RuntimeException exception) {
            LOG.log(java.lang.System.Logger.Level.WARNING,
               "No se pudo aplicar el idioma al perfil; se usará la propiedad del juego", exception);
         }

         // Local profiles are injected as neighbors so they can be visited.
         List<LocalProfile> localProfiles;
         try {
            localProfiles = List.copyOf(LocalProfiles.neighbors(dataDir));
         } catch (IOException exception) {
            System.err.println("No se pudieron cargar los vecinos locales: " + exception.getMessage());
            System.exit(1);
            return;
         }

         Settings settings = Settings.load(dataDir);
         String level = System.getProperty("zlport.log", settings.logLevel());
         ConsoleLogging.install(level);
         LogFile logFile = LogFile.install(dataRoot, Level.parse(level));
         settings.warnings().forEach(warning -> LOG.log(java.lang.System.Logger.Level.WARNING, warning));
         String[] configArgs = usesPicker ? withoutDataDirectory(rest) : withoutOption(rest, "--no-profile-picker");
         Config config = parse(settings, dataDir, configArgs).orElseThrow();
         printStartupSummary(dataRoot, dataDir, accountId);

         Result result = null;
         int exitCode;
         try {
            if (DevMode.enabled()) {
               applyDevMissions(selection.map(PreLauncherDialog.Selection::devMissions).orElse(state.devMissions()));
            }
            String missionSource = configureMissionSource(dataRoot);
            LOG.log(java.lang.System.Logger.Level.INFO, "Directorio de misiones compartidas: " + missionSource);
            installRuntime(
               bundleDirectory(),
               config.dataDir(),
               settings.energyRechargeSeconds(),
               settings.spawnMultiplier(),
               settings.neighborIntervalMinutes(),
               settings.cashCheat(),
               localProfiles
            );
            logSessionAction("sesion_inicio", accountId);
            result = createLauncher(config, (frame, width, height) -> {}).run();
            if (result.window() != null) {
               try {
                  Settings.saveWindow(dataRoot, result.window());
               } catch (IOException | RuntimeException exception) {
                  LOG.log(java.lang.System.Logger.Level.WARNING, "No se pudo guardar la configuración de la ventana", exception);
               }
            }

            exitCode = result.exitCode();
         } catch (RuntimeException | Error exception) {
            LOG.log(java.lang.System.Logger.Level.ERROR, "Fallo fuera del lanzador iOS", exception);
            exitCode = 1;
         } finally {
            System.clearProperty(CUSTOM_MISSIONS_CACHE_PROPERTY);
            syncLanguage(dataRoot, dataDir);
            GameLanguage.clearProperty();
            logSessionAction("sesion_fin", accountId);
            Ios.uninstall();
         }

         if (result != null) {
            logSessionSummary(result, exitCode);
         }
         if (exitCode != 0) {
            reportFailure(config, logFile, dataRoot);
         }

         if (logFile != null) {
            logFile.close();
         }

         System.exit(exitCode);
      }
   }

   static Optional<Config> parse(Settings settings, String... args) {
      return parse(settings, defaultDataDir(), args);
   }

   /** Pre-launcher flag split from the remaining arguments (which still go to Config.parse). */
   static record LaunchFlags(boolean noLauncher, String[] rest) {
   }

   /** Splits --no-launcher from the rest; the rest goes untouched to the classic parser. */
   static LaunchFlags parseLaunchFlags(String... args) {
      List<String> rest = new ArrayList<>();
      boolean noLauncher = false;

      for (String arg : args) {
         if (arg.equals("--no-launcher")) {
            noLauncher = true;
         } else {
            rest.add(arg);
         }
      }

      return new LaunchFlags(noLauncher, rest.toArray(String[]::new));
   }

   /**
    * Removes leftovers of the removed online and diagnostic-report features
    * from an older profile root: report token, consent file, pending and sent
    * reports, staged report sessions and the in-progress session marker. Best
    * effort: failures never block the offline client.
    */
   static void scrubLegacyData(Path dataRoot) {
      if (dataRoot == null) {
         return;
      }
      for (String relative : new String[] {
         "report-token.txt",
         "alpha.properties",
         "logs/informes",
         "logs/sesiones",
         "logs/sesion-en-curso.properties",
         "logs/session-in-progress.properties"
      }) {
         Path target = dataRoot.resolve(relative);
         if (!Files.exists(target)) {
            continue;
         }
         try {
            if (Files.isDirectory(target)) {
               try (Stream<Path> walk = Files.walk(target)) {
                  walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                     try {
                        Files.deleteIfExists(path);
                     } catch (IOException ignored) {
                        // Best effort cleanup.
                     }
                  });
               }
            } else {
               Files.deleteIfExists(target);
            }
         } catch (IOException | RuntimeException ignored) {
            // Best effort cleanup.
         }
      }
   }

   /** Applies the launcher choice to startup: this client is always offline. */
   static void applySelection() {
      System.clearProperty("zlport.server.mode");
      System.clearProperty("zlport.server.url");
      installOfflineNetwork();
   }

   /**
    * Local account id for this run. An explicit -Dzlport.account.id wins;
    * otherwise the 15-digit local profile folder name is used when present.
    * Null means no property is set by the launcher.
    */
   static String accountIdFor(Path dataDir) {
      String explicit = System.getProperty("zlport.account.id");
      if (explicit != null) {
         return explicit;
      }
      String fileName = dataDir.getFileName() == null ? "" : dataDir.getFileName().toString();
      return fileName.matches("\\d{15}") ? fileName : null;
   }

   /** Copies the language left by the game in settings_data back to launcher.properties. */
   private static void syncLanguage(Path dataRoot, Path runtimeDir) {
      try {
         Optional<String> gameLanguage = GameLanguage.read(runtimeDir);
         if (gameLanguage.isEmpty()) {
            return;
         }
         String language = gameLanguage.orElseThrow();
         PreLauncherState current = PreLauncherState.load(dataRoot);
         if (language.equals(current.language())) {
            return;
         }
         current.withLanguage(language).save(dataRoot);
         LOG.log(java.lang.System.Logger.Level.INFO, "Idioma del juego sincronizado con el lanzador: " + language);
      } catch (IOException | RuntimeException exception) {
         LOG.log(java.lang.System.Logger.Level.WARNING,
            "No se pudo sincronizar el idioma del juego con el lanzador", exception);
      }
   }

   /** Installs the network guard: every http/https attempt by the game fails immediately, with no sockets opened. */
   private static void installOfflineNetwork() {
      try {
         OfflineNetwork.install();
      } catch (RuntimeException | Error exception) {
         LOG.log(java.lang.System.Logger.Level.WARNING, "No se pudo instalar el bloqueo de red del modo local", exception);
      }
   }

   /** Dev editions only: shared missions directory chosen in the launcher (empty = the default). */
   private static void applyDevMissions(String devMissions) {
      if (!devMissions.isEmpty()) {
         System.setProperty("zlport.ios.missions", devMissions);
      }
   }

   private static Optional<Config> parse(Settings settings, Path dataDir, String... args) {
      for (int i = 0; i < args.length; i++) {
         if (args[i].equals("--size") || args[i].startsWith("--size=")) {
            throw new IllegalArgumentException("--size no se acepta: la pantalla lógica del port iOS es fija de 1136x640; redimensiona la ventana desde el sistema.");
         }

         if (args[i].equals("--data-dir") || args[i].equals("--midlet")) {
            i++;
         }
      }

      Optional<Config> config = Config.parse(settings, dataDir, args);
      if (config.isPresent() && !"com.dchoc.DCiDead".equals(config.orElseThrow().midlet())) {
         throw new IllegalArgumentException("El port iOS solo usa el MIDlet com.dchoc.DCiDead.");
      } else {
         return config;
      }
   }

   private static boolean usesProfilePicker(String[] args) {
      for (String arg : args) {
         if ("--no-profile-picker".equals(arg)) {
            return false;
         }
      }
      return true;
   }

   private static String[] withoutOption(String[] args, String option) {
      return java.util.Arrays.stream(args).filter(argument -> !option.equals(argument)).toArray(String[]::new);
   }

   private static String[] withoutDataDirectory(String[] args) {
      java.util.ArrayList<String> filtered = new java.util.ArrayList<>();
      for (int index = 0; index < args.length; index++) {
         if ("--data-dir".equals(args[index])) {
            index++;
         } else {
            filtered.add(args[index]);
         }
      }
      return filtered.toArray(String[]::new);
   }

   static Path defaultDataDir() {
      String property = System.getProperty("zlport.dataDir");
      if (property != null && !property.isBlank()) {
         return Path.of(property);
      }

      String appData = System.getenv("APPDATA");
      return appData != null && !appData.isBlank() ? Path.of(appData, "ZombieLane-1.4.4") : Path.of(System.getProperty("user.home"), ".zombielane-1.4.4");
   }

   static Size logicalSize() {
      return new Size(1136, 640);
   }

   static Launcher createLauncher(Config config, FrameListener listener) {
      return new Launcher(config, listener, logicalSize());
   }

   static void installRuntime(Path bundle, Path dataDir, int energyRechargeSeconds, float spawnMultiplier, int neighborIntervalMinutes) {
      installRuntime(bundle, dataDir, energyRechargeSeconds, spawnMultiplier, neighborIntervalMinutes, false, List.of());
   }

   static void installRuntime(
      Path bundle,
      Path dataDir,
      int energyRechargeSeconds,
      float spawnMultiplier,
      int neighborIntervalMinutes,
      boolean cashCheat,
      List<LocalProfile> localProfiles
   ) {
      Ios.install(
         new PcIosPlatform(
            bundle, dataDir, 1136, 640, energyRechargeSeconds * 1000, spawnMultiplier, neighborIntervalMinutes, cashCheat, localProfiles
         )
      );
      Platform.installDriver(new IosDriver());
   }

   /**
    * Selects the mission definition sources: the shared missions directory
    * (bundle, then shared pack). Returns that directory.
    */
   static String configureMissionSource(Path dataRoot) {
      String directory = missionsDirectory(dataRoot).toString();
      System.setProperty("zlport.ios.missions", directory);
      Toolkit.setSharedMissionsEnabled(true);
      return directory;
   }

   static Path missionsDirectory(Path dataRoot) {
      String property = System.getProperty("zlport.ios.missions");
      if (property != null && !property.isBlank()) {
         return Path.of(property).toAbsolutePath().normalize();
      }

      return dataRoot.toAbsolutePath().normalize().resolve("missions");
   }

   static Path bundleDirectory() {
      String property = System.getProperty("zlport.ios.bundle");
      if (property != null && !property.isBlank()) {
         return Path.of(property).toAbsolutePath().normalize();
      }

      try {
         Path location = Path.of(IosMain.class.getProtectionDomain().getCodeSource().getLocation().toURI());
         return installedBundle(location);
      } catch (URISyntaxException exception) {
         throw new IllegalStateException("No se pudo localizar la instalación del port iOS", exception);
      }
   }

   static Path installedBundle(Path codeLocation) {
      Path location = codeLocation.toAbsolutePath().normalize();
      Path installation = location;
      if (location.getFileName().toString().endsWith(".jar")) {
         installation = location.getParent();
         if (installation.getFileName() != null && installation.getFileName().toString().equals("lib")) {
            installation = installation.getParent();
         }
      }

      return installation.resolve("game-assets-ios");
   }

   private static void logSessionAction(String event, String accountId) {
      try {
         Map<String, String> details = new LinkedHashMap<>();
         details.put("event", event);
         details.put("mode", "local");
         details.put("version", VERSION);
         if (accountId != null && !accountId.isBlank()) {
            details.put("account_id", accountId);
         }
         Ios.platform().logPlayerAction(details);
      } catch (IllegalStateException ignored) {
         // El runtime ya se desinstaló (o todavía no se instaló).
      }
   }

   private static void printStartupSummary(Path dataRoot, Path runtimeDir, String accountId) {
      LOG.log(java.lang.System.Logger.Level.INFO, "Zombie Lane " + VERSION + " (alpha, offline)");
      LOG.log(java.lang.System.Logger.Level.INFO,
         "Modo: local (sin red) | Datos: " + dataRoot.toAbsolutePath()
            + " | Perfil: " + runtimeDir.toAbsolutePath()
            + (accountId == null ? "" : " | Cuenta local: " + accountId));
   }

   private static void logSessionSummary(Result result, int exitCode) {
      double seconds = result.seconds();
      double fps = seconds <= 0.0 ? 0.0 : result.frames() / seconds;
      LOG.log(java.lang.System.Logger.Level.INFO,
         String.format(Locale.ROOT,
            "Sesión finalizada: %d fotogramas en %.1f s (%.1f FPS), salida %d",
            result.frames(), seconds, fps, exitCode));
      if (result.glErrors() > 0) {
         LOG.log(java.lang.System.Logger.Level.WARNING, "Errores de OpenGL detectados: " + result.glErrors());
      }
      if (!result.offThreadGl().isEmpty()) {
         LOG.log(java.lang.System.Logger.Level.WARNING,
            "Llamadas OpenGL fuera del hilo: " + result.offThreadGl().size());
      }
      if (!result.notPorted().isEmpty()) {
         LOG.log(java.lang.System.Logger.Level.INFO,
            "Funciones no portadas usadas: " + result.notPorted().size());
      }
   }

   private static Path reportFailure(Config config, LogFile logFile, Path reportDir) {
      Path report = null;

      try {
         report = CrashReport.write(
            reportDir, LocalDateTime.now(), config.toString(), logFile == null ? List.of() : logFile.tail(), logFile == null ? null : logFile.path()
         );
         LOG.log(java.lang.System.Logger.Level.ERROR, "Informe de fallo guardado en " + report.toAbsolutePath());
      } catch (IOException | RuntimeException exception) {
         LOG.log(java.lang.System.Logger.Level.ERROR, "No se pudo guardar el informe de fallo", exception);
      }

      if (config.visible()) {
         WindowsDialogs.showError(
            "Zombie Lane " + VERSION,
            "Zombie Lane " + VERSION + " encontró un error y va a cerrarse."
               + (report == null ? "" : "\n\nDetalles en:\n" + report.toAbsolutePath())
         );
      }
      return report;
   }
}
