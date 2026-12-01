import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.io.OutputStream;
import java.lang.reflect.Method;
import javax.swing.*;
import rapidrescue.gui.RapidRescueApp;

/** Records the app's guided demo to an MP4 by painting the real window 30 times a second into ffmpeg. */
public class DemoRecorder {
    public static void main(String[] a) throws Exception {
        String out = a[0];
        double scale = Double.parseDouble(a[1]);
        int seconds = Integer.parseInt(a[2]);
        final RapidRescueApp[] app = new RapidRescueApp[1];
        SwingUtilities.invokeAndWait(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception e) { }
            app[0] = new RapidRescueApp();
            app[0].setSize(1280, 800);
            app[0].setFocusableWindowState(false);           // never steals focus or clicks while recording
            Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            app[0].setLocation(screen.x + screen.width + 400, screen.y + screen.height + 400);   // off-screen
            app[0].setVisible(true);
        });
        Thread.sleep(600);
        JRootPane root = app[0].getRootPane();
        int w = (int) (root.getWidth() * scale) / 2 * 2, h = (int) (root.getHeight() * scale) / 2 * 2;
        Process ff = new ProcessBuilder("ffmpeg", "-y", "-v", "error", "-f", "rawvideo", "-pix_fmt", "abgr",
                "-s", w + "x" + h, "-r", "30", "-i", "-", "-c:v", "h264_videotoolbox", "-b:v", "40M",
                "-pix_fmt", "yuv420p", out).redirectOutput(ProcessBuilder.Redirect.INHERIT).redirectError(ProcessBuilder.Redirect.INHERIT).start();
        OutputStream os = ff.getOutputStream();
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_4BYTE_ABGR);
        byte[] bytes = ((DataBufferByte) img.getRaster().getDataBuffer()).getData();
        Method start = RapidRescueApp.class.getDeclaredMethod("startDemo");
        start.setAccessible(true);
        SwingUtilities.invokeAndWait(() -> { try { start.invoke(app[0]); } catch (Exception e) { throw new RuntimeException(e); } });
        long t0 = System.nanoTime();
        long written = 0, total = seconds * 30L;
        while (written < total) {
            SwingUtilities.invokeAndWait(() -> {
                Graphics2D g = img.createGraphics();
                g.setColor(Color.WHITE); g.fillRect(0, 0, w, h);
                g.scale(scale, scale);
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                root.paint(g);
                g.dispose();
            });
            long due = Math.min(total, (System.nanoTime() - t0) * 30 / 1_000_000_000L + 1);
            while (written < due) { os.write(bytes); written++; }      // repeat a frame only if painting fell behind
            long next = t0 + (written * 1_000_000_000L) / 30;            // wait for the next frame's moment
            long wait = (next - System.nanoTime()) / 1_000_000L;
            if (wait > 0) Thread.sleep(wait);
        }
        os.close();
        ff.waitFor();
        System.out.println("recorded " + written + " frames to " + out);
        System.exit(0);
    }
}
