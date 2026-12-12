package app.shortcats;

import java.nio.charset.StandardCharsets;
import java.util.*;

public class HashTest {
    static int ok, bad;

    static void eq(String name, Object want, Object got) {
        if (Objects.equals(want, got)) ok++;
        else {
            bad++;
            System.out.println("FAIL " + name + "\n  want: " + want + "\n  got:  " + got);
        }
    }

    static Map<String, String> m(String... kv) {
        Map<String, String> r = new LinkedHashMap<String, String>();
        for (int i = 0; i < kv.length; i += 2) r.put(kv[i], kv[i + 1]);
        return r;
    }

    static String run(String in, String... kv) throws Exception {
        return new String(Engine.run("hash", m(kv), in.getBytes(StandardCharsets.UTF_8), null), StandardCharsets.UTF_8);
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

    static final String[][] V = {
        {"MD4", "", "", "31d6cfe0d16ae931b73c59d7e0c089c0"},
        {"RIPEMD-160", "", "", "9c1185a5c5e9fc54612808977ee8f548b2258d31"},
        {"SHA-512/224", "", "", "6ed0dd02806fa89e25de060c19d3ac86cabb87d6a0ddd05c333b84f4"},
        {"SHA-512/256", "", "", "c672b8d1ef56ed28ab87c3622c5114069bdd3ad7b8f9737498d0c01ecef0967a"},
        {"BLAKE2b-160", "", "", "3345524abf6bbe1809449224b5972c41790b6cf2"},
        {"BLAKE2b-160", "", "0123456789abcdef0123456789abcdef", "d00273b4a1d3b7c115fde6928a27ce5d20af96d9"},
        {"BLAKE2b-256", "", "", "0e5751c026e543b2e8ab2eb06099daa1d1e5df47778f7787faab45cdf12fe3a8"},
        {"BLAKE2b-256", "", "0123456789abcdef0123456789abcdef", "b8b9e6dff6f384e24d1632ee274b08bf495a162eca725aeb361eac78ed56633a"},
        {"BLAKE2b-384", "", "", "b32811423377f52d7862286ee1a72ee540524380fda1724a6f25d7978c6fd3244a6caf0498812673c5e05ef583825100"},
        {"BLAKE2b-384", "", "0123456789abcdef0123456789abcdef", "8932efb9528ca37f87057fb0b4b2aaa356040fbd987d8811896d45d9ad54d34f8184e6a53f82bf5d1dc1d507f026099d"},
        {"BLAKE2b-512", "", "", "786a02f742015903c6c6fd852552d272912f4740e15847618a86e217f71f5419d25e1031afee585313896444934eb04b903a685b1448b755d56f701afe9be2ce"},
        {"BLAKE2b-512", "", "0123456789abcdef0123456789abcdef", "ba2ba8a583c890cc70cea7cf19ebafb5c4a28081c74e2c6a8b91809b396b372c1014aaee18fb0f1de06bb4e8db74c2b5e5766af30adfc6c0d1eb9b73a4a65e56"},
        {"BLAKE2s-128", "", "", "64550d6ffe2c0a01a14aba1eade0200c"},
        {"BLAKE2s-128", "", "0123456789abcdef0123456789abcdef", "f505f09e1a2ab5094848e08adce45787"},
        {"BLAKE2s-160", "", "", "354c9c33f735962418bdacb9479873429c34916f"},
        {"BLAKE2s-160", "", "0123456789abcdef0123456789abcdef", "7ca87387e3d23b0544457962872ef327a02d5a01"},
        {"BLAKE2s-224", "", "", "1fa1291e65248b37b3433475b2a0dd63d54a11ecc4e3e034e7bc1ef4"},
        {"BLAKE2s-224", "", "0123456789abcdef0123456789abcdef", "3719bd7150e23d18579a78fb8d13e22a54a60a4be8da38307263b7f1"},
        {"BLAKE2s-256", "", "", "69217a3079908094e11121d042354a7c1f55b6482ca1a51e1b250dfd1ed0eef9"},
        {"BLAKE2s-256", "", "0123456789abcdef0123456789abcdef", "01519948bff3e7a0f3fff7b6521253afb52ce5b488078767021c0e2e8ffeb38e"},
        {"BLAKE3", "", "", "af1349b9f5f9a1a6a0404dea36dcc9499bcb25c9adc112b7cc9a93cae41f3262"},
        {"BLAKE3", "", "0123456789abcdef0123456789abcdef", "81591338b3d8b9dc4ff3b228cdd28b23df07fcecb1e2e77c4725beeccd77e916"},
        {"MD4", "abc", "", "a448017aaf21d8525fc10ae87aa6729d"},
        {"RIPEMD-160", "abc", "", "8eb208f7e05d987a9b044a8e98c6b087f15a0bfc"},
        {"SHA-512/224", "abc", "", "4634270f707b6a54daae7530460842e20e37ed265ceee9a43e8924aa"},
        {"SHA-512/256", "abc", "", "53048e2681941ef99b2e29b76b4c7dabe4c2d0c634fc6d46e0e2f13107e7af23"},
        {"BLAKE2b-160", "abc", "", "384264f676f39536840523f284921cdc68b6846b"},
        {"BLAKE2b-160", "abc", "0123456789abcdef0123456789abcdef", "a18a1067bedbd7ec8700a936ac2996ed532ad880"},
        {"BLAKE2b-256", "abc", "", "bddd813c634239723171ef3fee98579b94964e3bb1cb3e427262c8c068d52319"},
        {"BLAKE2b-256", "abc", "0123456789abcdef0123456789abcdef", "c32808a1717d5b73a5df21870c855ce7a149a92d6dab46e1983f26628b4e86ea"},
        {"BLAKE2b-384", "abc", "", "6f56a82c8e7ef526dfe182eb5212f7db9df1317e57815dbda46083fc30f54ee6c66ba83be64b302d7cba6ce15bb556f4"},
        {"BLAKE2b-384", "abc", "0123456789abcdef0123456789abcdef", "ce5ec7b1d8f8c6989b573c60db76302ed7c24e4445c15ce4710ce7a4ca8a300e1b04de5c1338e106ceecefc2e8d9a85b"},
        {"BLAKE2b-512", "abc", "", "ba80a53f981c4d0d6a2797b69f12f6e94c212f14685ac4b74b12bb6fdbffa2d17d87c5392aab792dc252d5de4533cc9518d38aa8dbf1925ab92386edd4009923"},
        {"BLAKE2b-512", "abc", "0123456789abcdef0123456789abcdef", "207cfbe39c23f3a36b2f8b751f345d8044065597cc5afa175d5801fcba1106eee0443b91ba5602b83c385613193a4a829fc7a3b03c637470fda1c7d08866309e"},
        {"BLAKE2s-128", "abc", "", "aa4938119b1dc7b87cbad0ffd200d0ae"},
        {"BLAKE2s-128", "abc", "0123456789abcdef0123456789abcdef", "ba7d409a75a44d05cbbcf8ff980d3c94"},
        {"BLAKE2s-160", "abc", "", "5ae3b99be29b01834c3b508521ede60438f8de17"},
        {"BLAKE2s-160", "abc", "0123456789abcdef0123456789abcdef", "dde7b1e0ad981018a6ca8e521d79079e899a0e40"},
        {"BLAKE2s-224", "abc", "", "0b033fc226df7abde29f67a05d3dc62cf271ef3dfea4d387407fbd55"},
        {"BLAKE2s-224", "abc", "0123456789abcdef0123456789abcdef", "c6bf75b97592977bbba985711f6c149c12c6922d87840ba473b7f650"},
        {"BLAKE2s-256", "abc", "", "508c5e8c327c14e2e1a72ba34eeb452f37458b209ed63a294d999b4c86675982"},
        {"BLAKE2s-256", "abc", "0123456789abcdef0123456789abcdef", "6913fa29ee5bc8a3b61f396cd37da6d73c8e5c4e26f32b7e4fc7db0ac5f50a0b"},
        {"BLAKE3", "abc", "", "6437b3ac38465133ffb63b75273a8db548c558465d79db03fd359c6cd5bd9d85"},
        {"BLAKE3", "abc", "0123456789abcdef0123456789abcdef", "d1190deec27dc438906e12070c5098ce46256ad7c3cb8f725eb3402e8c786aab"},
        {"MD4", "The quick brown fox jumps over the lazy dog", "", "1bee69a46ba811185c194762abaeae90"},
        {"RIPEMD-160", "The quick brown fox jumps over the lazy dog", "", "37f332f68db77bd9d7edd4969571ad671cf9dd3b"},
        {"SHA-512/224", "The quick brown fox jumps over the lazy dog", "", "944cd2847fb54558d4775db0485a50003111c8e5daa63fe722c6aa37"},
        {"SHA-512/256", "The quick brown fox jumps over the lazy dog", "", "dd9d67b371519c339ed8dbd25af90e976a1eeefd4ad3d889005e532fc5bef04d"},
        {"BLAKE2b-160", "The quick brown fox jumps over the lazy dog", "", "3c523ed102ab45a37d54f5610d5a983162fde84f"},
        {"BLAKE2b-160", "The quick brown fox jumps over the lazy dog", "0123456789abcdef0123456789abcdef", "75a81a76aa64741113d75e1f2128b56e0e01440d"},
        {"BLAKE2b-256", "The quick brown fox jumps over the lazy dog", "", "01718cec35cd3d796dd00020e0bfecb473ad23457d063b75eff29c0ffa2e58a9"},
        {"BLAKE2b-256", "The quick brown fox jumps over the lazy dog", "0123456789abcdef0123456789abcdef", "9fbb51a50b7fe8f1e810acccdbf338270bc348b96fb3a63aa94f7e07cfe42be7"},
        {"BLAKE2b-384", "The quick brown fox jumps over the lazy dog", "", "b7c81b228b6bd912930e8f0b5387989691c1cee1e65aade4da3b86a3c9f678fc8018f6ed9e2906720c8d2a3aeda9c03d"},
        {"BLAKE2b-384", "The quick brown fox jumps over the lazy dog", "0123456789abcdef0123456789abcdef", "328b94c6f4eb57c44f59f75022cf21c6fbedb5ba4cbba3cfc2af10d726f39e2897fe2da62f0de462553a299db3ba1472"},
        {"BLAKE2b-512", "The quick brown fox jumps over the lazy dog", "", "a8add4bdddfd93e4877d2746e62817b116364a1fa7bc148d95090bc7333b3673f82401cf7aa2e4cb1ecd90296e3f14cb5413f8ed77be73045b13914cdcd6a918"},
        {"BLAKE2b-512", "The quick brown fox jumps over the lazy dog", "0123456789abcdef0123456789abcdef", "9164778bf8445d0cf3d8d6db174b8adf651701e630267ed85ffdef303e622f0604e416fe7037226a1db0a8d21d91c0cc758dcc8378366141a0c043dec0a4f6cb"},
        {"BLAKE2s-128", "The quick brown fox jumps over the lazy dog", "", "96fd07258925748a0d2fb1c8a1167a73"},
        {"BLAKE2s-128", "The quick brown fox jumps over the lazy dog", "0123456789abcdef0123456789abcdef", "e3f9ad3f5fa82ff69ba2061ea5aff2d1"},
        {"BLAKE2s-160", "The quick brown fox jumps over the lazy dog", "", "5a604fec9713c369e84b0ed68daed7d7504ef240"},
        {"BLAKE2s-160", "The quick brown fox jumps over the lazy dog", "0123456789abcdef0123456789abcdef", "939aa8b1d5bd2d10e4d3c2f55d56a45ccd551be3"},
        {"BLAKE2s-224", "The quick brown fox jumps over the lazy dog", "", "e4e5cb6c7cae41982b397bf7b7d2d9d1949823ae78435326e8db4912"},
        {"BLAKE2s-224", "The quick brown fox jumps over the lazy dog", "0123456789abcdef0123456789abcdef", "7dfeb92f83ee9b7b1dca3ea2de829f03b6805e958ee9bd4301af5a55"},
        {"BLAKE2s-256", "The quick brown fox jumps over the lazy dog", "", "606beeec743ccbeff6cbcdf5d5302aa855c256c29b88c8ed331ea1a6bf3c8812"},
        {"BLAKE2s-256", "The quick brown fox jumps over the lazy dog", "0123456789abcdef0123456789abcdef", "0f9efc4676cce553f221e6a66730c993457766312f44e7bb5e37330f9c926069"},
        {"BLAKE3", "The quick brown fox jumps over the lazy dog", "", "2f1514181aadccd913abd94cfa592701a5686ab23f8df1dff1b74710febc6d4a"},
        {"BLAKE3", "The quick brown fox jumps over the lazy dog", "0123456789abcdef0123456789abcdef", "21a07a8ba8ffb2012fd4e281a41a1fda1396a27ca10c5c897a8813fa98e3173b"},
        {"MD4", "h\u00e9llo \u65e5\u672c", "", "4b7325adc7acb460f0634728f2f7d00e"},
        {"RIPEMD-160", "h\u00e9llo \u65e5\u672c", "", "e532d21d170ad6f179770479abb7ff86f59e3a7b"},
        {"SHA-512/224", "h\u00e9llo \u65e5\u672c", "", "c50f4bf2df1941a2de4fe70b4ebbb05484f34524f2a17d27775f872c"},
        {"SHA-512/256", "h\u00e9llo \u65e5\u672c", "", "15e607332d97d8a095b00147d5b9872e53dc2a360016e6ccb7cd04fe3ff970d2"},
        {"BLAKE2b-160", "h\u00e9llo \u65e5\u672c", "", "0a948545d733162ffd4ec5953ee704bcecd08afc"},
        {"BLAKE2b-160", "h\u00e9llo \u65e5\u672c", "0123456789abcdef0123456789abcdef", "05f4bf2a81c0e417e21f2dd818ef547ecfef2cf0"},
        {"BLAKE2b-256", "h\u00e9llo \u65e5\u672c", "", "cb31a78eb2c6e38a62f9d93a15e45c5b06f59270c1dbac6e02820439675db740"},
        {"BLAKE2b-256", "h\u00e9llo \u65e5\u672c", "0123456789abcdef0123456789abcdef", "b75d64bc9643c84185142a52a17a8384c2456957da3544219358e95446303496"},
        {"BLAKE2b-384", "h\u00e9llo \u65e5\u672c", "", "faf3f63e447d88a7a6f4de2fa15a59156f25f0a6de2cce1e76caf312e22f0f41e6b176506528cded4322f2185ed3e833"},
        {"BLAKE2b-384", "h\u00e9llo \u65e5\u672c", "0123456789abcdef0123456789abcdef", "7ba7bd6563ddb468cb8f062f7c36e7fe80eea000f27386ab5066d65c53514d7526c3252337f2626bdfdf5f9881bd71d8"},
        {"BLAKE2b-512", "h\u00e9llo \u65e5\u672c", "", "0e4924d08ca6ec1e7528edd936543dacba4fd8788a9c68c9324e1c9d24cc195fe33c4aee5f2b36eed52257f627885af06de4010d925066c652cb54d947d44207"},
        {"BLAKE2b-512", "h\u00e9llo \u65e5\u672c", "0123456789abcdef0123456789abcdef", "258f7c1ef81a4f461ae6a7df04c9f44f8380f0bc471696af341740258923c76b6abdf788c53370f13782c65d62064c4de582fd2e58d54cb53c4c5fd837b9db68"},
        {"BLAKE2s-128", "h\u00e9llo \u65e5\u672c", "", "dca6b988ba2c6776ff85e8cb5d2f5e1f"},
        {"BLAKE2s-128", "h\u00e9llo \u65e5\u672c", "0123456789abcdef0123456789abcdef", "b1f299434766193d9627bdc527f65bf2"},
        {"BLAKE2s-160", "h\u00e9llo \u65e5\u672c", "", "b754b627decb8892aeecc3c12cc15e6d00c48c0d"},
        {"BLAKE2s-160", "h\u00e9llo \u65e5\u672c", "0123456789abcdef0123456789abcdef", "5cd1ce073edc22c09e09b2a4264d26f3c4f0fa98"},
        {"BLAKE2s-224", "h\u00e9llo \u65e5\u672c", "", "38ae027c68ea1fd0b58a8d1fc598ae6df510bd50a7dd97dbffd532af"},
        {"BLAKE2s-224", "h\u00e9llo \u65e5\u672c", "0123456789abcdef0123456789abcdef", "a6ec287f89a38a9220b103146c9df4acceda3b0a3233bca29d33a07c"},
        {"BLAKE2s-256", "h\u00e9llo \u65e5\u672c", "", "bf0f1e8c7ae1fd4e0d68fecb000036527d599111065ae731e32b4d1a1912a9dc"},
        {"BLAKE2s-256", "h\u00e9llo \u65e5\u672c", "0123456789abcdef0123456789abcdef", "d0731cac6ae5696783a7e6fbc874eaef4c2a66f7c2464617e1ca79aaaf604723"},
        {"BLAKE3", "h\u00e9llo \u65e5\u672c", "", "6239275073885eb95cdc4aa7e8cb4f75a4a1d66b6af71b604e0b6ac1b63e1feb"},
        {"BLAKE3", "h\u00e9llo \u65e5\u672c", "0123456789abcdef0123456789abcdef", "131668c6945e4e736761f7ffec0afcb2f1204aacecf8758f425532351bf1705c"}
    };

    static final String[][] RIPE = {
        {"RIPEMD-128", "", "", "cdf26213a150dc3ecb610f18f6b38b46"},
        {"RIPEMD-128", "a", "", "86be7afa339d0fc7cfc785e72f578d33"},
        {"RIPEMD-128", "abc", "", "c14a12199c66e4ba84636b0f69144c77"},
        {"RIPEMD-128", "message digest", "", "9e327b3d6e523062afc1132d7df9d1b8"},
        {"RIPEMD-128", "abcdefghijklmnopqrstuvwxyz", "", "fd2aa607f71dc8f510714922b371834e"},
        {"RIPEMD-128", "abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq", "", "a1aa0689d0fafa2ddc22e88b49133a06"},
        {"RIPEMD-128", "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789", "", "d1e959eb179c911faea4624c60c5c702"},
        {"RIPEMD-128", "12345678901234567890123456789012345678901234567890123456789012345678901234567890", "", "3f45ef194732c2dbb2c4a2c769795fa3"},
        {"RIPEMD-256", "", "", "02ba4c4e5f8ecd1877fc52d64d30e37a2d9774fb1e5d026380ae0168e3c5522d"},
        {"RIPEMD-256", "a", "", "f9333e45d857f5d90a91bab70a1eba0cfb1be4b0783c9acfcd883a9134692925"},
        {"RIPEMD-256", "abc", "", "afbd6e228b9d8cbbcef5ca2d03e6dba10ac0bc7dcbe4680e1e42d2e975459b65"},
        {"RIPEMD-256", "message digest", "", "87e971759a1ce47a514d5c914c392c9018c7c46bc14465554afcdf54a5070c0e"},
        {"RIPEMD-256", "abcdefghijklmnopqrstuvwxyz", "", "649d3034751ea216776bf9a18acc81bc7896118a5197968782dd1fd97d8d5133"},
        {"RIPEMD-256", "abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq", "", "3843045583aac6c8c8d9128573e7a9809afb2a0f34ccc36ea9e72f16f6368e3f"},
        {"RIPEMD-256", "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789", "", "5740a408ac16b720b84424ae931cbb1fe363d1d0bf4017f1a89f7ea6de77a0b8"},
        {"RIPEMD-256", "12345678901234567890123456789012345678901234567890123456789012345678901234567890", "", "06fdcc7a409548aaf91368c06a6275b553e3f099bf0ea4edfd6778df89a890dd"},
        {"RIPEMD-320", "", "", "22d65d5661536cdc75c1fdf5c6de7b41b9f27325ebc61e8557177d705a0ec880151c3a32a00899b8"},
        {"RIPEMD-320", "a", "", "ce78850638f92658a5a585097579926dda667a5716562cfcf6fbe77f63542f99b04705d6970dff5d"},
        {"RIPEMD-320", "abc", "", "de4c01b3054f8930a79d09ae738e92301e5a17085beffdc1b8d116713e74f82fa942d64cdbc4682d"},
        {"RIPEMD-320", "message digest", "", "3a8e28502ed45d422f68844f9dd316e7b98533fa3f2a91d29f84d425c88d6b4eff727df66a7c0197"},
        {"RIPEMD-320", "abcdefghijklmnopqrstuvwxyz", "", "cabdb1810b92470a2093aa6bce05952c28348cf43ff60841975166bb40ed234004b8824463e6b009"},
        {"RIPEMD-320", "abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq", "", "d034a7950cf722021ba4b84df769a5de2060e259df4c9bb4a4268c0e935bbc7470a969c9d072a1ac"},
        {"RIPEMD-320", "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789", "", "ed544940c86d67f250d232c30b7b3e5770e0c60c8cb9a4cafe3b11388af9920e1b99230b843c86a4"},
        {"RIPEMD-320", "12345678901234567890123456789012345678901234567890123456789012345678901234567890", "", "557888af5f6d8ed62ab66945c6d2a0a47ecd5341e915eb8fea1d0524955f825dc717e4a008ab2d42"},
        {"RIPEMD-160", "", "", "9c1185a5c5e9fc54612808977ee8f548b2258d31"},
        {"RIPEMD-160", "a", "", "0bdc9d2d256b3ee9daae347be6f4dc835a467ffe"},
        {"RIPEMD-160", "abc", "", "8eb208f7e05d987a9b044a8e98c6b087f15a0bfc"},
        {"RIPEMD-160", "message digest", "", "5d0689ef49d2fae572b881b123a85ffa21595f36"},
        {"RIPEMD-160", "abcdefghijklmnopqrstuvwxyz", "", "f71c27109c692c1b56bbdceb5b9d2865b3708dbc"},
        {"RIPEMD-160", "abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq", "", "12a053384a9c0c88e405a06c27dcf49ada62eb2b"},
        {"RIPEMD-160", "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789", "", "b0e20b6e3116640286ed3a87a5713079b21f5189"},
        {"RIPEMD-160", "12345678901234567890123456789012345678901234567890123456789012345678901234567890", "", "9b752e45573d4b39f4dbd3323cab82bf63326bfb"}
    };

    static final String[][] HM = {
        {"SHA3-224", "", "hmac key", "6b0a76ae76f687bb906922365406d2d381f1d399a39814cd926c0bee"},
        {"SHA3-224", "abc", "hmac key", "21ad8469d03c746a4add1bd1997a36e40bb021e6735bb9a96430cca0"},
        {"SHA3-224", "h\u00e9llo \u65e5\u672c", "hmac key", "1688054708c1ac8e1788e7e2bc9836341fd44d2840128dfa8d7b9d9a"},
        {"SHA3-256", "", "hmac key", "0aca5f88dbea041293a9fc5516cdd7b359f559d59f7ec30d0c1e5402bc456883"},
        {"SHA3-256", "abc", "hmac key", "9af4e3c2e9fa6c47bfd7e9e9bb0e08d4ca4e084a1ef3ffc79d5797eef58a586c"},
        {"SHA3-256", "h\u00e9llo \u65e5\u672c", "hmac key", "8ebd49a91c0ade01e3f6071a396c0af35e263434f6ead69464c1e838b11cac5b"},
        {"SHA3-384", "", "hmac key", "c17ffd45197143ce4bb13e3ff5c09951e1049c176788407a64e6861549728c8653fc73a8a15b40abbdf4b3f40f9cbf64"},
        {"SHA3-384", "abc", "hmac key", "236ee54e7a89573aad9b68bb8e00bf6447fe44d56379979a3c33ed246cd41b3b38d6a439ffcad5a94ca04854121a50a3"},
        {"SHA3-384", "h\u00e9llo \u65e5\u672c", "hmac key", "df848784f9c2a7b5469c4884b2d73bec3552f96d801913439f003af0fa83b596adb9049b0fc721aa1b21b05d6a6c5a71"},
        {"SHA3-512", "", "hmac key", "560167b82b7b0fd40c8acf5db288a0284b176fcc6b17f3d41d8ed2333d534515ecfa65a24d5b3c2dbe461745f0f43dac7620023fed363bfa3a20fe180a09b8ce"},
        {"SHA3-512", "abc", "hmac key", "5e9568d787a1565da4ebdb7834587e993c7fd3a70e094fce9b3d90505280f9805d98f7bf7bec156960deb42dddc656fae3d0cb476ccf09bdbc6ff8cc8fdd14f2"},
        {"SHA3-512", "h\u00e9llo \u65e5\u672c", "hmac key", "272344a85368b336d9c37697a27d83e7a7c288cd883a394d8b594ae1a4116d9be959b692921ec60f79b42d590459fd1a6eaaa37455d76f94bbdc89ca045a3a4c"},
        {"RIPEMD-160", "", "hmac key", "b23a65e448f51fb04f15623fe90e199f369f44b2"},
        {"SHA-512/256", "", "hmac key", "73be74a086dbe3dd335ee640ee493c36a7c18f79e4cfcc591fac4332b08f1482"},
        {"SHA-512/224", "", "hmac key", "5849db3f3de1f390ada0ebb6e5e7a10655c485f084a1d90e66c1c791"},
        {"MD4", "", "hmac key", "55e842f4ba2b2c7b34511f2208f7f73e"},
        {"RIPEMD-160", "abc", "hmac key", "089c4b4724ab5555ccb114a4866c209a7dd5ae61"},
        {"SHA-512/256", "abc", "hmac key", "5848d95d238d81601d8978b72e2182f99c40fe3a94bd571b2652083b240675fb"},
        {"SHA-512/224", "abc", "hmac key", "ac06faefbf0dd1f76e8e7c08354758b716869a3cef9bdb5880f1bc96"},
        {"MD4", "abc", "hmac key", "e60e40e782a3dcb01aa62b2540b393b7"},
        {"RIPEMD-160", "h\u00e9llo \u65e5\u672c", "hmac key", "c5162620b170f899592482437ac8e06d62e5028c"},
        {"SHA-512/256", "h\u00e9llo \u65e5\u672c", "hmac key", "dbe6cc20dca9263033245c7889b0c732e2dbed0517762fedd96313cd5eb17cc8"},
        {"SHA-512/224", "h\u00e9llo \u65e5\u672c", "hmac key", "e12cd4568d062238e7bc9f80ee2ecdd7a5823954c710ce935e16c1b0"},
        {"MD4", "h\u00e9llo \u65e5\u672c", "hmac key", "cb53c2bff1c0cc47bab8125deba2255f"}
    };

    static byte[] bytes(int... v) {
        byte[] b = new byte[v.length];
        for (int i = 0; i < v.length; i++) b[i] = (byte) v[i];
        return b;
    }

    public static void main(String[] a) throws Exception {
        for (String[] v : V) eq("vec " + v[0] + " [" + v[1].length() + "] key=" + v[2].length(), v[3], v[2].isEmpty() ? run(v[1], "algo", v[0]) : run(v[1], "algo", v[0], "key", v[2]));
        for (String[] v : RIPE) eq("ripemd " + v[0] + " [" + v[1].length() + "]", v[3], run(v[1], "algo", v[0]));
        for (String[] v : HM) eq("hmac " + v[0] + " [" + v[1].length() + "]", v[3], run(v[1], "algo", v[0], "key", v[2]));

        byte[] mil = new byte[1000000];
        Arrays.fill(mil, (byte) 'a');
        eq("ripemd128 million a", "4a7f5723f954eba1216c9d8f6320431f", Codec.hash("RIPEMD-128", mil, "", null));
        eq("ripemd256 million a", "ac953744e10e31514c150d4d8d7b677342e33399788296e43ae4850ce4f97978", Codec.hash("RIPEMD-256", mil, "", null));
        eq("ripemd320 million a", "bdee37f4371e20646b8b0d862dda16292ae36f40965e8c8509e63d1dbddecc503e2b63eb9245bb66", Codec.hash("RIPEMD-320", mil, "", null));
        eq("ripemd160 million a", "52783243c1697bdbe16d37f97f68f08325dc1528", Codec.hash("RIPEMD-160", mil, "", null));
        eq("blake2b 3 MB chunked", "2a4126f5191abaaba468323356d11ccbf5e7fdef27dd06057d25ada5c36c6b11", Codec.hash("BLAKE2b-256", new byte[3000000], "", null));

        eq("nist cshake128 sample 1", "C1C36925B6409A04F1B504FCBCA9D82B4017277CB5ED2B2065FC1D3814D5AAF5", Codec.hash("cSHAKE128", bytes(0, 1, 2, 3), "", "", "Email Signature", 32, null).toUpperCase());
        eq("cshake128 custom", "d7a9b8839577422dbe3ef0bdd0cc835090552f62a53d4f354b6ba618c6c22b2b", run("abc", "algo", "cSHAKE128", "custom", "Email Signature"));
        eq("cshake256 custom", "4e11e014e672f67a5427bb3531e4ae162e149ccc7f104f245b2e728fc75c1e4aaf97b1ec01e7a29c447f6d3c3e13bf19a22589f19d1583c0013c8b417396af98", run("abc", "algo", "cSHAKE256", "custom", "cu"));
        eq("cshake128 plain is shake128", run("abc", "algo", "SHAKE128"), run("abc", "algo", "cSHAKE128"));
        eq("cshake256 plain is shake256", run("abc", "algo", "SHAKE256"), run("abc", "algo", "cSHAKE256"));
        eq("shake128 default 32 bytes", 64, run("abc", "algo", "SHAKE128").length());
        eq("shake256 default 64 bytes", 128, run("abc", "algo", "SHAKE256").length());
        eq("shake128 len 10", run("abc", "algo", "SHAKE128").substring(0, 20), run("abc", "algo", "SHAKE128", "len", "10"));
        eq("shake256 len 200", 400, run("abc", "algo", "SHAKE256", "len", "200").length());
        eq("cshake len 5", 10, run("abc", "algo", "cSHAKE128", "len", "5").length());
        eq("cshake name changes output", true, !run("abc", "algo", "cSHAKE128", "fname", "x").equals(run("abc", "algo", "cSHAKE128")));
        eq("kmac128", "677c4e6b3f4a605a001db9872777431e2e33057c4150366661d54e769f795367", run("abc", "algo", "KMAC128", "key", "0123456789abcdef0123456789abcdef", "custom", "S"));
        eq("kmac256 default 64", "ddce982890f20f65f052b96b23f0a4c49a51a088599a28ba46bb0c4942c2cbe6df2595abb1a1d19dbf7c8abea1227e04bd16e3e4477c07d3a20b1e6b0f352089", run("abc", "algo", "KMAC256", "key", "0123456789abcdef0123456789abcdef"));
        eq("kmac128 len 16", "afaf6291820199556e407340fd3d0dbe", run("abc", "algo", "KMAC128", "key", "0123456789abcdef0123456789abcdef", "len", "16"));
        eq("kmac needs key", "KMAC needs a key", failure("abc", "algo", "KMAC128"));
        eq("blake3 default 32", 64, run("abc", "algo", "BLAKE3").length());
        eq("blake3 len 64 prefix", run("abc", "algo", "BLAKE3"), run("abc", "algo", "BLAKE3", "len", "64").substring(0, 64));
        eq("blake3 len 64", 128, run("abc", "algo", "BLAKE3", "len", "64").length());
        eq("blake3 key length", "BLAKE3 key must be 32 bytes", failure("abc", "algo", "BLAKE3", "key", "short"));
        eq("blake2b key too long", "BLAKE2b key can be up to 64 bytes", failure("abc", "algo", "BLAKE2b-256", "key", "x".repeat(65)));
        eq("blake2s key too long", "BLAKE2s key can be up to 32 bytes", failure("abc", "algo", "BLAKE2s-256", "key", "x".repeat(33)));
        eq("blake2b key unicode bytes", "BLAKE2b key can be up to 64 bytes", failure("abc", "algo", "BLAKE2b-256", "key", "\u00e9".repeat(33)));
        eq("len zero", "Output bytes must be 1 to 1024", failure("abc", "algo", "SHAKE128", "len", "0"));
        eq("len big", "Output bytes must be 1 to 1024", failure("abc", "algo", "SHAKE128", "len", "1025"));
        eq("len text", "Output bytes must be 1 to 1024", failure("abc", "algo", "SHAKE128", "len", "ten"));
        eq("len ignored for sha256", run("abc", "algo", "SHA-256"), run("abc", "algo", "SHA-256", "len", "5"));
        eq("key on keccak", "A key works with HMAC (MD5, SHA-1, SHA-2, SHA-3, RIPEMD, MD4), BLAKE2, BLAKE3 and KMAC", failure("abc", "algo", "Keccak-256", "key", "k"));
        eq("key on shake", "A key works with HMAC (MD5, SHA-1, SHA-2, SHA-3, RIPEMD, MD4), BLAKE2, BLAKE3 and KMAC", failure("abc", "algo", "SHAKE128", "key", "k"));
        eq("key on cshake", "A key works with HMAC (MD5, SHA-1, SHA-2, SHA-3, RIPEMD, MD4), BLAKE2, BLAKE3 and KMAC", failure("abc", "algo", "cSHAKE128", "key", "k"));
        eq("key on crc", "A key works with HMAC (MD5, SHA-1, SHA-2, SHA-3, RIPEMD, MD4), BLAKE2, BLAKE3 and KMAC", failure("abc", "algo", "CRC-32", "key", "k"));
        eq("old hmac still works", "80070713463e7749b90c2dc24911e275", run("The quick brown fox jumps over the lazy dog", "algo", "MD5", "key", "key"));
        eq("output hex upper", run("abc", "algo", "BLAKE2b-256").toUpperCase(), run("abc", "algo", "BLAKE2b-256", "out", "HEX"));
        eq("output base64", "vd2BPGNCOXIxce8/7phXm5SWTjuxyz5CcmLIwGjVIxk=", run("abc", "algo", "BLAKE2b-256", "out", "Base64"));

        Engine.Def h = Engine.get("hash");
        eq("summary default", "SHA-256", Engine.summary(h, m()));
        eq("summary blake3", "BLAKE3", Engine.summary(h, m("algo", "BLAKE3")));
        eq("summary kmac", "KMAC128 \u00b7 Key k \u00b7 Output bytes 16 \u00b7 Customization S", Engine.summary(h, m("algo", "KMAC128", "key", "k", "len", "16", "custom", "S")));
        eq("summary hides len for sha", "SHA-256", Engine.summary(h, m("algo", "SHA-256", "len", "16", "custom", "S", "fname", "f")));
        eq("summary cshake", "cSHAKE128 \u00b7 Function name f \u00b7 Customization S", Engine.summary(h, m("algo", "cSHAKE128", "fname", "f", "custom", "S")));
        Set<String> all = new HashSet<String>(Arrays.asList(Codec.HASHES));
        eq("no duplicate algos", Codec.HASHES.length, all.size());
        for (String x : new String[]{"MD4", "SHA-512/224", "SHA-512/256", "RIPEMD-128", "RIPEMD-160", "RIPEMD-256", "RIPEMD-320", "BLAKE2b-160", "BLAKE2b-256", "BLAKE2b-384", "BLAKE2b-512", "BLAKE2s-128", "BLAKE2s-160", "BLAKE2s-224", "BLAKE2s-256", "BLAKE3", "cSHAKE128", "cSHAKE256", "KMAC128", "KMAC256"})
            eq("listed " + x, true, all.contains(x));

        System.out.println(ok + " passed, " + bad + " failed");
        if (bad > 0) System.exit(1);
    }
}
