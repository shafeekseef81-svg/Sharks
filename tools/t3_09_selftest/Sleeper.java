/** A Java program the check script did not start (like an IDE or a Gradle daemon): it must survive the script. */
public class Sleeper {
    public static void main(String[] args) throws Exception {
        Thread.sleep(10 * 60 * 1000L);
    }
}
