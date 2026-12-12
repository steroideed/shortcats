package app.shortcats;

import java.nio.charset.StandardCharsets;
import java.util.*;

public class PwTest {
    static int ok, bad;

    static void eq(String name, Object want, Object got) {
        if (Objects.equals(want, got)) ok++;
        else {
            bad++;
            System.out.println("FAIL " + name + "\n  want: " + want + "\n  got:  " + got);
        }
    }

    static void yes(String name, boolean v) { eq(name, true, v); }

    static void has(String name, String got, String part) {
        if (got != null && got.toLowerCase(Locale.ROOT).contains(part.toLowerCase(Locale.ROOT))) ok++;
        else {
            bad++;
            System.out.println("FAIL " + name + "\n  want containing: " + part + "\n  got: " + got);
        }
    }

    static Map<String, String> m(String... kv) {
        Map<String, String> r = new LinkedHashMap<String, String>();
        for (int i = 0; i < kv.length; i += 2) r.put(kv[i], kv[i + 1]);
        return r;
    }

    static String run(String in, String... kv) throws Exception {
        return new String(Engine.run("pwhash", m(kv), in.getBytes(StandardCharsets.UTF_8), null), StandardCharsets.UTF_8);
    }

    static String failure(String in, String... kv) {
        try {
            run(in, kv);
            return null;
        } catch (Engine.Fail f) {
            return f.getMessage();
        } catch (Exception e) {
            return "other " + e;
        }
    }

    static byte[] u(String s) { return s.getBytes(StandardCharsets.UTF_8); }

    static final byte[] SALT = u("0123456789abcdef");

