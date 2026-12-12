package app.shortcats;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.imageio.ImageIO;

public class QrTest {
    static int ok, bad;

    static void eq(String name, Object want, Object got) {
        if (Objects.equals(want, got)) ok++;
        else {
            bad++;
            System.out.println("FAIL " + name + "\n  want: " + want + "\n  got:  " + got);
        }
    }

    static void yes(String name, boolean v) { eq(name, true, v); }

    static final class Jvm implements Qr.Img {
        public byte[] png(Qr.Pix p) throws java.io.IOException {
            BufferedImage b = new BufferedImage(p.w, p.h, BufferedImage.TYPE_INT_ARGB);
            b.setRGB(0, 0, p.w, p.h, p.px, 0, p.w);
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            ImageIO.write(b, "png", o);
            return o.toByteArray();
        }

        public Qr.Pix read(byte[] d) {
            try {
                BufferedImage b = ImageIO.read(new ByteArrayInputStream(d));
                if (b == null) return null;
                int[] px = b.getRGB(0, 0, b.getWidth(), b.getHeight(), null, 0, b.getWidth());
                return new Qr.Pix(b.getWidth(), b.getHeight(), px);
            } catch (java.io.IOException e) {
                return null;
            }
        }
    }

    static Map<String, String> m(String... kv) {
        Map<String, String> r = new LinkedHashMap<String, String>();
        for (int i = 0; i < kv.length; i += 2) r.put(kv[i], kv[i + 1]);
        return r;
    }

    static byte[] make(String text, String... kv) throws Exception {
        Map<String, String> p = m("mode", "Create");
        for (int i = 0; i < kv.length; i += 2) p.put(kv[i], kv[i + 1]);
        return Engine.run("qr", p, text.getBytes(StandardCharsets.UTF_8), null);
    }

    static String read(byte[] img) throws Exception {
        return new String(Engine.run("qr", m("mode", "Read"), img, null), StandardCharsets.UTF_8);
    }

    static String failure(String mode, byte[] in, String... kv) {
        Map<String, String> p = m("mode", mode);
        for (int i = 0; i < kv.length; i += 2) p.put(kv[i], kv[i + 1]);
        try {
            Engine.run("qr", p, in, null);
            return null;
        } catch (Engine.Fail f) {
            return f.getMessage();
        } catch (Exception e) {
            return "other " + e;
        }
    }

    static boolean isPng(byte[] b) {
        return b.length > 8 && (b[0] & 255) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G';
    }

    static BufferedImage img(byte[] png) throws Exception {
        return ImageIO.read(new ByteArrayInputStream(png));
    }

    static byte[] write(BufferedImage b) throws Exception {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        ImageIO.write(b, "png", o);
        return o.toByteArray();
    }

    static BufferedImage copy(BufferedImage s, int type) {
        BufferedImage b = new BufferedImage(s.getWidth(), s.getHeight(), type);
        Graphics2D g = b.createGraphics();
        g.drawImage(s, 0, 0, null);
        g.dispose();
        return b;
    }

