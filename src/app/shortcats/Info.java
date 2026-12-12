package app.shortcats;

final class Info {
    static final String[][] CREDITS = {
        {"Bouncy Castle", "MIT License", "https://github.com/bcgit/bc-java"},
        {"ZXing", "Apache License 2.0", "https://github.com/zxing/zxing"}};

    static final String[][] T = {
        {"enc", "Converts text or a file to and from Base64 (with optional line breaks), Base64 URL, Base32, Base58, Hex, URL percent-encoding and HTML entities. Padding can follow the format, always be added or never be added.",
            "Base64, Base32, Base58 and Hex are implemented in the Codec class and checked against known test vectors. URL encoding uses java.net.URLEncoder and URLDecoder as UTF-8. Automatic padding keeps the = signs for Base64 and Base32 and leaves them out for Base64 URL. Decoding accepts text with or without them. Everything runs on this device."},
        {"hash", "Computes a checksum or digest of text or a file. Add a key to sign instead of hash (HMAC, BLAKE2, BLAKE3 or KMAC). Output can be lowercase hex, uppercase hex or Base64. SHAKE, cSHAKE, KMAC and BLAKE3 let you pick the output length.",
            "MD2, MD5, SHA-1 and SHA-2 use java.security.MessageDigest and javax.crypto.Mac. MD4, SHA-512/224, SHA-512/256, SHA-3, Keccak, SHAKE, cSHAKE, KMAC, RIPEMD, BLAKE2 and BLAKE3 come from the Bouncy Castle library, and HMAC for them uses its HMac class. The key text is read as UTF-8. BLAKE3 needs a 32-byte key, BLAKE2b up to 64 bytes and BLAKE2s up to 32. CRC-32 and Adler-32 use java.util.zip. CRC-16 and SHA-256d (SHA-256 applied twice) are computed in the Codec class. A file of up to 32 MB is read into memory and hashed in 1 MiB steps while a progress bar shows."},
        {"pwhash", "Hashes a password for storing, or checks a password against a stored hash. Argon2id, Argon2i, Argon2d, bcrypt and scrypt are supported. The result is a single text line that holds the settings, the random salt and the hash, so it can be checked later with this tool or others.",
            "Argon2, bcrypt and scrypt come from the Bouncy Castle library. Argon2 hashes are written in the standard PHC format with a 16-byte random salt and a 32-byte hash, version 1.3 (defaults: 19,456 KiB, 2 passes, parallelism 1). bcrypt writes a $2b$ hash from a 16-byte random salt (default cost 12, limit 72 bytes of password). scrypt writes a $scrypt$ln=,r=,p= hash with a 16-byte salt and a 32-byte hash (defaults: 2^15, r 8, p 1). Verify reads the settings from the hash itself and accepts Argon2 versions 1.0 and 1.3, and bcrypt $2a$, $2b$ and $2y$. To protect the device the tool refuses more than 256 MiB of memory, more than 10 Argon2 passes, bcrypt cost above 16 and scrypt cost above 2^20. Each run uses a new salt, so hashing the same password twice gives different results."},
        {"qr", "Turns text into a QR code image you can save, or reads the text out of an image that contains a QR code. Choose how much damage the code can survive and how large the picture is.",
            "The code is built and read with the ZXing library. Create writes a black and white PNG with the standard four-module quiet zone; plain ASCII text is stored as it is and anything else as UTF-8 with the matching character-set marker. Error correction is Low (7%), Medium (15%), Quartile (25%) or High (30%): higher levels survive more damage but fit less text, and a text that does not fit is reported. Read opens a PNG, JPEG or other picture with the Android image decoder, shrinks very large pictures, puts transparent areas on white, and tries the picture as it is and with light and dark swapped. It finds codes at any rotation. Nothing is sent anywhere and the image is not stored."},
        {"zip", "Compresses or decompresses text or a file with GZIP or DEFLATE.",
            "Uses java.util.zip. Text results are shown as Base64 so they can be copied. Decompression stops with an error if the result would exceed 128 MB."},
        {"aes", "Encrypts or decrypts text or a file with a password.",
            "AES in GCM mode from javax.crypto, 256-bit by default. The key comes from your password with PBKDF2-HMAC-SHA256, 100,000 rounds by default and a random 16-byte salt. More rounds make guessing the password slower; they can be set from 1 to 10,000,000 under More options. A random 12-byte IV is used each time. The output is salt, IV, ciphertext and the authentication tag. A wrong password or changed data is detected and reported. The key size can be 128, 192 or 256 bits; the same size and the same number of rounds must be chosen to decrypt, because the file records neither."},
        {"kdf", "Turns a password and an optional salt into a 256-bit key shown as hex.",
            "PBKDF2 with HMAC-SHA256 from the Bouncy Castle library. Rounds can be set from 1 to 10,000,000. Compare with a known value from another tool to confirm the settings match."},
        {"json", "Formats JSON with the indent you choose, or minifies it. Invalid JSON is reported with the position of the problem.",
            "A strict JSON parser in the Codec class reads the text and writes it back. Key order and number text are kept exactly as typed."},
        {"jsoncmp", "Compares two JSON documents and lists every difference by path. Key order and spacing do not matter, and 1 equals 1.0.",
            "Both texts are checked by the strict parser in Codec first, then read with the org.json classes built into Android. Objects are compared key by key in sorted order and arrays position by position. At most 200 differences are listed."},
        {"ecdsa", "Signs a message or file with an EC private key, or checks a signature with the public key. Hash can be SHA-256, SHA-384 or SHA-512.",
            "Uses java.security.Signature with SHA256withECDSA, SHA384withECDSA or SHA512withECDSA. Keys are PEM text: PKCS#8 for private and X.509 for public, as made by the Generate tool or by openssl genpkey. Keys that start with BEGIN EC PRIVATE KEY are not accepted. The signature is DER encoded and shown as Base64. Keys are used only for this one calculation, are never saved and this tool cannot be added to a shortcut."},
        {"jwt", "Shows the header and payload of a JSON Web Token.",
            "Splits the token at the dots, decodes each part from Base64 URL and formats it as JSON. The signature is shown but not verified, so do not use this to decide whether a token can be trusted."},
        {"case", "Rewrites a phrase as camelCase, PascalCase, snake_case, kebab-case, CONSTANT_CASE, lower case or UPPER CASE.",
            "Splits the text into words at spaces, punctuation, underscores, dashes and lowercase-to-uppercase changes, then joins them in the chosen style. For the styles that use a separator you can replace it with a space, underscore, dash, dot or nothing."},
        {"gen", "Creates random UUIDs, passwords, tokens or EC key pairs. Passwords let you choose which character types to include and whether to avoid look-alike characters.",
            "Random values come from java.security.SecureRandom and UUIDs from java.util.UUID, version 4. A password with several character types always contains at least one of each, and the order is shuffled. EC key pairs come from java.security.KeyPairGenerator on curve P-256, P-384 or P-521 and are written as PEM. Nothing is stored or sent anywhere."},
        {"time", "Converts a Unix time or a date to Unix seconds, Unix milliseconds, UTC and local time. Leave the input empty for the current time. Add a time zone to see the time there too.",
            "Numbers of 13 or more digits are read as milliseconds, shorter ones as seconds. Dates must be ISO 8601 style and are read as UTC; a date with no Z at the end is read in the time zone you set. Zones are Java names such as Europe/Paris or offsets such as +05:30. Formatting uses java.text.SimpleDateFormat."},
        {"replace", "Finds text and replaces it. Matching can be exact, ignore case or a regular expression.",
            "Uses String.replace for exact matching and java.util.regex for the other modes. An invalid pattern is reported instead of crashing."},
        {"lines", "Sorts, removes duplicates, removes empty lines, trims, reverses or numbers the lines of a text.",
            "Splits at line breaks, applies the chosen action and joins the lines again. Remove empty lines also removes lines that hold only spaces. Duplicates keep their first position, and Unique can match case or ignore it."},
        {"wrap", "Adds text before and after the input.",
            "Plain concatenation of the Before field, your input and the After field."},
        {"count", "Counts characters, words, lines or bytes.",
            "Characters are counted as Unicode code points, so emoji count once. Bytes are the UTF-8 size, or the file size when you pick a file. Ignore whitespace leaves out spaces, tabs, line breaks and non-breaking spaces when counting characters."},
        {"extract", "Lists the links, email addresses, numbers or hashtags found in a text, without repeats.",
            "Uses java.util.regex patterns. Trailing punctuation is removed from links. The first occurrence of each match keeps its place."}};

    static String[] row(String id) {
        for (String[] r : T) if (r[0].equals(id)) return r;
        return null;
    }

    static String what(String id) {
        String[] r = row(id);
        return r == null ? "" : r[1];
    }

    static String how(String id) {
        String[] r = row(id);
        return r == null ? "" : r[2];
    }
}
