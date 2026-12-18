package zlport.launcher;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

/**
 * Own state of the pre-game launcher, stored in {@code launcher.properties} in
 * the profile root (by default {@code %APPDATA%\ZombieLane-1.4.4}). It keeps
 * the last local profile, the launcher language and the console preference:
 * UI convenience only. Per-profile game options live where the game already
 * reads them ({@code zombie-lane.properties}), so there is no second source of
 * truth.
 *
 * <p>This public client is offline only. Legacy connection keys from older
 * builds are never read and are dropped the next time the file is saved.</p>
 */
public final class PreLauncherState {
   public static final String FILE_NAME = "launcher.properties";
   static final String LAST_PROFILE = "profile.last";
   static final String LANGUAGE = "language";
   static final String SHOW_CONSOLE = "console.visible";
   /** Dev editions only: shared missions directory; empty value = the default. */
   static final String DEV_MISSIONS = "dev.missions-directory";

   /** Keys written by older builds for the removed online mode; dropped on load. */
   private static final String[] LEGACY_KEYS = {
      "mode", "server.host", "server.port", "server.user", "server.remember-user"
   };

   private final String lastProfile;
   private final String devMissions;
   private final String language;
   private final boolean showConsole;

   private PreLauncherState(String lastProfile, String devMissions, String language, boolean showConsole) {
      this.lastProfile = lastProfile == null ? "" : lastProfile.strip();
      this.devMissions = devMissions == null ? "" : devMissions.strip();
      this.language = LauncherLanguage.normalize(language).orElse("");
      this.showConsole = showConsole;
   }

   public static PreLauncherState of(String lastProfile, String devMissions, String language) {
      String resolvedProfile = lastProfile == null ? "" : lastProfile.strip();
      if (!resolvedProfile.matches("\\d{15}")) {
         resolvedProfile = "";
      }
      return new PreLauncherState(resolvedProfile, devMissions, language, false);
   }

   public static PreLauncherState defaults() {
      return new PreLauncherState("", "", "", false);
   }

   /** Reads the file; any missing or invalid value falls back to the defaults. */
   public static PreLauncherState load(Path dataRoot) {
      Path file = dataRoot.resolve(FILE_NAME);
      if (!Files.isRegularFile(file)) {
         return defaults();
      }

      Properties p = new Properties();
      try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
         p.load(r);
      } catch (IOException | IllegalArgumentException e) {
         return defaults();
      }

      String devMissions = p.getProperty(DEV_MISSIONS, "").strip();
      String lastProfile = p.getProperty(LAST_PROFILE, "").strip();
      if (!lastProfile.matches("\\d{15}")) {
         lastProfile = "";
      }
      String language = LauncherLanguage.normalize(p.getProperty(LANGUAGE, "").strip()).orElse("");
      boolean showConsole = Boolean.parseBoolean(p.getProperty(SHOW_CONSOLE, "false").strip());
      PreLauncherState state = new PreLauncherState(lastProfile, devMissions, language, showConsole);
      boolean hasLegacy = false;
      for (String key : LEGACY_KEYS) {
         if (p.containsKey(key)) {
            hasLegacy = true;
            break;
         }
      }
      if (hasLegacy) {
         try {
            state.save(dataRoot);
         } catch (IOException | RuntimeException ignored) {
            // Scrubbing legacy keys is best effort; they are never read anyway.
         }
      }
      return state;
   }

   /** Writes the file atomically (temporary file then move). */
   public void save(Path dataRoot) throws IOException {
      Files.createDirectories(dataRoot);
      Path file = dataRoot.resolve(FILE_NAME);
      Path tmp = dataRoot.resolve(FILE_NAME + ".tmp");
      try {
         Files.writeString(tmp, this.render(), StandardCharsets.UTF_8);
         try {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
         }
      } finally {
         Files.deleteIfExists(tmp);
      }
   }

   private String render() {
      String n = System.lineSeparator();
      StringBuilder s = new StringBuilder();
      s.append("# Pre-game launcher state. Convenience only: game and launch options").append(n);
      s.append("# live in zombie-lane.properties inside each profile folder.").append(n);
      if (!this.language.isEmpty()) {
         s.append(LANGUAGE).append('=').append(this.language).append(n);
      }
      s.append(LAST_PROFILE).append('=').append(this.lastProfile).append(n);
      if (!this.devMissions.isEmpty()) {
         // Hand-rolled writer: escape backslashes the way java.util.Properties reads them.
         s.append(DEV_MISSIONS).append('=').append(this.devMissions.replace("\\", "\\\\")).append(n);
      }
      s.append(SHOW_CONSOLE).append('=').append(this.showConsole).append(n);
      return s.toString();
   }

   /** Test hook: the rendered file text without touching the disk. */
   static String renderText(PreLauncherState state) {
      return state.render();
   }

   public String lastProfile() {
      return this.lastProfile;
   }

   public String devMissions() {
      return this.devMissions;
   }

   public String language() {
      return this.language;
   }

   public boolean showConsole() {
      return this.showConsole;
   }

   public PreLauncherState withMissionDirectory(String directory) {
      return new PreLauncherState(this.lastProfile, directory, this.language, this.showConsole);
   }

   public PreLauncherState withLanguage(String language) {
      return new PreLauncherState(this.lastProfile, this.devMissions, language, this.showConsole);
   }

   public PreLauncherState withShowConsole(boolean showConsole) {
      return new PreLauncherState(this.lastProfile, this.devMissions, this.language, showConsole);
   }
}