    static final String[][] PY = {
        {"Hello", "M", "iVBORw0KGgoAAAANSUhEUgAAAHQAAAB0AQAAAAB84SuKAAAAqUlEQVR42uWVsRHDUAhDHzn3YgPvP5Y3EBMoRVIkLS5Nw/2C03+Ajgq/MS/+4wHvquqprqpe1StBQclC/wBK9Cfd4PGO//jOPb3vZwxj4kV9hQIBA/Is/h+gt/wkAtkBJV7w2/FJyfRKPyBLmIX+AejiHIR2/CYgOdGKXyEyDF7pA7IdbfhJlEiKYTc/quEayTf8Q+M7/pVQ7/3nGdVy/wERRV70rx5+P97x32LGqvpWlwAAAABJRU5ErkJggg=="},
        {"https://example.com/path?q=1&r=2", "L", "iVBORw0KGgoAAAANSUhEUgAAAIQAAACEAQAAAAB5P74KAAAA3ElEQVR42u2WsW0DQAwDT4F7aoPffyxvQE3AFK6SwsXLXaLmHyoI6UAQqvCz5ovf9cc7VdUDTVX1QkcJUPTrcz9hNUww1dc6j9fTmvQHiGk+QD7GSpv4WqdCgV5WBnmu+QSgGWWxFwkxiZOQxNd8PITpqqFWnPs0MsLuxV5SrETC0e1eJImwYpGVjkhkIcfZ6DgiccDX8zyAw7Npnvhs/CMjywIpK84JThStfFhVLaZp2OehBi9zoxr3MMU6D4eTktnqICrMwbs8POCa4w2fqWJAOk82ufp/J7zpfANccY6DfslfFAAAAABJRU5ErkJggg=="},
        {"WIFI:T:WPA;S:Net;P:pass;;", "Q", "iVBORw0KGgoAAAANSUhEUgAAAN4AAADeAQAAAAB6HIMaAAABhUlEQVR42u2YQWocQQxFX1kNXqohB/BRam6QIxnfTD7KHMCgXgY0/CyqZ7JytlFgiqIXrY1KfP3/pSG+PbcX/nKewWfw3wWRFnKnEly4lAAmVcunmKRk7FhiCczzCT0Lf4wNYNZx4RjAGJfmMCn/AMq19cXtn9Tsustj+9qtebYuDm5v4thrA9AKNOYEy8dtywnofsrDFCbZ40/LbAuKWaCcSiStb89s8ZACJq6FBFO0zdYUlhMmHqbAZa1rq8d3NVp539qWiwVdV0F5LPHtyglRLsuJC2Yx1RS3L8Bth+MC6HoxfViyNVYHS6TAhYdJylkua9xlBed12eq1trhN8FBiOVeXVWPltSUNy+IyAcvGnJCUx10awpKCxnwbS7wAZfvaSpJMwrW8Ip054T7z1sPlNnaMi2OXBzsZTGo7oa+Ztzzg8zW5jQFU7yny9WvY9WfxWT9yO3Y1X+R4FNzGO8fl15v6+oQTt5THWivhjT3YGGOnXHZ959SynvuE8dw2P4P/YfA3dKx2dGMoarEAAAAASUVORK5CYII="},
        {"Gr\u00fc\u00dfe \u2603 \u65e5\u672c\u8a9e", "M", "iVBORw0KGgoAAAANSUhEUgAAAMYAAADGAQAAAACh4MLwAAABP0lEQVR42u2YsW0kMQxFH00BG3I6cCnazhYuyR1oS3EBBqhcg+9A9jq5iw44MFgGg9H8hHgi+Ykx8ec4X/hbPJWn8i+KmZldz+N+HjDNzFqZ3FxS4snl4wpdUg1uDWAe/okBr+/tE6NXu23XYN7KVuKKt1UotwYQYsK8jQTQ/lqD22lmB0Cb18bdzGpwQz9BDEL+c1w1cvMEurITQ/u9TG4rhjRcIgR906vCTcOzL1ghlzypww1YoQUrdpJF7vQFUMK0S/ZLsmJcssgMYXfobs9F38ZaqU/7t2fRPfuK4aVmSAzlZiiV4rbRxZAGQCVuO/Z8ezzrzJDtCws8uydeZobsvbdBi0GM86i0v01rcB74x+0081119XZLz8681tmRPH/LTJKyV/J6KfuK8TCFan36YLgo0qf2/FfzVP6j8gW5OhJc3FNENQAAAABJRU5ErkJggg=="},
        {"0123456789012345678901234567890123456789", "H", "iVBORw0KGgoAAAANSUhEUgAAAJQAAACUAQAAAABdRz15AAABDklEQVR42u2WsXEFQQhDH39+Ljq4/su6DkQFcnB2Yo8jNvxEOwQagQRshd8xL/7GJ/dvrqq6hprnucZTgrq4aCVLfm+gxFhDu0tneuCLvuhjPRVwn9DjDYQuRm11WOpRoR56AAPyaj5IkkQmoCSJD+gLbt1USmbJz45xEmGz5EcihGNMlGiNB7bsCLD3/Kxg4YA4gRdZgGPWeC8Q9C2kxuv5IIkUWYHkRL1PwX4E1gm/PJDJAX5vQCXuoVKos+6fHEuW49h7Pz9KRAjEHi9JSAQK2fuvqjoUMq3myH2jNDeYOXA/qukA1xTq/f0ABo9GuHIET6Xxz4lb+yXy9yQ7ObBP0eM+0Hbf1+c/ucp9AdqC3qzWPm3yAAAAAElFTkSuQmCC"},
        {"The quick brown fox jumps over the lazy dog. The quick brown fox jumps over the lazy dog. The quick brown fox jumps over the lazy dog. ", "M", "iVBORw0KGgoAAAANSUhEUgAAAcgAAAHIAQAAAADi2kdHAAADlklEQVR42u1cwZJbMQiTOvv/v6weQJj01p7IVJnZbPJiLmIwQmBT+MfXL8QylrGMZSxj+b9a/gAA67MAigKdU9mPKfTfWxls7/oTau8RlL3L8TBAqL2r8XOwPWxJEh2DlMq19b98Kahc2SuD7ZdYCiAhQiKlCky1GxWEvs5SgNj+I2eXFf5wZ7A9nD/tqmZCIlThOO+A6kcF2/uWZKVFcbjs+LF8OoyJTqDB9mx8ro10ShMnU38TRe2VwfaiJYWpK9uNoqbQRP3cz6FXswTby/tt1SSgBFGsakUqagRSUK2oD8H2tGX5iixtSGyfdTwKAjuz2sPB9rKlZQMRqlzZekIxJO/CAJeAFGyv508Ao/bZsQJlUZeuZYLtdUtBzouCAAmURIGl0XsX1rDhYHs2Pt1WqdKk2O0ju5bmLcp3hAbbu/mzdHgKVhVKiy8VnpA6NLmE+WB7l99y3iqdWicC2WQJ7r8o+tD9/bZFg9YRTJF6Yy3K1I+jJ9y2/LEvu2DRxxCCJSHOZvsGGILt5XpFTyfC8CE3WFhkyF2XWhxsL/Pb2mDLo0u/HUbbbx2yic/T+20JQlpOJraGAPPf3QgNthctXy3iL9IqSmZyaM0nqNYF27vxaS3BmVO7/dlUyU/Uvwbbu/WnK0xZwVXT2gnMHiXqoaJge1wfetspJZH1aIZMhNcjRfjtF9QrK6G6gTIUl9iNl+i3X1KvuPrcc31vAHe+BNv7/my5oMNRU5DOkRYLfdH7viJ/1jQ85CMOFEewrSboVDDqJkywPc5ve7Jk2p1ax87c1Waw/Y74tAuXA1cZw12Sel2wPcyHmrhqfbXg5yceUOi0GmxP86EZOFlDX63E6zVhXt8l2J6uP0cK6vkhzaDQmp3/qGiC7WE+1CNCJFGzJu3efb4eKtEo85qXLX1/wupVfwgI01jhRCvjz+/Jn06fnz1s4GOiKNhe57cevJ3sODMm7+E7Xpb5hPv1yp4j4h+i34dCr2B7nt++s/Uzv/d4LdYu7Do12F7mQ63MenT6tbZLOdIc6BWexBBsL/NboIYSRFFaafXNLMzNCsmf1y1rDAwjI2Bvwn0+e115Emxvx+cmRKMRiU+BZ++8xFsUbA/7c17ilhHWDRiaoiXYfo0/taS9qlbWfFHfJ+XbFYLtYUvpzWWSjkKt9nZdpVAXnWS/PR6fc0WqoHe4d00R9Q024UPfoQ8FoVjGMpaxjGUs/+b1G8XqPH36slPEAAAAAElFTkSuQmCC"},
        {"BEGIN:VCARD\nVERSION:3.0\nFN:Ada Lovelace\nTEL:+15550100\nEND:VCARD", "L", "iVBORw0KGgoAAAANSUhEUgAAAKQAAACkAQAAAAAxzrjsAAABS0lEQVR42u2XsZFdMQwDVzeXrzr4/Zf1OwArgINnnwM78tDZKZBGDDgUBALSKX+O+eBv4zv6T9Fzzr1zDpzDOecu5bVlXnRosV07xbl0gDNczl1Fx94bzhq+n89ymOmJq7fZYOz0RWhW8p5ywN+tBman39qGYQLvZ7NQLy1GTIsFY7OSN9pYqiWxS3ktNr90Ld2qt9q0VcFmpd4POMNhzjBB7g5/aVNjrVrTNXzTooQAZQffT7hOhxfeDpPZwsFgjUpFt+rNIQO5hAxu6cPwgrcD8Hrj3dAH2tpiqjYkW3yAWnhEQtzsN7VCmnat33ifYc6kXOAu8ay0RUpR1nQHBKPYx0J3+FvgADlcc1f9LeNcHnxZ4q9fCtxa1nzooSwpBtzRyZ/vEl6P1RvmZu8ddTL3MDBnzS9sFX3mdE8fkIZq6JI+nO9/y3+N/gArcBPFyZRaDQAAAABJRU5ErkJggg=="},
    };