    static final String[][] V = {
        {"argon2id", "19456", "2", "1", "password", "$argon2id$v=19$m=19456,t=2,p=1$MDEyMzQ1Njc4OWFiY2RlZg$0qsHs573+LgGInzYb7sRqlOTBmqY4X6srNEm6ybpJ20"},
        {"argon2id", "19456", "2", "1", "p\u00e4ssw\u00f6rd \u2713", "$argon2id$v=19$m=19456,t=2,p=1$MDEyMzQ1Njc4OWFiY2RlZg$QfkxvhERZc2hMiIBVgTiaVNSRCw53nlvBGiqHkVVbCw"},
        {"argon2id", "19456", "2", "1", "", "$argon2id$v=19$m=19456,t=2,p=1$MDEyMzQ1Njc4OWFiY2RlZg$p9c4ucO/R2KPDN+PkWHKJ8BFh72sWSAvoB5iH9pNqCY"},
        {"argon2id", "64", "3", "4", "password", "$argon2id$v=19$m=64,t=3,p=4$MDEyMzQ1Njc4OWFiY2RlZg$ghmdMMCdilgwDpvSUdXd8jlXblN9WwlxgnmyNWnSpuc"},
        {"argon2id", "64", "3", "4", "p\u00e4ssw\u00f6rd \u2713", "$argon2id$v=19$m=64,t=3,p=4$MDEyMzQ1Njc4OWFiY2RlZg$7XcgtBG8DRRPOPolWn3AOATlxQQD32pmsKVqh5WWI6E"},
        {"argon2id", "64", "3", "4", "", "$argon2id$v=19$m=64,t=3,p=4$MDEyMzQ1Njc4OWFiY2RlZg$YiNUL6Cql0LLiAgdMuJV012+bY2Vo7sHhMvapRkl3Ms"},
        {"argon2id", "8", "1", "1", "password", "$argon2id$v=19$m=8,t=1,p=1$MDEyMzQ1Njc4OWFiY2RlZg$dxM42BlXPGcRaznheIro4EsOsM+d+7/i5tdGzz5GT8c"},
        {"argon2id", "8", "1", "1", "p\u00e4ssw\u00f6rd \u2713", "$argon2id$v=19$m=8,t=1,p=1$MDEyMzQ1Njc4OWFiY2RlZg$e+mKaQtjVETYKSG1hItq5Q5O27uuSeIcR7/DNUUhGO8"},
        {"argon2id", "8", "1", "1", "", "$argon2id$v=19$m=8,t=1,p=1$MDEyMzQ1Njc4OWFiY2RlZg$1EDrpniG35PWQ9y4ppsCr2jBbShM1vaGWVU+JFv578A"},
        {"argon2i", "19456", "2", "1", "password", "$argon2i$v=19$m=19456,t=2,p=1$MDEyMzQ1Njc4OWFiY2RlZg$uOCBTyHvYcm1h5pfrT7axFhmwgGyiexbyIbwinhlSB0"},
        {"argon2i", "19456", "2", "1", "p\u00e4ssw\u00f6rd \u2713", "$argon2i$v=19$m=19456,t=2,p=1$MDEyMzQ1Njc4OWFiY2RlZg$mYXOU+1vekHOsa0RVkxxGoErLwjjRfAGsP8tmazGEc8"},
        {"argon2i", "19456", "2", "1", "", "$argon2i$v=19$m=19456,t=2,p=1$MDEyMzQ1Njc4OWFiY2RlZg$usVtO17XmCGat13h3qSQzg4I0k2yRP1WnR9jjwvEEuQ"},
        {"argon2i", "64", "3", "4", "password", "$argon2i$v=19$m=64,t=3,p=4$MDEyMzQ1Njc4OWFiY2RlZg$GmQrtXCFrPzhnEa4XW1RpitvMaE+MZFtwswAK1Q0FAc"},
        {"argon2i", "64", "3", "4", "p\u00e4ssw\u00f6rd \u2713", "$argon2i$v=19$m=64,t=3,p=4$MDEyMzQ1Njc4OWFiY2RlZg$JmDynVUGfPPkdCWNl0juSA5VsCDcYwG4/TDCXGq+2Gk"},
        {"argon2i", "64", "3", "4", "", "$argon2i$v=19$m=64,t=3,p=4$MDEyMzQ1Njc4OWFiY2RlZg$Eq/4H0wZoAMfg1No2A0URsdNl0U3JFea9pv6mDRWPYw"},
        {"argon2i", "8", "1", "1", "password", "$argon2i$v=19$m=8,t=1,p=1$MDEyMzQ1Njc4OWFiY2RlZg$nBH89TshuyX1KVtsGfgNfqw+eat5SHnGJOA/HgyTtHw"},
        {"argon2i", "8", "1", "1", "p\u00e4ssw\u00f6rd \u2713", "$argon2i$v=19$m=8,t=1,p=1$MDEyMzQ1Njc4OWFiY2RlZg$3TZZLoPd2p6W0rmwBwr9Xfru/8M8kTKB8eQQaQ2d3/k"},
        {"argon2i", "8", "1", "1", "", "$argon2i$v=19$m=8,t=1,p=1$MDEyMzQ1Njc4OWFiY2RlZg$64vizKr2dWfmXBGBEy1IXrZYfWCXyyB9xPd4AzAW0Zw"},
        {"argon2d", "19456", "2", "1", "password", "$argon2d$v=19$m=19456,t=2,p=1$MDEyMzQ1Njc4OWFiY2RlZg$Sh5WFftcpxlEMEqGQmXiZr9r2KAVFHtqlFqnbXGGzVM"},
        {"argon2d", "19456", "2", "1", "p\u00e4ssw\u00f6rd \u2713", "$argon2d$v=19$m=19456,t=2,p=1$MDEyMzQ1Njc4OWFiY2RlZg$yAN9cbuLDiMB8TmG81oJS+aF9TWHthr0fa3dXk/1VfA"},
        {"argon2d", "19456", "2", "1", "", "$argon2d$v=19$m=19456,t=2,p=1$MDEyMzQ1Njc4OWFiY2RlZg$9jjznOel6oVJf8tYojdpRPIv7LjZPgQnmd4AUqsnczo"},
        {"argon2d", "64", "3", "4", "password", "$argon2d$v=19$m=64,t=3,p=4$MDEyMzQ1Njc4OWFiY2RlZg$WOW3mC8HWxoc4hQ067uZrQi372Q0q0KhS3f03K3Qs8c"},
        {"argon2d", "64", "3", "4", "p\u00e4ssw\u00f6rd \u2713", "$argon2d$v=19$m=64,t=3,p=4$MDEyMzQ1Njc4OWFiY2RlZg$XZJnA6WcdOYGoipH+eTaqjhlJRRf+fU9lK1FOeAunB8"},
        {"argon2d", "64", "3", "4", "", "$argon2d$v=19$m=64,t=3,p=4$MDEyMzQ1Njc4OWFiY2RlZg$Ktr9ldsA3/D9cVtZ/X45+sHin0/FEwthAM/IH0XQG3I"},
        {"argon2d", "8", "1", "1", "password", "$argon2d$v=19$m=8,t=1,p=1$MDEyMzQ1Njc4OWFiY2RlZg$omVPZRp9+YSfkVMQBIGCaprRAaEYwuXjWtiM5kpbQNw"},
        {"argon2d", "8", "1", "1", "p\u00e4ssw\u00f6rd \u2713", "$argon2d$v=19$m=8,t=1,p=1$MDEyMzQ1Njc4OWFiY2RlZg$ttfe+Rr1JbzCATWBe6LN8UZbIrkWlxuXOi20gov1v/M"},
        {"argon2d", "8", "1", "1", "", "$argon2d$v=19$m=8,t=1,p=1$MDEyMzQ1Njc4OWFiY2RlZg$plCRHRhuvU1HU3pQN4bZF/bJ6yVWLFPAa7h1kvh78i8"},
        {"scrypt", "4", "1", "1", "password", "$scrypt$ln=4,r=1,p=1$MDEyMzQ1Njc4OWFiY2RlZg$24hfA9x0XpAu6wWy2mXKDszV7VvD5xYKXqfzXiF8kp8"},
        {"scrypt", "4", "1", "1", "p\u00e4ssw\u00f6rd \u2713", "$scrypt$ln=4,r=1,p=1$MDEyMzQ1Njc4OWFiY2RlZg$zvC3jR5U1q06NdSvyFhltpYL9w0jd4aY+Kx4Gm8jJ9A"},
        {"scrypt", "4", "1", "1", "", "$scrypt$ln=4,r=1,p=1$MDEyMzQ1Njc4OWFiY2RlZg$c2b89rGQOesxZQQ3bl02jMgnSJ5qe7FJaOAbLCegREE"},
        {"scrypt", "8", "4", "2", "password", "$scrypt$ln=8,r=4,p=2$MDEyMzQ1Njc4OWFiY2RlZg$6WsO8ikBBFmU8Z4qduhVk9U8YLO5zGhnJ3z2q4ut8LA"},
        {"scrypt", "8", "4", "2", "p\u00e4ssw\u00f6rd \u2713", "$scrypt$ln=8,r=4,p=2$MDEyMzQ1Njc4OWFiY2RlZg$qO0Aopd5SoFVv2JWxAUD2j+CutazcXraA/4sKzWLm7w"},
        {"scrypt", "8", "4", "2", "", "$scrypt$ln=8,r=4,p=2$MDEyMzQ1Njc4OWFiY2RlZg$I3jL0W44radQ4cjYa9C6YnNMdPX4FGEpWhDoROrivLY"},
        {"scrypt", "10", "8", "1", "password", "$scrypt$ln=10,r=8,p=1$MDEyMzQ1Njc4OWFiY2RlZg$ZEBCzLptWM7dhpNJDU2HbQ945ovKHmVEozHkePPbSqw"},
        {"scrypt", "10", "8", "1", "p\u00e4ssw\u00f6rd \u2713", "$scrypt$ln=10,r=8,p=1$MDEyMzQ1Njc4OWFiY2RlZg$yw5pDp2ba077VU/gUueEDlZlr7UOluuhrKnIdfPJYaw"},
        {"scrypt", "10", "8", "1", "", "$scrypt$ln=10,r=8,p=1$MDEyMzQ1Njc4OWFiY2RlZg$a+DZqzJtLcpaYBlmYYFYTY0rT7em/lQafyTt9V/rHuU"},
        {"scrypt", "15", "8", "1", "password", "$scrypt$ln=15,r=8,p=1$MDEyMzQ1Njc4OWFiY2RlZg$hSSwjGIPQg9bhYcWKqx9ueA62Rppwjf7lqfdOl9VEg0"},
        {"scrypt", "15", "8", "1", "p\u00e4ssw\u00f6rd \u2713", "$scrypt$ln=15,r=8,p=1$MDEyMzQ1Njc4OWFiY2RlZg$pb4ZliXftUC1bmbaf074QVYY6qzQGlsu8TqUJgxaoQg"},
        {"scrypt", "15", "8", "1", "", "$scrypt$ln=15,r=8,p=1$MDEyMzQ1Njc4OWFiY2RlZg$1PL6K5UnbGVw9COpSsT+Z1GzshMt4SBLQ5FqP0fh3QQ"},
        {"bcrypt", "4", "", "", "password", "$2b$04$KBCwKxOzLha2MUDgW0PjXehyC7kcbJmICs4eWpZZOlh/QJzfSPPHe"},
        {"bcrypt", "4", "", "", "p\u00e4ssw\u00f6rd \u2713", "$2b$04$KBCwKxOzLha2MUDgW0PjXeeCiuu62GxDbPhCoVujcMvMqOAW3R.4."},
        {"bcrypt", "4", "", "", "", "$2b$04$KBCwKxOzLha2MUDgW0PjXeg/oaNzVlQFb3jg.67P.r1snBL8ZffHa"},
        {"bcrypt", "4", "", "", "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa", "$2b$04$KBCwKxOzLha2MUDgW0PjXeGsVs.sqS00XPrwbGRaMzHFG3UAzw0Ci"},
        {"bcrypt", "5", "", "", "password", "$2b$05$KBCwKxOzLha2MUDgW0PjXe/f7LpTW2UTNeJsFFK5sp4T0lXZccuGq"},
        {"bcrypt", "5", "", "", "p\u00e4ssw\u00f6rd \u2713", "$2b$05$KBCwKxOzLha2MUDgW0PjXe0G3EzrPciDa760JqaJZoD6glZDBjh9S"},
        {"bcrypt", "5", "", "", "", "$2b$05$KBCwKxOzLha2MUDgW0PjXe5A819FM2u.ZNmtjRaeljSIQmQ.kt98C"},
        {"bcrypt", "5", "", "", "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa", "$2b$05$KBCwKxOzLha2MUDgW0PjXeQDKNblh38dGwk1LMFCyk5BGtKq90RI."},
        {"bcrypt", "10", "", "", "password", "$2b$10$KBCwKxOzLha2MUDgW0PjXeXRXXrqgKlfCAdDBrwFcbhmFeQL8lq2m"},
        {"bcrypt", "10", "", "", "p\u00e4ssw\u00f6rd \u2713", "$2b$10$KBCwKxOzLha2MUDgW0PjXejrnjQoIZn8NaoK9c.umPUJb8pElo76."},
        {"bcrypt", "10", "", "", "", "$2b$10$KBCwKxOzLha2MUDgW0PjXeeXzqWIw/j1eHAyBFc6QuquCh0QX7iRy"},
        {"bcrypt", "10", "", "", "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa", "$2b$10$KBCwKxOzLha2MUDgW0PjXe066MHUBjmn9gpfysUfTUQErL.haMUVK"}
    };

