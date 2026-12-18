package dev.brisa.tray;

/// A square icon picture: `width × height` pixels, row-major, as ARGB ints
/// (non-premultiplied alpha).
public record TrayImage(int width, int height, int[] argb) {

    public TrayImage {
        if (width <= 0 || height <= 0 || argb.length != width * height) {
            throw new IllegalArgumentException("expected " + width + "×" + height + " pixels, got " + argb.length);
        }
    }

    /// The pixels as D-Bus `ay` for StatusNotifierItem: ARGB32 in network byte order.
    public byte[] toNetworkOrderBytes() {
        byte[] data = new byte[argb.length * 4];
        int i = 0;
        for (int pixel : argb) {
            data[i++] = (byte) (pixel >>> 24);
            data[i++] = (byte) (pixel >>> 16);
            data[i++] = (byte) (pixel >>> 8);
            data[i++] = (byte) pixel;
        }
        return data;
    }
}