    public static void main(String[] a) throws Exception {
        Locale trSaved = Locale.getDefault();
        Locale.setDefault(new Locale("tr", "TR"));
        try {
            eq("kind wifi upper", QrKit.WIFI, QrKit.typeOf("WIFI:T:WPA;S:Home;P:secret;;"));
            eq("kind web upper", QrKit.WEB, QrKit.typeOf("HTTPS://EXAMPLE.COM"));
            eq("kind mail upper", QrKit.MAIL, QrKit.typeOf("MAILTO:a@b.co"));
            eq("kind contact upper", QrKit.CONTACT, QrKit.typeOf("BEGIN:VCARD\nFN:A"));
            eq("kind phone upper", QrKit.PHONE, QrKit.typeOf("TEL:+15550100"));
            eq("kind text", QrKit.TEXT, QrKit.typeOf("just words"));
        } finally {
            Locale.setDefault(trSaved);
        }
        Qr.img = new Jvm();

        for (String[] v : PY) {
            String want = v[0];
            byte[] png = Base64.getDecoder().decode(v[2]);
            eq("python vector " + v[1] + " " + want.length(), want, read(png));
        }

        String[] texts = {"Hello", "https://example.com/a?b=c&d=e#f", "line one\nline two\r\nline three", "Gr\u00fc\u00dfe \u2603 \u65e5\u672c\u8a9e \ud83d\ude00", "0123456789", "  padded  ", "caf\u00e9", "a"};
        String[] levels = {"Low", "Medium", "Quartile", "High"};
        for (String t : texts) {
            for (String lv : levels) {
                byte[] png = make(t, "level", lv);
                yes("png " + lv + " " + t.length(), isPng(png));
                eq("round trip " + lv + " " + t, t, read(png));
            }
        }

        String[] sizes = {"256 px", "512 px", "1024 px"};
        int[] px = {256, 512, 1024};
        for (int i = 0; i < 3; i++) {
            BufferedImage b = img(make("Hello", "size", sizes[i]));
            eq("width " + sizes[i], px[i], b.getWidth());
            eq("height " + sizes[i], px[i], b.getHeight());
            eq("round trip " + sizes[i], "Hello", read(make("Hello", "size", sizes[i])));
        }
        BufferedImage dflt = img(make("Hello"));
        eq("default size", 512, dflt.getWidth());
        int corner = dflt.getRGB(2, 2);
        eq("quiet zone white", 0xFFFFFFFF, corner);
        boolean dark = false, light = false;
        for (int y = 0; y < dflt.getHeight(); y += 7) for (int x = 0; x < dflt.getWidth(); x += 7) {
            int c = dflt.getRGB(x, y);
            if (c == 0xFF000000) dark = true;
            else if (c == 0xFFFFFFFF) light = true;
            else { bad++; System.out.println("FAIL grey pixel " + Integer.toHexString(c)); }
        }
        yes("has dark and light", dark && light);

        eq("modules short low", 21, Qr.modules("Hello", "Low"));
        yes("higher correction is not smaller", Qr.modules("The quick brown fox jumps over the lazy dog", "High") > Qr.modules("The quick brown fox jumps over the lazy dog", "Low"));
        eq("version 40 low", 177, Qr.modules(new String(new char[7000]).replace('\0', '7'), "Low"));

        StringBuilder big = new StringBuilder();
        Random rnd = new Random(7);
        for (int i = 0; i < 2900; i++) big.append((char) ('a' + rnd.nextInt(26)));
        String bigS = big.toString();
        eq("large text round trip", bigS, read(make(bigS, "level", "Low", "size", "1024 px")));
        eq("too much low", "Too much text for a QR code. Shorten it or lower the error correction.", failure("Create", new String(new char[3100]).replace('\0', 'x').getBytes(StandardCharsets.UTF_8), "level", "Low"));
        eq("too much high", "Too much text for a QR code. Shorten it or lower the error correction.", failure("Create", bigS.getBytes(StandardCharsets.UTF_8), "level", "High"));
        eq("digits fit", 7089, read(make(new String(new char[7089]).replace('\0', '5'), "level", "Low", "size", "1024 px")).length());
        eq("empty create", "Enter the text for the QR code", failure("Create", new byte[0]));
        eq("binary create", "The input is not text", failure("Create", new byte[]{(byte) 0xFF, (byte) 0xFE, 0, 1}));

        byte[] base = make("Round trip", "size", "512 px");
        BufferedImage bi = img(base);

        BufferedImage inv = copy(bi, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < inv.getHeight(); y++) for (int x = 0; x < inv.getWidth(); x++) inv.setRGB(x, y, inv.getRGB(x, y) ^ 0x00FFFFFF);
        eq("light on dark", "Round trip", read(write(inv)));

        BufferedImage tr = copy(bi, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < tr.getHeight(); y++) for (int x = 0; x < tr.getWidth(); x++) if (tr.getRGB(x, y) == 0xFFFFFFFF) tr.setRGB(x, y, 0);
        eq("transparent background", "Round trip", read(write(tr)));

        BufferedImage gray = copy(bi, BufferedImage.TYPE_BYTE_GRAY);
        eq("grayscale png", "Round trip", read(write(gray)));

        BufferedImage rot = new BufferedImage(bi.getHeight(), bi.getWidth(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < bi.getHeight(); y++) for (int x = 0; x < bi.getWidth(); x++) rot.setRGB(bi.getHeight() - 1 - y, x, bi.getRGB(x, y));
        eq("rotated", "Round trip", read(write(rot)));

        BufferedImage small = new BufferedImage(110, 110, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = small.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(bi, 0, 0, 110, 110, null);
        g.dispose();
        eq("downscaled", "Round trip", read(write(small)));

        BufferedImage canvas = new BufferedImage(1400, 900, BufferedImage.TYPE_INT_ARGB);
        Graphics2D cg = canvas.createGraphics();
        cg.setColor(java.awt.Color.WHITE);
        cg.fillRect(0, 0, 1400, 900);
        cg.setColor(java.awt.Color.GRAY);
        cg.fillRect(40, 40, 500, 40);
        cg.fillRect(40, 120, 300, 40);
        cg.drawImage(bi, 700, 300, 300, 300, null);
        cg.dispose();
        eq("inside larger picture", "Round trip", read(write(canvas)));

        BufferedImage blank = new BufferedImage(300, 300, BufferedImage.TYPE_INT_RGB);
        Graphics2D bg = blank.createGraphics();
        bg.setColor(java.awt.Color.WHITE);
        bg.fillRect(0, 0, 300, 300);
        bg.dispose();
        eq("no code", "No QR code found in the image", failure("Read", write(blank)));
        eq("not an image", "This file is not an image the tool can read", failure("Read", "plain text".getBytes(StandardCharsets.UTF_8)));
        eq("empty read", "This file is not an image the tool can read", failure("Read", new byte[0]));
        eq("create ignores nothing else", true, isPng(make("x", "mode", "Create")));

        Engine.Def d = Engine.get("qr");
        eq("def id", "qr", d.id);
        eq("def group", "Convert", d.group);
        yes("def input", d.input);
        yes("def file", d.file);
        yes("def save", d.save);
        Engine.Param level = null, size = null;
        for (Engine.Param p : d.ps) {
            if (p.key.equals("level")) level = p;
            if (p.key.equals("size")) size = p;
        }
        yes("level exists", level != null);
        yes("size exists", size != null);
        eq("level default", "Medium", level.def);
        eq("size default", "512 px", size.def);
        yes("level visible create", Engine.visible(level, d, m("mode", "Create")));
        yes("level hidden read", !Engine.visible(level, d, m("mode", "Read")));
        yes("size hidden read", !Engine.visible(size, d, m("mode", "Read")));
        yes("step allowed", Engine.stepAllowed("qr"));
        eq("name create", "output.png", Engine.nextName("qr", m("mode", "Create"), "output"));
        eq("name create from file", "note.png", Engine.nextName("qr", m("mode", "Create"), "note.txt"));
        eq("name read", "photo.txt", Engine.nextName("qr", m("mode", "Read"), "photo.png"));
        eq("name read plain", "output.txt", Engine.nextName("qr", m("mode", "Read"), "output"));
        yes("info what", Info.what("qr").length() > 20);
        yes("info how", Info.how("qr").length() > 20);

        Res r = Res.of(base);
        yes("png is image", r.image);
        yes("png not text", !r.text);
        yes("png preview", r.preview.startsWith("PNG image"));
        yes("text is not image", !Res.of("hello".getBytes(StandardCharsets.UTF_8)).image);
        yes("binary is not image", !Res.of(new byte[]{1, 2, (byte) 0xFF, (byte) 0xFE}).image);
        yes("short png header is not image", !Res.of(new byte[]{(byte) 0x89, 'P', 'N', 'G'}).image);

        System.out.println(ok + " passed, " + bad + " failed");
        if (bad > 0) System.exit(1);
    }
}
