package zlport.launcher;

import java.util.Arrays;

/**
 * In-memory hand-off slot for a session password.
 *
 * <p>The value exists only in memory: it is never written to
 * {@code launcher.properties} or {@code zombie-lane.properties}, never printed
 * to any log, never placed on the command line and never put into a system
 * property. The signature keeps it out of generated record {@code toString}
 * output by design.</p>
 *
 * <p>This public offline client never stages a password (it has no online
 * account or connection UI); the slot stays because the game's own session
 * bootstrap ({@code CreateNewSession}) still consumes it with
 * {@link #takeAsString()} and simply receives null.</p>
 */
public final class PendingCredentials {
   private static volatile char[] password;

   private PendingCredentials() {
   }

   /** Stages the password for this JVM run, replacing any previous value. */
   public static void stage(char[] chars) {
      char[] previous = password;
      password = chars == null || chars.length == 0 ? null : Arrays.copyOf(chars, chars.length);
      if (previous != null) {
         Arrays.fill(previous, '\0');
      }
   }

   /**
    * The staged password, or null. The array is a copy: clearing the caller's
    * copy does not affect the staged value.
    */
   static char[] take() {
       char[] chars = password;
       return chars == null ? null : Arrays.copyOf(chars, chars.length);
    }

    /** Consumes the staged password for the legacy session bootstrap; erases stored chars. */
    public static String takeAsString() {
       char[] chars = password;
       password = null;
       if (chars == null) return null;
       try {
          return new String(chars);
       } finally {
          Arrays.fill(chars, '\0');
       }
    }
}