    static int argonType(String name) {
        return name.equals("argon2d") ? 0 : name.equals("argon2i") ? 1 : 2;
    }

    static String algoName(String kind) {
        switch (kind) {
            case "argon2id": return "Argon2id";
            case "argon2i": return "Argon2i";
            case "argon2d": return "Argon2d";
            case "scrypt": return "scrypt";
            default: return "bcrypt";
        }
    }

    static String wrong(String pw) {
        return pw.isEmpty() ? "x" : "Z" + pw.substring(1);
    }

    static boolean shown(Engine.Def d, String key, String... kv) {
        for (Engine.Param p : d.ps) if (p.key.equals(key)) return Engine.visible(p, d, m(kv));
        throw new IllegalStateException("no param " + key);
    }

    public static void main(String[] a) throws Exception {
        for (String[] v : V) {
            String kind = v[0], pw = v[4], enc = v[5];
            String tag = kind + " " + v[1] + "," + v[2] + "," + v[3] + " [" + pw.length() + "]";
            String made;
            if (kind.startsWith("argon2")) made = Extra.argon2(argonType(kind), u(pw), SALT, Integer.parseInt(v[1]), Integer.parseInt(v[2]), Integer.parseInt(v[3]));
            else if (kind.equals("scrypt")) made = Extra.scrypt(u(pw), SALT, Integer.parseInt(v[1]), Integer.parseInt(v[2]), Integer.parseInt(v[3]));
            else made = Extra.bcrypt(u(pw), SALT, Integer.parseInt(v[1]));
            eq("make " + tag, enc, made);
            eq("verify ok " + tag, "Password matches", run(pw, "action", "Verify", "hash", enc));
            eq("verify wrong " + tag, "Password does not match", run(wrong(pw), "action", "Verify", "hash", enc));
        }

        eq("verify trims", "Password matches", run("password", "action", "Verify", "hash", "  \n" + V[0][5] + "\n "));
        String legacy = "$2a$05$sP02hHO1ZJ0ZBIXbKxBPy.Op0acUIdzRgfvGoPF5D8fE3hEvG6Vo.";
        eq("verify 2a", "Password matches", run("password", "action", "Verify", "hash", legacy));
        eq("verify 2y", "Password matches", run("password", "action", "Verify", "hash", "$2y" + legacy.substring(3)));
        eq("verify 2b", "Password matches", run("password", "action", "Verify", "hash", "$2b" + legacy.substring(3)));
        eq("verify 2a wrong", "Password does not match", run("passwore", "action", "Verify", "hash", legacy));
        String v10 = "$argon2id$v=16$m=64,t=2,p=1$MDEyMzQ1Njc4OWFiY2RlZg$bBLULW3eWClrzfzJriLr8citkveewdKFm0ClYHyhtOQ";
        eq("verify argon2 v16", "Password matches", run("password", "action", "Verify", "hash", v10));
        eq("verify argon2 v16 wrong", "Password does not match", run("passworc", "action", "Verify", "hash", v10));
        String nov = "$argon2id$m=64,t=2,p=1$MDEyMzQ1Njc4OWFiY2RlZg$bBLULW3eWClrzfzJriLr8citkveewdKFm0ClYHyhtOQ";
        eq("verify argon2 without version is v16", "Password matches", run("password", "action", "Verify", "hash", nov));

        String h = run("password");
        yes("default format", h.matches("\\$argon2id\\$v=19\\$m=19456,t=2,p=1\\$[A-Za-z0-9+/]{22}\\$[A-Za-z0-9+/]{43}"));
        eq("default verifies", "Password matches", run("password", "action", "Verify", "hash", h));
        eq("default wrong", "Password does not match", run("passwork", "action", "Verify", "hash", h));
        yes("salt differs", !h.equals(run("password")));
        eq("explicit hash action", true, run("x", "action", "Hash").startsWith("$argon2id$"));

        String[][] small = {
            {"Argon2id", "$argon2id$v=19$m=8,t=1,p=1$", "mem", "8", "passes", "1", "lanes", "1"},
            {"Argon2i", "$argon2i$v=19$m=64,t=2,p=2$", "mem", "64", "passes", "2", "lanes", "2"},
            {"Argon2d", "$argon2d$v=19$m=32,t=1,p=4$", "mem", "32", "passes", "1", "lanes", "4"},
            {"bcrypt", "$2b$05$", "cost", "5"},
            {"scrypt", "$scrypt$ln=4,r=2,p=3$", "ln", "4", "blk", "2", "par", "3"}};
        for (String[] s : small) {
            String[] kv = new String[s.length];
            kv[0] = "algo";
            kv[1] = s[0];
            System.arraycopy(s, 2, kv, 2, s.length - 2);
            String o = run("héllo ✓", kv);
            yes("prefix " + s[0], o.startsWith(s[1]));
            String[] vk = {"action", "Verify", "hash", o};
            eq("round trip " + s[0], "Password matches", run("héllo ✓", vk));
            eq("round trip wrong " + s[0], "Password does not match", run("hello ✓", vk));
        }
        yes("bcrypt shape", run("p", "algo", "bcrypt", "cost", "4").matches("\\$2b\\$04\\$[./A-Za-z0-9]{53}"));
        yes("scrypt shape", run("p", "algo", "scrypt", "ln", "4", "blk", "1", "par", "1").matches("\\$scrypt\\$ln=4,r=1,p=1\\$[A-Za-z0-9+/]{22}\\$[A-Za-z0-9+/]{43}"));
        yes("bcrypt default cost 12", run("p", "algo", "bcrypt").startsWith("$2b$12$"));
        yes("empty password argon2", run("", "algo", "Argon2id", "mem", "8", "passes", "1").startsWith("$argon2id$"));
        yes("empty password bcrypt", run("", "algo", "bcrypt", "cost", "4").startsWith("$2b$04$"));
        yes("bcrypt 72 bytes", run(new String(new char[72]).replace('\0', 'a'), "algo", "bcrypt", "cost", "4").startsWith("$2b$04$"));

        has("mem low", failure("p", "mem", "7"), "memory");
        has("mem high", failure("p", "mem", "262145"), "memory");
        has("mem text", failure("p", "mem", "x"), "memory");
        has("mem vs lanes", failure("p", "mem", "16", "lanes", "3"), "memory");
        has("passes zero", failure("p", "mem", "8", "passes", "0"), "passes");
        has("passes high", failure("p", "mem", "8", "passes", "11"), "passes");
        has("passes text", failure("p", "mem", "8", "passes", "x"), "passes");
        has("lanes zero", failure("p", "mem", "8", "lanes", "0"), "parallelism");
        has("lanes high", failure("p", "mem", "8", "lanes", "65"), "parallelism");
        has("cost low", failure("p", "algo", "bcrypt", "cost", "3"), "cost");
        has("cost high", failure("p", "algo", "bcrypt", "cost", "17"), "cost");
        has("cost text", failure("p", "algo", "bcrypt", "cost", "x"), "cost");
        has("bcrypt long", failure(new String(new char[73]).replace('\0', 'a'), "algo", "bcrypt", "cost", "4"), "72");
        has("bcrypt long bytes", failure(new String(new char[37]).replace('\0', '\u00e9'), "algo", "bcrypt", "cost", "4"), "72");
        has("bcrypt zero byte", failure("a\u0000b", "algo", "bcrypt", "cost", "4"), "zero byte");
        has("scrypt ln low", failure("p", "algo", "scrypt", "ln", "0"), "cost");
        has("scrypt ln high", failure("p", "algo", "scrypt", "ln", "21"), "cost");
        has("scrypt ln text", failure("p", "algo", "scrypt", "ln", "x"), "cost");
        has("scrypt r zero", failure("p", "algo", "scrypt", "ln", "4", "blk", "0"), "block size");
        has("scrypt r high", failure("p", "algo", "scrypt", "ln", "4", "blk", "33"), "block size");
        has("scrypt p zero", failure("p", "algo", "scrypt", "ln", "4", "par", "0"), "parallelism");
        has("scrypt p high", failure("p", "algo", "scrypt", "ln", "4", "par", "17"), "parallelism");
        has("scrypt r1 big N", failure("p", "algo", "scrypt", "ln", "16", "blk", "1"), "cost");
        has("scrypt memory", failure("p", "algo", "scrypt", "ln", "20", "blk", "8"), "memory");

        has("verify empty", failure("p", "action", "Verify", "hash", ""), "hash");
        has("verify blank", failure("p", "action", "Verify", "hash", "  \n"), "hash");
        has("verify garbage", failure("p", "action", "Verify", "hash", "hello"), "supported");
        has("verify argon2 extra field", failure("password", "action", "Verify", "hash", "$argon2id$v=19$m=64,t=1,p=1,keyid=AA$MDEyMzQ1Njc4OWFiY2RlZg$bBLULW3eWClrzfzJriLr8citkveewdKFm0ClYHyhtOQ"), "supported");
        has("verify argon2 no hash", failure("password", "action", "Verify", "hash", "$argon2id$v=19$m=64,t=1,p=1$MDEyMzQ1Njc4OWFiY2RlZg$"), "supported");
        has("verify argon2 bad version", failure("password", "action", "Verify", "hash", "$argon2id$v=18$m=64,t=1,p=1$MDEyMzQ1Njc4OWFiY2RlZg$bBLULW3eWClrzfzJriLr8citkveewdKFm0ClYHyhtOQ"), "supported");
        has("verify argon2 bad b64", failure("password", "action", "Verify", "hash", "$argon2id$v=19$m=64,t=1,p=1$!!!$bBLULW3eWClrzfzJriLr8citkveewdKFm0ClYHyhtOQ"), "supported");
        has("verify argon2 short salt", failure("password", "action", "Verify", "hash", "$argon2id$v=19$m=64,t=1,p=1$MDEyMzQ$bBLULW3eWClrzfzJriLr8citkveewdKFm0ClYHyhtOQ"), "supported");
        has("verify argon2 huge memory", failure("password", "action", "Verify", "hash", "$argon2id$v=19$m=4194304,t=1,p=1$MDEyMzQ1Njc4OWFiY2RlZg$bBLULW3eWClrzfzJriLr8citkveewdKFm0ClYHyhtOQ"), "memory");
        has("verify argon2 many passes", failure("password", "action", "Verify", "hash", "$argon2id$v=19$m=64,t=11,p=1$MDEyMzQ1Njc4OWFiY2RlZg$bBLULW3eWClrzfzJriLr8citkveewdKFm0ClYHyhtOQ"), "passes");
        has("verify scrypt huge", failure("password", "action", "Verify", "hash", "$scrypt$ln=22,r=8,p=1$MDEyMzQ1Njc4OWFiY2RlZg$ZEBCzLptWM7dhpNJDU2HbQ945ovKHmVEozHkePPbSqw"), "cost");
        has("verify scrypt bad", failure("password", "action", "Verify", "hash", "$scrypt$ln=x,r=8,p=1$MDEyMzQ1Njc4OWFiY2RlZg$ZEBCzLptWM7dhpNJDU2HbQ945ovKHmVEozHkePPbSqw"), "supported");
        has("verify bcrypt cost 31", failure("password", "action", "Verify", "hash", "$2b$31$sP02hHO1ZJ0ZBIXbKxBPy.Op0acUIdzRgfvGoPF5D8fE3hEvG6Vo."), "cost");
        has("verify bcrypt truncated", failure("password", "action", "Verify", "hash", "$2b$05$sP02hHO1ZJ0ZBIXbKxBPy.Op0acUIdzRgfvGoPF5D8fE3hEvG6V"), "supported");
        has("verify bcrypt long pw", failure(new String(new char[73]).replace('\0', 'a'), "action", "Verify", "hash", legacy), "72");

        Engine.Def d = Engine.get("pwhash");
        yes("step allowed", Engine.stepAllowed("pwhash"));
        eq("group", "Convert", d.group);
        eq("no file", false, d.file);
        eq("summary default", "Hash \u00b7 Argon2id", Engine.summary(d, m()));
        eq("summary bcrypt", "Hash \u00b7 bcrypt \u00b7 Cost 12", Engine.summary(d, m("algo", "bcrypt", "cost", "12")));
        eq("summary verify", "Verify", Engine.summary(d, m("action", "Verify")));
        for (String al : new String[]{"Argon2id", "Argon2i", "Argon2d"}) {
            for (String k : new String[]{"mem", "passes", "lanes"}) {
                yes("show " + k + " " + al, shown(d, k, "algo", al));
                yes("hide " + k + " verify " + al, !shown(d, k, "algo", al, "action", "Verify"));
            }
        }
        for (String k : new String[]{"mem", "passes", "lanes", "cost", "ln", "blk", "par"}) {
            String own = k.equals("cost") ? "bcrypt" : k.equals("ln") || k.equals("blk") || k.equals("par") ? "scrypt" : "Argon2id";
            for (String other : new String[]{"Argon2id", "Argon2i", "Argon2d", "bcrypt", "scrypt"}) {
                boolean want = other.startsWith("Argon2") ? own.equals("Argon2id") : other.equals(own);
                eq("show " + k + " for " + other, want, shown(d, k, "algo", other));
            }
        }
        yes("algo shown on hash", shown(d, "algo"));
        yes("algo hidden on verify", !shown(d, "algo", "action", "Verify"));
        yes("hash field hidden on hash", !shown(d, "hash"));
        yes("hash field shown on verify", shown(d, "hash", "action", "Verify"));
        yes("defaults visible on hash", shown(d, "mem"));

        System.out.println(ok + " passed, " + bad + " failed");
    }
}
