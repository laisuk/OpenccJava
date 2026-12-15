package openccjava;

import openccjava.DictionaryMaxlength.DictEntry;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class SecondScalarGateTest {
    private static final String ASTRAL = "\uD840\uDC00";
    private static final String HIGH = "\uD840";
    private static final String LOW = "\uDC00";

    @Test
    void bundledPlansMatchUngatedRounds() {
        DictionaryMaxlength d = OpenCC.DictionaryHolder.get();
        OpenCC cc = new OpenCC(d);
        String input = "鼠标里面有头发，说：‘汉字转换’。滑鼠裡面有頭髮。ASCII " + ASTRAL;
        for (boolean punctuation : new boolean[]{false, true}) {
            List<DictEntry> st = punctuation
                    ? Arrays.asList(d.st_phrases, d.st_characters, d.st_punctuations)
                    : Arrays.asList(d.st_phrases, d.st_characters);
            List<DictEntry> ts = punctuation
                    ? Arrays.asList(d.ts_phrases, d.ts_characters, d.ts_punctuations)
                    : Arrays.asList(d.ts_phrases, d.ts_characters);
            List<DictEntry> tw = Arrays.asList(d.tw_phrases, d.tw_variants_phrases, d.tw_variants);
            String traditional = apply(cc, input, ungated(st));
            assertEquals(traditional, cc.s2t(input, punctuation));
            assertEquals(apply(cc, traditional, ungated(tw)), cc.s2twp(input, punctuation));
            assertEquals(apply(cc, input, ungated(ts)), cc.t2s(input, punctuation));
        }
    }

    @Test
    void supplementaryPrefixesAndOneScalarKeys() {
        DictionaryMaxlength d = dictionary(entry("甲" + ASTRAL, "second", ASTRAL + "乙", "first",
                ASTRAL, "single", "甲乙", "bmp"));
        OpenCC cc = new OpenCC(d);
        SecondScalarGate gate = SecondScalarGate.build(d.st_phrases);
        assertNotNull(gate);
        assertTrue(gate.allows("甲" + HIGH, '甲', 1));
        assertTrue(gate.allows("甲" + LOW, '甲', 1));
        assertTrue(gate.allows(HIGH + "乙", HIGH.charAt(0), 1));
        assertEquals("second first single bmp", cc.s2t("甲" + ASTRAL + " " + ASTRAL + "乙 "
                + ASTRAL + " 甲乙", false));
        assertEquals("甲" + HIGH + " " + LOW + "乙", cc.s2t("甲" + HIGH + " " + LOW + "乙", false));
    }

    @Test
    void malformedKeysAndSlicesThroughSurrogatePairs() {
        DictionaryMaxlength d = dictionary(entry("甲" + HIGH, "half", "甲乙", "bmp",
                HIGH + "乙", "high", LOW + "乙", "low"));
        assertNull(SecondScalarGate.build(entry("甲" + HIGH, "half")));
        assertNull(SecondScalarGate.build(entry(HIGH + "乙", "high")));
        assertNull(SecondScalarGate.build(entry("甲" + LOW, "low")));
        OpenCC cc = new OpenCC(d);
        assertEquals("half" + LOW + " high low", cc.s2t("甲" + ASTRAL + " " + HIGH + "乙 " + LOW + "乙", false));

        DictionaryMaxlength wellFormed = dictionary(entry("甲乙", "bmp"));
        wellFormed.st_characters = entry("甲" + HIGH, "fallback");
        assertEquals("fallback" + LOW, new OpenCC(wellFormed).s2t("甲" + ASTRAL, false));
    }

    @Test
    void bitmapCollisionStillRequiresExactLookup() {
        DictionaryMaxlength d = dictionary(entry("甲A", "hit"));
        d.st_characters = entry("甲", "single");
        SecondScalarGate gate = SecondScalarGate.build(d.st_phrases);
        // A and c both map to bit 11 under the Rust V1 mixer.
        assertTrue(gate.allows("甲c", '甲', 1));
        assertFalse(gate.allows("甲B", '甲', 1));
        assertEquals("hit singlec singleB", new OpenCC(d).s2t("甲A 甲c 甲B", false));
    }

    @Test
    void longestMatchPriorityNullValuesAndLongLengths() {
        String k63 = "甲" + String.join("", Collections.nCopies(62, "乙"));
        String k64 = k63 + "乙";
        String k65 = k64 + "乙";
        DictionaryMaxlength d = dictionary(entry(k63, "first", k64, null, "甲丙", "short"));
        d.st_characters = entry(k63, "second", k64, "fallback", k65, "longest", "甲丁", "other phrase");
        OpenCC cc = new OpenCC(d);
        assertEquals("first fallback longest other phrase short",
                cc.s2t(String.join(" ", k63, k64, k65, "甲丁", "甲丙"), false));
    }

    @Test
    void partitionChecksEntryMapAndFirstDictionaryIdentities() {
        DictionaryMaxlength d = dictionary(entry("甲乙", "original"));
        StarterUnion union = new UnionCache(() -> d).unionFor(UnionKey.S2T);
        assertNotNull(union.stPhraseGate);

        DictEntry sameMap = new DictEntry(d.st_phrases.dict, 2, 2);
        assertNull(partitionGate(new DictRefs(Collections.singletonList(sameMap), union)));
        DictEntry other = entry("甲丙", "other");
        DictRefs reordered = new DictRefs(Arrays.asList(other, d.st_phrases), union);
        assertNull(partitionGate(reordered));
        assertEquals("other", apply(new OpenCC(d), "甲丙", reordered));

        // Test binding a caller-supplied stale union before constructing a new partition.
        d.st_phrases.dict = other.dict;
        DictRefs replacedMap = new DictRefs(Collections.singletonList(d.st_phrases), union);
        assertNull(partitionGate(replacedMap));
        assertEquals("other", apply(new OpenCC(d), "甲丙", replacedMap));
    }

    @Test
    void unsupportedMapsKeepOriginalLookupSemantics() {
        Map<String, String> comparator = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        comparator.put("甲AB", "comparator");
        assertUngatedMapLookup(comparator, "甲ab", "comparator");
        Map<String, String> subclass = new HashMap<String, String>() {
            @Override
            public String get(Object key) {
                return "computed";
            }
        };
        subclass.put("甲AB", "stored");
        assertUngatedMapLookup(subclass, "甲zz", "computed");
        Map<String, String> identity = new IdentityHashMap<>();
        identity.put(new String("甲AB"), "identity");
        assertUngatedMapLookup(identity, new String("甲AB"), "甲AB");
        assertUngatedMapLookup(Collections.singletonMap("甲AB", "wrapper"), "甲AB", "wrapper");
    }

    @Test
    void customAppendAndOverrideUseIndependentGates() {
        DictionaryMaxlength d = dictionary(entry("甲乙", "base"));
        OpenCC base = new OpenCC(d);
        assertEquals("base 甲丙", base.s2t("甲乙 甲丙", false));
        DictionaryMaxlength appended = custom(d, CustomDictMode.Append);
        DictionaryMaxlength overridden = custom(d, CustomDictMode.Override);
        assertEquals("base custom", new OpenCC(appended).s2t("甲乙 甲丙", true));
        assertEquals("甲乙 custom", new OpenCC(overridden).s2t("甲乙 甲丙", false));
        assertEquals("base 甲丙", base.s2t("甲乙 甲丙", true));
        assertNotSame(gateFor(d), gateFor(appended));
        assertNotSame(gateFor(appended), gateFor(overridden));
    }

    @Test
    void concurrentPunctuationPlansShareOneGatePerGeneration() throws Exception {
        DictionaryMaxlength d = dictionary(entry("甲乙", "hit"));
        ConversionPlanCache cache = new ConversionPlanCache(() -> d);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<DictRefs> plain = executor.submit(() -> prepare(cache, false, ready, start));
            Future<DictRefs> punct = executor.submit(() -> prepare(cache, true, ready, start));
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();
            DictRefs oldPlan = plain.get(10, TimeUnit.SECONDS);
            SecondScalarGate oldGate = partitionGate(oldPlan);
            assertNotNull(oldGate);
            assertSame(oldGate, partitionGate(punct.get(10, TimeUnit.SECONDS)));
            assertNull(cache.getPlan(OpenccConfig.T2S, false).u1.stPhraseGate);

            cache.clear();
            SecondScalarGate fresh = partitionGate(cache.getPlan(OpenccConfig.S2T, true));
            assertNotNull(fresh);
            assertNotSame(oldGate, fresh);
            assertSame(fresh, partitionGate(cache.getPlan(OpenccConfig.S2T, false)));
            assertEquals("hit", apply(new OpenCC(d), "甲乙", oldPlan));
        } finally {
            executor.shutdownNow();
        }
    }

    private static DictRefs prepare(ConversionPlanCache cache, boolean punct, CountDownLatch ready,
                                    CountDownLatch start) throws InterruptedException {
        ready.countDown();
        if (!start.await(10, TimeUnit.SECONDS)) throw new AssertionError("Timed out waiting to start");
        return cache.getPlan(OpenccConfig.S2T, punct);
    }

    private static SecondScalarGate gateFor(DictionaryMaxlength d) {
        SecondScalarGate gate = partitionGate(ConversionPlanCache.forDictionary(d).getPlan(OpenccConfig.S2T, false));
        assertNotNull(gate);
        return gate;
    }

    private static SecondScalarGate partitionGate(DictRefs plan) {
        SecondScalarGate[] gate = new SecondScalarGate[1];
        plan.applySegmentReplace("", (input, partition) -> {
            gate[0] = partition.stPhraseGate;
            return input;
        });
        return gate[0];
    }

    private static void assertUngatedMapLookup(Map<String, String> map, String input, String expected) {
        DictionaryMaxlength d = dictionary(new DictEntry(map, 3, 3));
        ConversionPlanCache cache = ConversionPlanCache.forDictionary(d);
        assertNull(partitionGate(cache.getPlan(OpenccConfig.S2T, false)));
        assertNull(partitionGate(cache.getPlan(OpenccConfig.S2T, true)));
        assertEquals(expected, new OpenCC(d).s2t(input, false));
    }

    private static DictionaryMaxlength custom(DictionaryMaxlength d, CustomDictMode mode) {
        return d.withCustomDicts(Collections.singletonList(CustomDictSpec.fromPairs(
                DictSlot.STPhrases, Collections.singletonMap("甲丙", "custom"), mode)));
    }

    private static DictionaryMaxlength dictionary(DictEntry phrases) {
        DictionaryMaxlength d = new DictionaryMaxlength();
        d.st_phrases = phrases;
        d.st_characters = new DictEntry();
        d.st_punctuations = new DictEntry();
        d.ts_phrases = new DictEntry();
        d.ts_characters = new DictEntry();
        return d;
    }

    private static DictEntry entry(String... pairs) {
        Map<String, String> map = new LinkedHashMap<>();
        int min = Integer.MAX_VALUE;
        int max = 0;
        for (int i = 0; i < pairs.length; i += 2) {
            String key = pairs[i];
            map.put(key, pairs[i + 1]);
            min = Math.min(min, key.length());
            max = Math.max(max, key.length());
        }
        return new DictEntry(map, max, min);
    }

    private static DictRefs ungated(List<DictEntry> dictionaries) {
        return new DictRefs(dictionaries, StarterUnion.build(dictionaries));
    }

    private static String apply(OpenCC cc, String input, DictRefs plan) {
        return plan.applySegmentReplace(input, cc::segmentReplaceWithUnion);
    }
}
