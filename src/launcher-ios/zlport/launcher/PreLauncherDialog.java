package zlport.launcher;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.HeadlessException;
import java.awt.Insets;
import java.awt.event.ItemEvent;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.WindowConstants;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

/**
 * Pre-game graphical launcher: one screen with the local-only profile picker,
 * the launch/game options and a collapsible advanced section. It does not
 * start the game: it returns a {@link Selection} for {@code IosMain} to
 * configure the launch. The logic is separated from Swing (see
 * {@link Fields}, {@link #validateFields} and {@link #optionValues}) so it can
 * be tested without a window.
 *
 * <p>This public client is offline only: there is no server, account or
 * connection UI.</p>
 */
public final class PreLauncherDialog {
   private static final Logger LOG = System.getLogger("zlport.launcher.selector");
   private static final int DEFAULT_WINDOW_WIDTH = 1280;
   private static final int DEFAULT_WINDOW_HEIGHT = 720;
   private static final int MIN_WINDOW_WIDTH = 640;
   private static final int MIN_WINDOW_HEIGHT = 360;
   private static final int MAX_WINDOW_DIMENSION = 16384;
   private static final int MAX_WINDOW_FIELD_LENGTH = 5;
   private static final int MAX_SPAWN_FIELD_LENGTH = 4;

   /** Dialog outcome: chosen local profile (null when the picker is not in use). */
   public record Selection(
      Path profileDir,
      LocalProfiles.ProfileInfo profile,
      String devMissions
   ) {
   }

   /** Raw field values, without Swing, so validation can run outside the dialog. */
   record Fields(
      String width,
      String height,
      boolean maximized,
      boolean fullscreen,
      boolean pauseFocus,
      boolean audio,
      boolean glDebug,
      String level,
      String spawn,
      String energyRecharge,
      boolean cashCheat,
      boolean restoreDefaults
   ) {
      static final Fields EMPTY =
         new Fields("", "", false, false, true, true, false, "INFO", "", "", false, false);
   }

   private final Path dataRoot;
   private PreLauncherState seed;
   private final boolean pickProfile;
   private List<LocalProfiles.ProfileInfo> profiles = List.of();
   private final JDialog dialog =
      new JDialog((java.awt.Frame)null, "Zombie Lane " + IosMain.VERSION, java.awt.Dialog.ModalityType.APPLICATION_MODAL);
   private Optional<Selection> result = Optional.empty();

   private JComboBox<LauncherLanguage.Language> languageBox;
   private JComboBox<LocalProfiles.ProfileInfo> profileBox;
   private javax.swing.border.TitledBorder profileTitle;
   private javax.swing.JComponent profilePanel;
   private String profileTitleText;
   private JTextField widthField;
   private JTextField heightField;
   private JCheckBox maximizedBox;
   private JCheckBox fullscreenBox;
   private JCheckBox pauseFocusBox;
   private JCheckBox audioBox;
   private JCheckBox glDebugBox;
   private JCheckBox showConsoleBox;
   private boolean defaultsRestored;
   private JComboBox<String> levelBox;
   private JTextField spawnField;
   private JCheckBox infiniteEnergyBox;
   private JCheckBox cashCheatBox;
   private Settings currentSettings = Settings.defaults();

   private PreLauncherDialog(Path dataRoot, PreLauncherState seed, boolean pickProfile) {
      this.dataRoot = dataRoot;
      this.seed = seed;
      this.pickProfile = pickProfile;
   }

   /**
    * Opens the dialog and blocks until Play or Cancel. Returns empty when the
    * user cancels or the environment has no display.
    */
   public static Optional<Selection> show(
      Path dataRoot, PreLauncherState seed, boolean pickProfile, List<LocalProfiles.ProfileInfo> profiles
   ) throws IOException {
      try {
         PreLauncherDialog dialog = new PreLauncherDialog(dataRoot, seed, pickProfile);
         return dialog.open(profiles);
      } catch (HeadlessException exception) {
         LOG.log(Level.WARNING, "sin pantalla para el lanzador gráfico; el juego sigue sin diálogo", exception);
         return Optional.empty();
      }
   }

