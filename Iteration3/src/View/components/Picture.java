package View.components;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Paints a packed image so that it covers an area (cropped, never stretched). The scaled copy is kept at the
 * screen's real pixel size and drawn 1:1: rescaling a full background on every repaint costs tens of
 * milliseconds, a plain copy less than one.
 */
public final class Picture {

    private BufferedImage scaled;
    private String scaledName;

    /**
     * @param focusX which part survives a horizontal crop: 0 keeps the left edge, 1 the right edge
     * @param focusY the same vertically: 0 keeps the top, 1 the bottom
     * @return {@code false} if the image is not packed, so the caller can paint something else
     */
    public boolean paint(Graphics2D g, String name, int width, int height, double focusX, double focusY) {
        BufferedImage source = name == null ? null : Assets.image(name);
        if (source == null || width <= 0 || height <= 0) {
            return false;
        }
        double device = Math.max(1, Math.abs(g.getTransform().getScaleX()));
        int w = (int) Math.round(width * device);
        int h = (int) Math.round(height * device);
        if (scaled == null || scaled.getWidth() != w || scaled.getHeight() != h || !name.equals(scaledName)) {
            scaled = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            scaledName = name;
            double k = Math.max(w / (double) source.getWidth(), h / (double) source.getHeight());
            int sw = (int) Math.ceil(source.getWidth() * k);
            int sh = (int) Math.ceil(source.getHeight() * k);
            Graphics2D into = scaled.createGraphics();
            into.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            into.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            into.drawImage(source, (int) Math.round((w - sw) * focusX), (int) Math.round((h - sh) * focusY),
                    sw, sh, null);
            into.dispose();
        }
        g.drawImage(scaled, 0, 0, width, height, null);
        return true;
    }
}
