import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Draws framing test cards: grid, centre cross, coloured edges, size label. Usage: java TestCards.java <outDir> */
public class TestCards {
  record Card(String name, int w, int h, Color bg) {}

  public static void main(String[] args) throws Exception {
    File out = new File(args[0]);
    out.mkdirs();
    Card[] cards = {
      new Card("card_01_portrait_3x4", 1500, 2000, new Color(0x1E3A5F)),
      new Card("card_02_landscape_4x3", 2000, 1500, new Color(0x4A1E5F)),
      new Card("card_03_square", 1600, 1600, new Color(0x1E5F3A)),
      new Card("card_04_tall_9x21", 900, 2100, new Color(0x5F3A1E)),
      new Card("card_05_wide_21x9", 2100, 900, new Color(0x5F1E2E)),
      new Card("card_06_tiny_300", 300, 400, new Color(0x2E2E2E)),
      new Card("card_07_huge_6000", 6000, 4000, new Color(0x1E4F5F)),
      new Card("card_08_phone_1080x2340", 1080, 2340, new Color(0x3A3A1E)),
    };
    for (Card c : cards) {
      ImageIO.write(draw(c), "jpg", new File(out, c.name + ".jpg"));
      System.out.println(c.name + " " + c.w + "x" + c.h);
    }
    // PNG, so the black stays exactly black for the app's "black turns see-through" import.
    ImageIO.write(homeOnBlack(1080, 2340), "png", new File(out, "screen_home_on_black.png"));
    System.out.println("screen_home_on_black 1080x2340");
  }

  /**
   * A stand-in for a home-screen screenshot taken over a black wallpaper, for testing the
   * editor's "Use my home screen" overlay: clock widget, a 5-column app grid, dock and search bar.
   */
  static BufferedImage homeOnBlack(int w, int h) {
    BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
    Graphics2D g = img.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g.setColor(Color.BLACK);
    g.fillRect(0, 0, w, h);
    g.setColor(Color.WHITE);
    // Status bar and a left-aligned clock widget
    g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 38));
    g.drawString("14:30", 60, 70);
    g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 190));
    g.drawString("14:30", 70, 420);
    g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 46));
    g.drawString("Sunday, 29 November  ·  12°C", 80, 500);
    // App grid: 5 columns, three rows near the bottom, a few gaps like a real home screen
    Color[] palette = {
      new Color(0x34B356), new Color(0x3B8CF0), new Color(0xE5486D), new Color(0xF07A2A), new Color(0x7A5AF0),
      new Color(0x16A3B8), new Color(0xD9433B), new Color(0x2EA66B), new Color(0x6E737D), new Color(0xDCC97E),
    };
    String[] names = {"Phone", "Chat", "Photos", "Music", "Notes", "Maps", "Video", "Fit", "Settings", "Files"};
    int cols = 5, icon = 150, cellW = w / cols;
    int[][] filled = {{1, 1, 0, 1, 1}, {1, 0, 1, 1, 0}, {1, 1, 1, 1, 1}};
    g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 34));
    int n = 0;
    for (int row = 0; row < filled.length; row++) {
      int top = 1330 + row * 250;
      for (int col = 0; col < cols; col++) {
        if (filled[row][col] == 0) continue;
        int x = col * cellW + (cellW - icon) / 2;
        g.setColor(palette[n % palette.length]);
        g.fillRoundRect(x, top, icon, icon, 70, 70);
        g.setColor(Color.WHITE);
        g.fillOval(x + icon / 2 - 28, top + icon / 2 - 28, 56, 56);
        String name = names[n % names.length];
        int tw = g.getFontMetrics().stringWidth(name);
        g.drawString(name, col * cellW + (cellW - tw) / 2, top + icon + 44);
        n++;
      }
    }
    // Search bar and dock
    g.setColor(new Color(0x3A3A3A));
    g.fillRoundRect(60, 2090, w - 120, 120, 120, 120);
    g.setColor(new Color(0xBBBBBB));
    g.drawString("Search", 140, 2162);
    g.setColor(Color.WHITE);
    g.fillRoundRect(w / 2 - 70, h - 30, 140, 10, 10, 10);
    g.dispose();
    return img;
  }

  static BufferedImage draw(Card c) {
    int w = c.w, h = c.h;
    BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
    Graphics2D g = img.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g.setColor(c.bg);
    g.fillRect(0, 0, w, h);

    // 10% grid with labelled lines
    int min = Math.min(w, h);
    float stroke = Math.max(1f, min / 400f);
    g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, Math.max(9, min / 40)));
    for (int i = 1; i < 10; i++) {
      g.setColor(new Color(255, 255, 255, i == 5 ? 0 : 70));
      g.setStroke(new BasicStroke(stroke));
      int x = w * i / 10, y = h * i / 10;
      g.drawLine(x, 0, x, h);
      g.drawLine(0, y, w, y);
      g.setColor(new Color(255, 255, 255, 140));
      g.drawString(i * 10 + "%", x + stroke * 2, edge(min) + g.getFont().getSize() + stroke * 2);
      g.drawString(i * 10 + "%", stroke * 2 + edge(min), y - stroke * 2);
    }

    // Coloured edge bands: top red, right green, bottom blue, left yellow
    int band = edge(min);
    g.setColor(new Color(0xE53935)); g.fillRect(0, 0, w, band);
    g.setColor(new Color(0x43A047)); g.fillRect(w - band, 0, band, h);
    g.setColor(new Color(0x1E88E5)); g.fillRect(0, h - band, w, band);
    g.setColor(new Color(0xFDD835)); g.fillRect(0, 0, band, h);

    // Corner markers
    g.setColor(Color.WHITE);
    g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(10, min / 22)));
    String[] corners = {"TL", "TR", "BL", "BR"};
    FontMetrics fm = g.getFontMetrics();
    int pad = band * 2;
    g.drawString(corners[0], pad, pad + fm.getAscent());
    g.drawString(corners[1], w - pad - fm.stringWidth(corners[1]), pad + fm.getAscent());
    g.drawString(corners[2], pad, h - pad - fm.getDescent());
    g.drawString(corners[3], w - pad - fm.stringWidth(corners[3]), h - pad - fm.getDescent());

    // Centre cross and circle
    g.setColor(Color.WHITE);
    g.setStroke(new BasicStroke(stroke * 2));
    int arm = min / 6;
    g.drawLine(w / 2 - arm, h / 2, w / 2 + arm, h / 2);
    g.drawLine(w / 2, h / 2 - arm, w / 2, h / 2 + arm);
    g.drawOval(w / 2 - arm / 2, h / 2 - arm / 2, arm, arm);

    // Label
    g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(12, min / 14)));
    fm = g.getFontMetrics();
    String label = w + " × " + h;
    g.drawString(label, (w - fm.stringWidth(label)) / 2, h / 2 + arm + fm.getAscent() + stroke * 4);
    g.dispose();
    return img;
  }

  static int edge(int min) { return Math.max(4, min / 60); }
}