   private Optional<Selection> open(List<LocalProfiles.ProfileInfo> profiles) throws IOException {
      this.profiles = List.copyOf(profiles);
      this.installContent();
      this.dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
      this.dialog.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
         .put(KeyStroke.getKeyStroke("ESCAPE"), "cancelar");
      this.dialog.getRootPane().getActionMap().put(
         "cancelar",
         new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent event) {
               PreLauncherDialog.this.cancel();
            }
         }
      );
      this.dialog.setLocationRelativeTo(null);
      this.dialog.setVisible(true);
      return this.result;
   }

   /** Builds the launcher widgets with the current language and installs them in the dialog. */
   private void installContent() {
      JPanel content = new JPanel(new GridBagLayout());
      content.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
      int row = 0;

      row = this.buildLanguageSection(content, row);
      if (this.pickProfile) {
         row = this.buildProfileSection(content, row, this.profiles);
      }
      row = this.buildGameSection(content, row);
      row = this.buildAdvancedSection(content, row);
      this.reapplyOptions();

      JPanel buttons = new JPanel();
      JButton play = new JButton(LauncherText.get("button.play"));
      play.addActionListener(action -> this.play());
      JButton cancel = new JButton(LauncherText.get("button.cancel"));
      cancel.addActionListener(action -> this.cancel());
      this.dialog.getRootPane().setDefaultButton(play);
      buttons.add(play);
      buttons.add(cancel);
      content.add(buttons, sectionConstraints(row));

      this.dialog.setContentPane(content);
      this.dialog.pack();
      this.dialog.setMinimumSize(this.dialog.getSize());
   }

   private int buildLanguageSection(JPanel content, int row) {
      JPanel section = new JPanel(new GridBagLayout());
      section.setBorder(BorderFactory.createTitledBorder(LauncherText.get("language.title")));
      GridBagConstraints c = newSectionConstraints();
      section.add(new JLabel(LauncherText.get("language.label")), c);
      c = this.fieldCell(c);
      this.languageBox = new JComboBox<>(LauncherLanguage.all().toArray(LauncherLanguage.Language[]::new));
      LauncherLanguage.Language current = LauncherLanguage.find(LauncherText.currentCode())
         .orElseGet(LauncherLanguage::fallback);
      this.languageBox.setSelectedItem(current);
      this.languageBox.setName("launcherLanguage");
      this.languageBox.addItemListener(event -> {
         if (event.getStateChange() == ItemEvent.SELECTED && event.getItem() instanceof LauncherLanguage.Language language) {
            this.changeLanguage(language.code());
         }
      });
      section.add(this.languageBox, c);
      content.add(section, sectionConstraints(row++));
      return row;
   }

   /**
    * Switches the launcher language in place: saves the preference, rebuilds
    * the screen with the new texts and restores the edited option values and
    * the selected profile. The game receives the chosen code on Play.
    */
   private void changeLanguage(String code) {
      if (code == null || code.equals(LauncherText.currentCode())) {
         return;
      }
      Fields edited = this.collectFields();
      boolean showConsole = this.showConsoleBox.isSelected();
      LocalProfiles.ProfileInfo selectedProfile = this.selectedProfile();
      LauncherText.setLanguage(code);
      this.seed = this.seed.withLanguage(code);
      try {
         this.seed.save(this.dataRoot);
      } catch (IOException | RuntimeException exception) {
         LOG.log(Level.WARNING, "No se pudo guardar la preferencia de idioma", exception);
      }
      this.installContent();
      this.reselectProfile(selectedProfile);
      this.applyFields(edited, showConsole);
      this.dialog.revalidate();
      this.dialog.repaint();
   }

   private LocalProfiles.ProfileInfo selectedProfile() {
      if (this.profileBox == null) {
         return null;
      }
      return this.profileBox.getSelectedItem() instanceof LocalProfiles.ProfileInfo profile ? profile : null;
   }

   private void reselectProfile(LocalProfiles.ProfileInfo profile) {
      if (this.profileBox == null || profile == null) {
         return;
      }
      for (int i = 0; i < this.profileBox.getItemCount(); i++) {
         LocalProfiles.ProfileInfo item = this.profileBox.getItemAt(i);
         if (item.id().equals(profile.id())) {
            this.profileBox.setSelectedIndex(i);
            return;
         }
      }
   }

   /** Puts back edited option values after the screen is rebuilt for a language change. */
   private void applyFields(Fields f, boolean showConsole) {
      this.widthField.setText(f.width());
      this.heightField.setText(f.height());
      this.maximizedBox.setSelected(f.maximized());
      this.fullscreenBox.setSelected(f.fullscreen());
      this.pauseFocusBox.setSelected(f.pauseFocus());
      this.audioBox.setSelected(f.audio());
      this.glDebugBox.setSelected(f.glDebug());
      this.levelBox.setSelectedItem(f.level());
      this.spawnField.setText(f.spawn());
      this.infiniteEnergyBox.setSelected("1".equals(f.energyRecharge().strip()));
      this.cashCheatBox.setSelected(f.cashCheat());
      this.showConsoleBox.setSelected(showConsole);
      this.defaultsRestored = f.restoreDefaults();
   }

   private void cancel() {
      this.result = Optional.empty();
      this.dialog.dispose();
   }

   private int buildProfileSection(JPanel content, int row, List<LocalProfiles.ProfileInfo> profiles) {
      JPanel section = new JPanel(new GridBagLayout());
      this.profileTitleText = LauncherText.get("section.profile");
      javax.swing.border.TitledBorder titled =
         BorderFactory.createTitledBorder(this.profileTitleText);
      section.setBorder(titled);
      this.profileTitle = titled;
      this.profilePanel = section;

      GridBagConstraints c = newSectionConstraints();
      c.weightx = 1.0;
      c.fill = GridBagConstraints.HORIZONTAL;
      this.profileBox = new JComboBox<>(profiles.toArray(LocalProfiles.ProfileInfo[]::new));
      if (!profiles.isEmpty()) {
         this.profileBox.setSelectedIndex(0);
      }
      String last = this.seed.lastProfile();
      if (!last.isEmpty()) {
         for (int i = 0; i < profiles.size(); i++) {
            if (profiles.get(i).id().equals(last)) {
               this.profileBox.setSelectedIndex(i);
            }
         }
      }
      section.add(this.profileBox, c);
      this.profileBox.addItemListener(event -> {
         if (event.getStateChange() == ItemEvent.SELECTED) {
            this.reapplyOptions();
         }
      });
      this.profilePanel.setName("localProfiles");

      c = newSectionConstraints();
      c.gridx = 1;
      JButton create = new JButton(LauncherText.get("button.createProfile"));
      create.addActionListener(action -> this.createProfile());
      section.add(create, c);

      content.add(section, sectionConstraints(row++));
      return row;
   }

   private int buildGameSection(JPanel content, int row) {
      JPanel section = new JPanel(new GridBagLayout());
      section.setBorder(BorderFactory.createTitledBorder(LauncherText.get("section.game")));

      GridBagConstraints c = newSectionConstraints();
      this.fullscreenBox = new JCheckBox(LauncherText.get("check.fullscreen"));
      section.add(this.fullscreenBox, c);
      this.maximizedBox = new JCheckBox(LauncherText.get("check.maximized"));
      section.add(this.maximizedBox, nextCell(c));

      c = this.nextRow(c);
      section.add(new JLabel(LauncherText.get("label.windowSize")), c);
      c = this.fieldCell(c);
      this.widthField = new JTextField(4);
      this.heightField = new JTextField(4);
      this.integerField(this.widthField, MAX_WINDOW_FIELD_LENGTH);
      this.integerField(this.heightField, MAX_WINDOW_FIELD_LENGTH);
      javax.swing.JPanel size = new javax.swing.JPanel();
      size.add(this.widthField);
      size.add(new JLabel("x"));
      size.add(this.heightField);
      section.add(size, c);

      c = this.nextRow(c);
      this.pauseFocusBox = new JCheckBox(LauncherText.get("check.pauseFocus"));
      section.add(this.pauseFocusBox, c);
      this.audioBox = new JCheckBox(LauncherText.get("check.audio"));
      section.add(this.audioBox, nextCell(c));

      c = this.nextRow(c);
      section.add(new JLabel(LauncherText.get("label.spawn")), c);
      c = this.fieldCell(c);
      this.spawnField = new JTextField(4);
      this.decimalField(this.spawnField, MAX_SPAWN_FIELD_LENGTH);
      section.add(this.spawnField, c);

      c = this.nextRow(c);
      this.infiniteEnergyBox = new JCheckBox(LauncherText.get("check.energyInfinite"));
      this.cashCheatBox = new JCheckBox(LauncherText.get("check.cashCheat"));
      section.add(this.infiniteEnergyBox, c);
      section.add(this.cashCheatBox, nextCell(c));

      c = this.nextRow(c);
      JButton reset = new JButton(LauncherText.get("button.safeDefaults"));
      reset.addActionListener(action -> this.restoreSafeDefaults());
      section.add(reset, c);

      content.add(section, sectionConstraints(row++));
      return row;
   }

   private int buildAdvancedSection(JPanel content, int row) {
      JCheckBox advancedToggle = new JCheckBox(LauncherText.get("check.advanced"));
      JPanel advanced = new JPanel(new GridBagLayout());
      advanced.setBorder(BorderFactory.createTitledBorder(LauncherText.get("section.advanced")));
      advanced.setVisible(false);
      advancedToggle.addItemListener(event -> {
         advanced.setVisible(event.getStateChange() == ItemEvent.SELECTED);
         this.dialog.pack();
      });

      GridBagConstraints c = newSectionConstraints();
      advanced.add(new JLabel(LauncherText.get("label.logLevel")), c);
      c = this.fieldCell(c);
      this.levelBox = new JComboBox<>(new String[] { "SEVERE", "WARNING", "INFO", "CONFIG", "FINE", "FINER", "FINEST", "ALL", "OFF" });
      advanced.add(this.levelBox, c);

      c = this.nextRow(c);
      this.glDebugBox = new JCheckBox(LauncherText.get("check.glDebug"));
      advanced.add(this.glDebugBox, c);

      c = this.nextRow(c);
      this.showConsoleBox = new JCheckBox(LauncherText.get("check.showConsole"));
      this.showConsoleBox.setSelected(this.seed.showConsole());
      advanced.add(this.showConsoleBox, c);

      // Dev editions only: the src-release body adds nothing, so the player
      // binary has no dev missions field at all.
      c = newSectionConstraints();
      c.gridy = 1;
      zlport.dev.LauncherDevOptions.addSharedMissionsField(advanced, c, this.seed.devMissions());

      content.add(advancedToggle, sectionConstraints(row++));
      content.add(advanced, sectionConstraints(row++));
      return row;
   }

   /** Applies the selected profile's options, or the defaults when no profile exists. */
   private void reapplyOptions() {
      this.defaultsRestored = false;
      Settings settings = Settings.defaults();
      if (this.profileBox != null) {
         Object item = this.profileBox.getSelectedItem();
         if (item instanceof LocalProfiles.ProfileInfo profile) {
            try {
               settings = Settings.load(profile.directory());
            } catch (RuntimeException exception) {
               LOG.log(Level.WARNING, "opciones del perfil por defecto (no se pudieron leer)", exception);
            }
         }
      }
      this.currentSettings = settings;
      this.applySettings(settings);
   }

   private void applySettings(Settings settings) {
      this.widthField.setText(String.valueOf(settings.width() != null ? settings.width() : DEFAULT_WINDOW_WIDTH));
      this.heightField.setText(String.valueOf(settings.height() != null ? settings.height() : DEFAULT_WINDOW_HEIGHT));
      this.maximizedBox.setSelected(settings.maximized());
      this.fullscreenBox.setSelected(settings.fullscreen());
      this.pauseFocusBox.setSelected(settings.pauseOnFocusLoss());
      this.audioBox.setSelected(settings.audio());
      this.glDebugBox.setSelected(settings.glDebug());
      this.levelBox.setSelectedItem(settings.logLevel());
      this.spawnField.setText(String.valueOf(settings.spawnMultiplier()));
      this.infiniteEnergyBox.setSelected(settings.energyRechargeSeconds() == 1);
      this.cashCheatBox.setSelected(settings.cashCheat());
   }

   /** Restores conservative game defaults without changing the selected profile. */
   private void restoreSafeDefaults() {
      this.defaultsRestored = true;
      this.currentSettings = Settings.defaults();
      this.widthField.setText("1136");
      this.heightField.setText("640");
      this.maximizedBox.setSelected(false);
      this.fullscreenBox.setSelected(false);
      this.pauseFocusBox.setSelected(true);
      this.audioBox.setSelected(true);
      this.glDebugBox.setSelected(false);
      this.levelBox.setSelectedItem("INFO");
      this.spawnField.setText(String.valueOf(Settings.SPAWN_MULTIPLIER_DEFAULT));
      this.infiniteEnergyBox.setSelected(false);
      this.cashCheatBox.setSelected(false);
   }

   private void createProfile() {
      String name = JOptionPane.showInputDialog(
         this.dialog, LauncherText.get("profile.namePrompt"), LauncherText.get("profile.createTitle"), JOptionPane.PLAIN_MESSAGE
      );
      if (name == null) {
         return;
      }
      if (name.strip().isEmpty()) {
         JOptionPane.showMessageDialog(
            this.dialog, LauncherText.get("profile.nameRequired"), "Zombie Lane", JOptionPane.INFORMATION_MESSAGE
         );
         return;
      }
      try {
         Optional<LocalProfiles.ProfileInfo> created = LocalProfiles.createNew(this.dataRoot, name);
         if (created.isEmpty()) {
            return;
         }
         LocalProfiles.ProfileInfo createdProfile = created.orElseThrow();
         List<LocalProfiles.ProfileInfo> profiles = LocalProfiles.profiles(this.dataRoot);
         this.profileBox.removeAllItems();
         for (LocalProfiles.ProfileInfo profile : profiles) {
            this.profileBox.addItem(profile);
         }
         boolean found = false;
         for (int i = 0; i < profiles.size(); i++) {
            if (profiles.get(i).id().equals(createdProfile.id())) {
               this.profileBox.setSelectedIndex(i);
               found = true;
            }
         }
         if (!found) {
            this.reapplyOptions();
         }
      } catch (IOException | RuntimeException exception) {
         JOptionPane.showMessageDialog(
            this.dialog, LauncherText.format("profile.createFailed", exception.getMessage()), "Zombie Lane", JOptionPane.ERROR_MESSAGE
         );
      }
   }

   private void integerField(JTextField field, int maxLength) {
      AbstractDocument document = (AbstractDocument) field.getDocument();
      document.setDocumentFilter(new FieldFilter(maxLength, "\\d*"));
   }

   private void decimalField(JTextField field, int maxLength) {
      AbstractDocument document = (AbstractDocument) field.getDocument();
      document.setDocumentFilter(new FieldFilter(maxLength, "\\d*(?:[.,]\\d*)?"));
   }

   private static final class FieldFilter extends DocumentFilter {
      private final int maxLength;
      private final String pattern;

      private FieldFilter(int maxLength, String pattern) {
         this.maxLength = maxLength;
         this.pattern = pattern;
      }

      @Override
      public void insertString(FilterBypass filter, int offset, String text, AttributeSet attributes) throws BadLocationException {
         this.replace(filter, offset, 0, text, attributes);
      }

      @Override
      public void replace(FilterBypass filter, int offset, int length, String text, AttributeSet attributes) throws BadLocationException {
         String current = filter.getDocument().getText(0, filter.getDocument().getLength());
         String insertion = text == null ? "" : text;
         String candidate = current.substring(0, offset) + insertion + current.substring(offset + length);
         if (candidate.length() <= this.maxLength && (this.pattern == null || candidate.matches(this.pattern))) {
            super.replace(filter, offset, length, text, attributes);
         }
      }
   }

   private Fields collectFields() {
      return new Fields(
         this.widthField.getText(),
         this.heightField.getText(),
         this.maximizedBox.isSelected(),
         this.fullscreenBox.isSelected(),
         this.pauseFocusBox.isSelected(),
         this.audioBox.isSelected(),
         this.glDebugBox.isSelected(),
         String.valueOf(this.levelBox.getSelectedItem()),
         this.spawnField.getText(),
         this.energyRechargeValue(),
         this.cashCheatBox.isSelected(),
         this.defaultsRestored
      );
   }

   /**
    * The energia.recarga value the launcher persists: the infinite-energy
    * checkbox becomes 1; otherwise the profile keeps its current seconds,
    * except a leftover 1 (from a previous checked box), which goes back to
    * the default.
    */
   private String energyRechargeValue() {
      if (this.infiniteEnergyBox.isSelected()) {
         return "1";
      }
      int seconds = this.currentSettings.energyRechargeSeconds();
      return String.valueOf(seconds == 1 ? Settings.ENERGY_RECHARGE_DEFAULT : seconds);
   }

   /** Keys of zombie-lane.properties the launcher writes, with the field values. */
   static Map<String, String> optionValues(Fields f) {
      java.util.Map<String, String> values = new java.util.LinkedHashMap<>();
      values.put(Settings.WIDTH, f.width().strip());
      values.put(Settings.HEIGHT, f.height().strip());
      values.put(Settings.MAXIMIZED, String.valueOf(f.maximized()));
      values.put(Settings.FULLSCREEN, String.valueOf(f.fullscreen()));
      values.put(Settings.PAUSE_ON_FOCUS_LOSS, String.valueOf(f.pauseFocus()));
      values.put(Settings.AUDIO, String.valueOf(f.audio()));
      values.put(Settings.GL_DEBUG, String.valueOf(f.glDebug()));
      values.put(Settings.LOG_LEVEL, f.level().strip().toUpperCase(Locale.ROOT));
      values.put(Settings.SPAWN_MULTIPLIER, f.spawn().strip().replace(',', '.'));
      if (f.restoreDefaults()) {
         values.put(Settings.WHEEL_STEP, "1.06");
         values.put(Settings.NEIGHBOR_INTERVAL, String.valueOf(Settings.NEIGHBOR_INTERVAL_DEFAULT));
      }
      // Offline helpers: the launcher owns these two cheats. roda.passo and
      // vizinho.intervalo stay only in the file, for manual tuning.
      values.put(Settings.ENERGY_RECHARGE, f.energyRecharge().strip());
      values.put(Settings.CASH_CHEAT, String.valueOf(f.cashCheat()));
      return values;
   }

   /** Validates the fields without Swing or network. Returns the problem list; empty means everything is fine. */
   static List<String> validateFields(Fields f) {
      List<String> errors = new ArrayList<>();

      Integer width = dimension(f.width(), MIN_WINDOW_WIDTH);
      Integer height = dimension(f.height(), MIN_WINDOW_HEIGHT);
      if (width == null) {
         errors.add(LauncherText.format("error.width", f.width(), MIN_WINDOW_WIDTH, MAX_WINDOW_DIMENSION));
      }
      if (height == null) {
         errors.add(LauncherText.format("error.height", f.height(), MIN_WINDOW_HEIGHT, MAX_WINDOW_DIMENSION));
      }

      String levelError = levelError(f.level());
      if (levelError != null) {
         errors.add(levelError);
      }
      String spawnError = spawnError(f.spawn());
      if (spawnError != null) {
         errors.add(spawnError);
      }

      return errors;
   }

   private static Integer boundedInteger(String text, int min, int max) {
      String value = text == null ? "" : text.strip();
      if (!value.matches("\\d{1,10}")) {
         return null;
      }
      try {
         int parsed = Integer.parseInt(value);
         return parsed >= min && parsed <= max ? parsed : null;
      } catch (NumberFormatException ignored) {
         return null;
      }
   }

   private static String levelError(String text) {
      String value = text == null ? "" : text.strip().toUpperCase(Locale.ROOT);
      try {
         java.util.logging.Level.parse(value);
         return null;
      } catch (IllegalArgumentException ignored) {
         return LauncherText.format("error.level", text);
      }
   }

   private static String spawnError(String text) {
      String error = LauncherText.format(
         "error.spawn", text, Settings.MIN_SPAWN_MULTIPLIER, Settings.MAX_SPAWN_MULTIPLIER
      );
      String value = text == null ? "" : text.strip().replace(',', '.');
      try {
         float multiplier = Float.parseFloat(value);
         if (!Float.isNaN(multiplier) && !Float.isInfinite(multiplier) && multiplier >= Settings.MIN_SPAWN_MULTIPLIER && multiplier <= Settings.MAX_SPAWN_MULTIPLIER) {
            return null;
         }
      } catch (NumberFormatException ignored) {
      }
      return error;
   }

   private static Integer dimension(String text, int min) {
      return boundedInteger(text, min, MAX_WINDOW_DIMENSION);
   }

   private void play() {
      Fields f = this.collectFields();
      List<String> errors = validateFields(f);
      if (!errors.isEmpty()) {
         JOptionPane.showMessageDialog(
            this.dialog, String.join("\n", errors), LauncherText.get("error.invalidOptionsTitle"), JOptionPane.ERROR_MESSAGE
         );
         return;
      }

      LocalProfiles.ProfileInfo profile = null;
      if (this.pickProfile) {
         Object item = this.profileBox.getSelectedItem();
         if (!(item instanceof LocalProfiles.ProfileInfo chosen)) {
            JOptionPane.showMessageDialog(
               this.dialog, LauncherText.get("profile.noProfiles"), "Zombie Lane", JOptionPane.WARNING_MESSAGE
            );
            return;
         }
         profile = chosen;
      }
      String devMissions = zlport.dev.LauncherDevOptions.sharedMissionsDirectory();

      int width = Integer.parseInt(f.width().strip());
      int height = Integer.parseInt(f.height().strip());
      Launcher.WindowState window =
         new Launcher.WindowState(this.currentSettings.x(), this.currentSettings.y(), width, height, f.maximized(), f.fullscreen());

      try {
         if (profile != null) {
            Settings.saveLauncherOptions(profile.directory(), window, optionValues(f));
            PreLauncherState.of(profile.id(), devMissions, LauncherText.currentCode())
               .withShowConsole(this.showConsoleBox.isSelected()).save(this.dataRoot);
            this.result = Optional.of(new Selection(profile.directory(), profile, devMissions));
         } else {
            Settings.saveLauncherOptions(this.dataRoot, window, optionValues(f));
            PreLauncherState.of(this.seed.lastProfile(), devMissions, LauncherText.currentCode())
               .withShowConsole(this.showConsoleBox.isSelected()).save(this.dataRoot);
            this.result = Optional.of(new Selection(this.dataRoot, null, devMissions));
         }
      } catch (IOException | RuntimeException exception) {
         JOptionPane.showMessageDialog(
            this.dialog, LauncherText.format("error.saveOptions", exception.getMessage()), "Zombie Lane", JOptionPane.ERROR_MESSAGE
         );
         return;
      }

      this.dialog.dispose();
   }

   private static GridBagConstraints nextCell(GridBagConstraints c) {
      GridBagConstraints copy = (GridBagConstraints)c.clone();
      copy.gridx++;
      copy.gridy = c.gridy;
      return copy;
   }

   /** Field cell: the column after a label, stretching with the window. */
   private GridBagConstraints fieldCell(GridBagConstraints label) {
      GridBagConstraints c = nextCell(label);
      c.weightx = 1.0;
      c.fill = GridBagConstraints.HORIZONTAL;
      return c;
   }

   /** Label cell at the start of the next row. */
   private GridBagConstraints nextRow(GridBagConstraints previous) {
      GridBagConstraints c = newSectionConstraints();
      c.gridy = previous.gridy + 1;
      return c;
   }

   private static GridBagConstraints sectionConstraints(int row) {
      GridBagConstraints c = new GridBagConstraints();
      c.gridx = 0;
      c.gridy = row;
      c.fill = GridBagConstraints.HORIZONTAL;
      c.weightx = 1.0;
      c.insets = new Insets(4, 0, 4, 0);
      return c;
   }

   private static GridBagConstraints newSectionConstraints() {
      GridBagConstraints c = new GridBagConstraints();
      c.gridx = 0;
      c.gridy = 0;
      c.insets = new Insets(2, 4, 2, 4);
      c.anchor = GridBagConstraints.WEST;
      c.fill = GridBagConstraints.NONE;
      return c;
   }
}
